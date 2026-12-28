@file:Suppress("BlockingMethodInNonBlockingContext")

package com.serhiizbarazkyi.mutate.util

import android.content.Context
import android.os.Environment
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import com.serhiizbarazkyi.mutate.PageSnapshot
import com.serhiizbarazkyi.mutate.TriggerType
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContent
import com.serhiizbarazkyi.mutate.decryptSecretsDetailed
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedWriter
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.security.GeneralSecurityException
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.CipherOutputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class ImportedBackup(
    val pages: List<WebPage>,
    val originalPageIds: List<Long>,
    val contents: List<WebPageContent>,
    val snapshots: List<PageSnapshot>,
    val secretsExcluded: Boolean = false
)

/**
 * Fast non-closing wrapper with native block-level buffer passthrough.
 * Eliminates Java's default FilterOutputStream single-byte loop bottleneck.
 */
private class FastNonClosingOutputStream(private val delegate: OutputStream) : OutputStream() {
    override fun write(b: Int) = delegate.write(b)
    override fun write(b: ByteArray) = delegate.write(b, 0, b.size)
    override fun write(b: ByteArray, off: Int, len: Int) = delegate.write(b, off, len)
    override fun flush() = delegate.flush()
    override fun close() {
        delegate.flush()
    }
}

object BackupManager {

    private const val PUBLIC_DIR_NAME = "Mutate"
    private const val LEGACY_DIR_NAME = "MutateBackups"
    private const val MAX_AUTO_BACKUPS = 5
    private const val PBKDF2_ITERATIONS = 600_000
    private const val LEGACY_PBKDF2_ITERATIONS = 100_000
    private const val BACKUP_FORMAT_VERSION = 1
    private const val MAX_PBKDF2_ITERATIONS = 2_000_000
    private const val MAX_STORED_CONTENT_CHARS = 100_000
    private const val MAX_IMPORT_STREAM_BYTES = 64L * 1024 * 1024
    private const val MAX_IMPORT_CIPHERTEXT_CHARS = 90L * 1024 * 1024
    private const val MAX_IMPORT_PAGES = 2_000
    private const val MAX_IMPORT_SNAPSHOTS = 50_000
    private const val MAX_IMPORT_TOTAL_TEXT_CHARS = 32_000_000L

    private fun getPublicMutateDirectory(): File {
        val publicDocs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        val targetDir = File(publicDocs, PUBLIC_DIR_NAME)
        if (!targetDir.exists()) {
            targetDir.mkdirs()
        }
        return targetDir
    }

    private fun getFallbackDirectory(context: Context): File {
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), PUBLIC_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun isAppPrivateFallbackFile(context: Context, file: File): Boolean {
        val extDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: return false
        val fallbackDir = File(extDir, PUBLIC_DIR_NAME)
        return file.parentFile?.absolutePath == fallbackDir.absolutePath
    }

    private fun getAllBackupFiles(context: Context): List<File> {
        val publicDir = getPublicMutateDirectory()
        val publicFiles = if (publicDir.exists()) {
            publicDir.listFiles { file -> file.isFile && file.name.endsWith(".json") }?.toList() ?: emptyList()
        } else emptyList()

        val fallbackDir = getFallbackDirectory(context)
        val fallbackFiles = fallbackDir.listFiles { file -> file.isFile && file.name.endsWith(".json") }?.toList() ?: emptyList()

        val legacyDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), LEGACY_DIR_NAME)
        val legacyFiles = if (legacyDir.exists()) {
            legacyDir.listFiles { file -> file.isFile && file.name.endsWith(".json") }?.toList() ?: emptyList()
        } else emptyList()

        return (publicFiles + fallbackFiles + legacyFiles)
            .distinctBy { it.name }
            .sortedByDescending { it.lastModified() }
    }

    suspend fun performAutoBackup(
        context: Context,
        dao: com.serhiizbarazkyi.mutate.WebPageDao,
        password: String? = null
    ): File? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val pages = dao.getAllWebPages()
        if (pages.isEmpty()) return@withContext null
        try {
            val dateStr = SimpleDateFormat("yyyy-MM-dd_HHmmss", Locale.US).format(Date())
            val fileName = "mutate_auto_$dateStr.json"
            val file = writeBackupToPublicFolder(context, fileName) { stream ->
                exportStreaming(dao, stream, password)
            }

            pruneOldAutoBackups(context)

            file
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private fun pruneOldAutoBackups(context: Context) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            try {
                val resolver = context.contentResolver
                val collection = android.provider.MediaStore.Files.getContentUri(
                    android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY
                )
                val projection = arrayOf(
                    android.provider.MediaStore.MediaColumns._ID,
                    android.provider.MediaStore.MediaColumns.DATE_MODIFIED
                )
                val selection = "${android.provider.MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? AND " +
                        "(${android.provider.MediaStore.MediaColumns.RELATIVE_PATH} = ? OR " +
                        "${android.provider.MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?)"
                val selectionArgs = arrayOf(
                    "mutate_auto_%.json",
                    "${Environment.DIRECTORY_DOCUMENTS}/$PUBLIC_DIR_NAME/",
                    "${Environment.DIRECTORY_DOCUMENTS}/$PUBLIC_DIR_NAME/%"
                )
                val sortOrder = "${android.provider.MediaStore.MediaColumns.DATE_MODIFIED} DESC"

                val idsToDelete = mutableListOf<Long>()
                resolver.query(collection, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                    val idIdx = cursor.getColumnIndexOrThrow(android.provider.MediaStore.MediaColumns._ID)
                    var index = 0
                    while (cursor.moveToNext()) {
                        if (index >= MAX_AUTO_BACKUPS) {
                            idsToDelete.add(cursor.getLong(idIdx))
                        }
                        index++
                    }
                }
                idsToDelete.forEach { id ->
                    runCatching {
                        val itemUri = android.content.ContentUris.withAppendedId(collection, id)
                        resolver.delete(itemUri, null, null)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("BackupManager", "MediaStore auto-backup pruning failed: ${e.message}")
            }
        }

        val allFiles = getAllBackupFiles(context).filter { it.name.startsWith("mutate_auto_") }
        if (allFiles.size > MAX_AUTO_BACKUPS) {
            allFiles.drop(MAX_AUTO_BACKUPS).forEach { runCatching { it.delete() } }
        }
    }

    internal suspend fun exportStreaming(
        dao: com.serhiizbarazkyi.mutate.WebPageDao,
        outputStream: OutputStream,
        password: String? = null
    ) {
        if (password.isNullOrBlank()) {
            writePlainBackup(dao, outputStream, includeSecrets = false)
        } else {
            writeEncryptedBackup(dao, outputStream, password.trim())
        }
    }

    suspend fun exportManualToDocuments(
        context: Context,
        dao: com.serhiizbarazkyi.mutate.WebPageDao,
        password: String? = null
    ): File = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val dateStr = SimpleDateFormat("yyyy-MM-dd_HHmmss", Locale.US).format(Date())
        val fileName = "mutate_manual_$dateStr.json"
        writeBackupToPublicFolder(context, fileName) { stream ->
            exportStreaming(dao, stream, password)
        }
    }

    /**
     * Reliably writes backup directly into public Documents/Mutate/
     */
    private suspend fun writeBackupToPublicFolder(
        context: Context,
        fileName: String,
        writer: suspend (OutputStream) -> Unit
    ): File = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val publicDocs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        val mutateDir = File(publicDocs, PUBLIC_DIR_NAME)
        if (!mutateDir.exists()) {
            mutateDir.mkdirs()
        }
        val targetPublicFile = File(mutateDir, fileName)

        var writeSuccess = false
        var resolvedDisplayName = fileName

        // 1. Try MediaStore on Android 10+ with a 64 KB native write buffer
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            var insertedUri: android.net.Uri? = null
            try {
                val resolver = context.contentResolver
                val contentValues = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/json")
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOCUMENTS}/$PUBLIC_DIR_NAME/")
                }

                val collection = android.provider.MediaStore.Files.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val fileUri = resolver.insert(collection, contentValues)
                insertedUri = fileUri
                if (fileUri != null) {
                    val rawOut = resolver.openOutputStream(fileUri)
                    if (rawOut != null) {
                        BufferedOutputStream(rawOut, 64 * 1024).use { bufferedOut ->
                            writer(bufferedOut)
                            bufferedOut.flush()
                        }
                        writeSuccess = true
                        runCatching {
                            resolver.query(
                                fileUri,
                                arrayOf(android.provider.MediaStore.MediaColumns.DISPLAY_NAME),
                                null,
                                null,
                                null
                            )?.use { cursor ->
                                if (cursor.moveToFirst()) {
                                    val nameIdx = cursor.getColumnIndex(android.provider.MediaStore.MediaColumns.DISPLAY_NAME)
                                    if (nameIdx >= 0) {
                                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let {
                                            resolvedDisplayName = it
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        runCatching { resolver.delete(fileUri, null, null) }
                    }
                }
            } catch (e: Exception) {
                insertedUri?.let { uri ->
                    runCatching { context.contentResolver.delete(uri, null, null) }
                }
                if (e is kotlinx.coroutines.CancellationException) throw e
                android.util.Log.w("BackupManager", "MediaStore write failed, falling back to direct file: ${e.message}")
            }
        }

        if (writeSuccess) {
            return@withContext File(mutateDir, resolvedDisplayName)
        }

        // 2. Direct File fallback if MediaStore was unavailable
        try {
            BufferedOutputStream(targetPublicFile.outputStream(), 64 * 1024).use { bufferedOut ->
                writer(bufferedOut)
                bufferedOut.flush()
            }
        } catch (e: Exception) {
            runCatching { targetPublicFile.delete() }
            if (e is kotlinx.coroutines.CancellationException) throw e
            android.util.Log.w("BackupManager", "Direct file write failed, trying app storage: ${e.message}")
            val fallbackFile = File(getFallbackDirectory(context), fileName)
            try {
                BufferedOutputStream(fallbackFile.outputStream(), 64 * 1024).use { bufferedOut ->
                    writer(bufferedOut)
                    bufferedOut.flush()
                }
                return@withContext fallbackFile
            } catch (t: Throwable) {
                runCatching { fallbackFile.delete() }
                if (t is kotlinx.coroutines.CancellationException) throw t
                android.util.Log.e("BackupManager", "All write options failed: ${t.message}", t)
                throw t
            }
        }

        try {
            android.media.MediaScannerConnection.scanFile(
                context,
                arrayOf(targetPublicFile.absolutePath),
                arrayOf("application/json"),
                null
            )
        } catch (_: Exception) {}

        return@withContext targetPublicFile
    }

    @Suppress("DestructuringDeclaration")
    private suspend fun writePlainBackup(
        dao: com.serhiizbarazkyi.mutate.WebPageDao,
        outputStream: OutputStream,
        includeSecrets: Boolean = false
    ) {
        val pages = dao.getAllWebPages()

        val nonClosing = FastNonClosingOutputStream(outputStream)
        val bufferedWriter = BufferedWriter(OutputStreamWriter(nonClosing, Charsets.UTF_8), 64 * 1024)
        val writer = JsonWriter(bufferedWriter)
        // No indent produces compact JSON (30% smaller, 2x faster I/O)
        writer.beginObject()
        writer.name("version").value(BACKUP_FORMAT_VERSION)
        if (!includeSecrets) {
            writer.name("secretsExcluded").value(true)
        }

        writer.name("pages").beginArray()
        for (rawPage in pages) {
            val page = if (includeSecrets) {
                val decrypted = rawPage.decryptSecretsDetailed()
                if (decrypted.hasDecryptionFailure) {
                    throw GeneralSecurityException("SECRET_DECRYPTION_FAILED")
                }
                decrypted.page
            } else {
                rawPage
            }
            val pageContent = dao.getContentForPage(page.id)
            writer.beginObject()
            writer.name("id").value(page.id)
            writer.name("name").value(page.name)
            writer.name("url").value(page.url)
            writer.name("lastContent").value(pageContent?.lastContent.orEmpty())
            writer.name("oldContent").value(pageContent?.oldContent.orEmpty())
            writer.name("lastChecked").value(page.lastChecked)
            writer.name("hasChanges").value(page.hasChanges)
            writer.name("checkIntervalMin").value(page.checkIntervalMin)
            writer.name("cssSelector").value(page.cssSelector)
            writer.name("ignoreSelector").value(page.ignoreSelector)
            writer.name("keywords").value(page.keywords)
            writer.name("triggerType").value(page.triggerType.code)
            writer.name("category").value(page.category)
            writer.name("notifyOnErrors").value(page.notifyOnErrors)
            writer.name("isActive").value(page.isActive)
            writer.name("lastEtag").value(page.lastEtag)
            writer.name("lastModifiedHeader").value(page.lastModifiedHeader)
            writer.name("lastStatusCode").value(page.lastStatusCode)
            writer.name("lastResponseTimeMs").value(page.lastResponseTimeMs)
            writer.name("lastContentLengthBytes").value(page.lastContentLengthBytes)
            writer.name("colorTag").value(page.colorTag)
            writer.name("autoArchive").value(page.autoArchive)
            writer.name("regexPattern").value(page.regexPattern)
            writer.name("isDesktopMode").value(page.isDesktopMode)
            writer.name("isPinned").value(page.isPinned)
            writer.name("isCustomSchedule").value(page.isCustomSchedule)
            writer.name("scheduleDays").value(page.scheduleDays)
            writer.name("scheduleStartHour").value(page.scheduleStartHour)
            writer.name("scheduleEndHour").value(page.scheduleEndHour)
            writer.name("proxyType").value(page.proxyType)
            writer.name("proxyHost").value(page.proxyHost)
            writer.name("proxyPort").value(page.proxyPort)
            writer.name("proxyUsername").value(if (includeSecrets) page.proxyUsername else "")
            writer.name("proxyPassword").value(if (includeSecrets) page.proxyPassword else "")
            writer.name("customHeaders").value(if (includeSecrets) page.customHeaders else "")
            writer.name("isAdaptivePolling").value(page.isAdaptivePolling)
            writer.name("useJsRender").value(page.useJsRender)
            writer.name("triggerTypes").value(page.triggerTypes)
            writer.name("numericThreshold").value(page.numericThreshold)
            writer.name("keywordDisappeared").value(page.keywordDisappeared)
            writer.name("numericGreaterThan").value(page.numericGreaterThan)
            writer.name("jsRenderDelaySeconds").value(page.jsRenderDelaySeconds)
            writer.name("minChangeWords").value(page.minChangeWords)
            writer.name("createdAt").value(page.createdAt)
            writer.name("lastChangedAt").value(page.lastChangedAt)
            writer.name("errorSince").value(page.errorSince)
            writer.name("hasUnreadError").value(page.hasUnreadError)
            writer.name("totalChecks").value(page.totalChecks)
            writer.name("successChecks").value(page.successChecks)
            writer.name("notModifiedCount").value(page.notModifiedCount)
            writer.name("totalResponseTimeMs").value(page.totalResponseTimeMs)
            writer.endObject()
        }
        writer.endArray()

        writer.name("snapshots").beginArray()
        var lastSnapshotId = 0L
        val batchLimit = 100 // Keep batches bounded to avoid CursorWindow pressure on large diffs
        while (true) {
            val batch = dao.getSnapshotsBatch(lastSnapshotId, batchLimit)
            if (batch.isEmpty()) break
            for (snap in batch) {
                writer.beginObject()
                writer.name("id").value(snap.id)
                writer.name("pageId").value(snap.pageId)
                writer.name("timestamp").value(snap.timestamp)
                writer.name("addedCount").value(snap.addedCount)
                writer.name("removedCount").value(snap.removedCount)
                writer.name("addedText").value(snap.addedText)
                writer.name("removedText").value(snap.removedText)
                writer.name("archiveUrl").value(snap.archiveUrl)
                writer.endObject()
                lastSnapshotId = snap.id
            }
        }
        writer.endArray()

        writer.endObject()
        writer.flush()
        bufferedWriter.flush()
    }

    /**
     * Ultra-fast single-pass streaming encryption without disk buffering or memory allocations.
     */
    private suspend fun writeEncryptedBackup(
        dao: com.serhiizbarazkyi.mutate.WebPageDao,
        outputStream: OutputStream,
        password: String
    ) {
        val salt = ByteArray(16).apply { java.security.SecureRandom().nextBytes(this) }
        val iv = ByteArray(12).apply { java.security.SecureRandom().nextBytes(this) }

        val keySpec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val secretKey = try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            SecretKeySpec(factory.generateSecret(keySpec).encoded, "AES")
        } finally {
            keySpec.clearPassword()
        }

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(128, iv))

        val saltBase64 = Base64.getEncoder().encodeToString(salt)
        val ivBase64 = Base64.getEncoder().encodeToString(iv)

        // 1. Write envelope JSON header
        val header = "{\"version\":$BACKUP_FORMAT_VERSION,\"encrypted\":true,\"iterations\":$PBKDF2_ITERATIONS,\"salt\":\"$saltBase64\",\"iv\":\"$ivBase64\",\"cipherText\":\""
        outputStream.write(header.toByteArray(Charsets.UTF_8))
        outputStream.flush()

        // 2. Stream plain JSON directly into AES-GCM Cipher and Base64 encoder pipeline
        val nonClosing = FastNonClosingOutputStream(outputStream)
        val base64Out = Base64.getEncoder().wrap(nonClosing)
        val cipherOut = CipherOutputStream(base64Out, cipher)

        // Write full backup with decrypted secrets straight into the encrypted cipher stream
        writePlainBackup(dao, cipherOut, includeSecrets = true)
        cipherOut.close()

        // 3. Write closing envelope quote and bracket
        outputStream.write("\"}\n".toByteArray(Charsets.UTF_8))
        outputStream.flush()
    }

    fun cleanupStaleTempFiles(cacheDir: File, maxAgeMs: Long = 0L) {
        val now = System.currentTimeMillis()
        cacheDir.listFiles { file ->
            file.isFile && (file.name.startsWith("mutate_dec_") || file.name.startsWith("mutate_ct_"))
        }?.forEach { file ->
            if (maxAgeMs <= 0L || (now - file.lastModified()) >= maxAgeMs) {
                runCatching { file.delete() }
            }
        }
    }

    private fun skipUtf8Bom(stream: BufferedInputStream) {
        stream.mark(3)
        val b1 = stream.read()
        val b2 = stream.read()
        val b3 = stream.read()
        if (b1 != 0xEF || b2 != 0xBB || b3 != 0xBF) {
            stream.reset()
        }
    }

    fun isStreamEncrypted(inputStream: InputStream): Boolean {
        val buffered = BufferedInputStream(inputStream, 16 * 1024)
        skipUtf8Bom(buffered)
        val reader = JsonReader(InputStreamReader(buffered, Charsets.UTF_8))
        reader.isLenient = true
        try {
            if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                reader.beginObject()
                while (reader.hasNext()) {
                    val key = reader.nextName()
                    if (reader.peek() == JsonToken.NULL) {
                        reader.nextNull()
                        continue
                    }
                    if (key == "encrypted") {
                        return reader.nextBoolean()
                    } else {
                        reader.skipValue()
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            try { reader.close() } catch (_: Exception) {}
        }
        return false
    }

    private class BoundedInputStream(
        private val delegate: InputStream,
        private val maxBytes: Long
    ) : InputStream() {
        private var bytesReadTotal = 0L

        private fun addBytes(count: Int): Int {
            if (count > 0) {
                bytesReadTotal += count
                if (bytesReadTotal > maxBytes) {
                    throw IllegalArgumentException("BACKUP_TOO_LARGE")
                }
            }
            return count
        }

        override fun read(): Int {
            val b = delegate.read()
            if (b != -1) addBytes(1)
            return b
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            return addBytes(delegate.read(b, off, len))
        }

        override fun close() = delegate.close()
    }

    fun importFromStream(
        inputStream: InputStream,
        password: String? = null,
        cacheDir: File? = null
    ): ImportedBackup {
        if (cacheDir != null) {
            cleanupStaleTempFiles(cacheDir, maxAgeMs = 60L * 60L * 1000L)
        }
        val boundedInput = BoundedInputStream(inputStream, MAX_IMPORT_STREAM_BYTES)
        val buffered = BufferedInputStream(boundedInput, 64 * 1024)
        skipUtf8Bom(buffered)
        buffered.mark(16 * 1024)
        val envelope = peekEncryptedEnvelopeHeader(buffered, cacheDir)
        var tempDecryptedFile: File? = null
        try {
            if (envelope == null || !envelope.isEncrypted) {
                try {
                    buffered.reset()
                } catch (_: Exception) {
                    throw IllegalArgumentException("INVALID_BACKUP_FORMAT")
                }
                return parseBackupStream(buffered)
            }

            if (envelope.version != null && envelope.version != BACKUP_FORMAT_VERSION) {
                throw IllegalArgumentException("UNSUPPORTED_BACKUP_VERSION")
            }
            if (password.isNullOrBlank()) {
                throw GeneralSecurityException("PASSWORD_REQUIRED")
            }
            if (envelope.saltBase64.isBlank() || envelope.ivBase64.isBlank() ||
                envelope.iterations !in LEGACY_PBKDF2_ITERATIONS..MAX_PBKDF2_ITERATIONS
            ) {
                throw GeneralSecurityException("INVALID_ENCRYPTED_BACKUP")
            }

            val cipher = initDecryptCipher(
                saltBase64 = envelope.saltBase64,
                ivBase64 = envelope.ivBase64,
                iterations = envelope.iterations,
                password = password.trim()
            )

            val cipherSourceStream: InputStream = when {
                envelope.deferredCipherFile != null -> BufferedInputStream(FileInputStream(envelope.deferredCipherFile), 32 * 1024)
                envelope.deferredCipherBytes != null -> ByteArrayInputStream(envelope.deferredCipherBytes)
                else -> buffered
            }

            return cipherSourceStream.use { source ->
                if (cacheDir != null) {
                    tempDecryptedFile = File.createTempFile("mutate_dec_", ".json", cacheDir)
                    FileOutputStream(tempDecryptedFile).use { fileOut ->
                        BufferedOutputStream(fileOut, 32 * 1024).use { bufferedOut ->
                            streamDecryptJsonStringField(source, cipher, bufferedOut)
                            bufferedOut.flush()
                        }
                    }
                    FileInputStream(tempDecryptedFile).use { decryptedStream ->
                        parseBackupStream(decryptedStream)
                    }
                } else {
                    val memoryOut = ByteArrayOutputStream()
                    streamDecryptJsonStringField(source, cipher, memoryOut)
                    parseBackupStream(ByteArrayInputStream(memoryOut.toByteArray()))
                }
            }
        } finally {
            envelope?.deferredCipherFile?.let { runCatching { it.delete() } }
            tempDecryptedFile?.let { runCatching { it.delete() } }
        }
    }

    private class EncryptedEnvelopeHeader(
        val isEncrypted: Boolean,
        val version: Int?,
        val iterations: Int,
        val saltBase64: String,
        val ivBase64: String,
        val deferredCipherFile: File? = null,
        val deferredCipherBytes: ByteArray? = null
    )

    private fun peekEncryptedEnvelopeHeader(
        stream: BufferedInputStream,
        cacheDir: File?
    ): EncryptedEnvelopeHeader? {
        fun nextNonWsByte(): Int {
            while (true) {
                val b = stream.read()
                if (b == -1) return -1
                if (b != ' '.code && b != '\n'.code && b != '\r'.code && b != '\t'.code) return b
            }
        }

        fun readJsonStringToken(): String {
            val sb = StringBuilder()
            var escaped = false
            while (true) {
                val b = stream.read()
                if (b == -1) throw IllegalArgumentException("Unexpected EOF in JSON string")
                if (escaped) {
                    sb.append(b.toChar())
                    escaped = false
                } else if (b == '\\'.code) {
                    escaped = true
                } else if (b == '"'.code) {
                    return sb.toString()
                } else {
                    sb.append(b.toChar())
                    if (sb.length > 256) throw IllegalArgumentException("Header field too large")
                }
            }
        }

        fun readJsonPrimitiveToken(firstChar: Char): Pair<String, Int> {
            val sb = StringBuilder().append(firstChar)
            while (true) {
                val b = stream.read()
                if (b == -1 || b == ','.code || b == '}'.code ||
                    b == ' '.code || b == '\n'.code || b == '\r'.code || b == '\t'.code
                ) {
                    return sb.toString() to b
                }
                sb.append(b.toChar())
                if (sb.length > 64) throw IllegalArgumentException("Header token too large")
            }
        }

        fun copyJsonStringToOutput(out: OutputStream) {
            val buf = ByteArray(16 * 1024)
            var len = 0
            var totalChars = 0L
            var escaped = false
            while (true) {
                val b = stream.read()
                if (b == -1) throw IllegalArgumentException("Unexpected EOF in cipherText")
                totalChars++
                if (totalChars > MAX_IMPORT_CIPHERTEXT_CHARS) {
                    throw IllegalArgumentException("BACKUP_TOO_LARGE")
                }
                buf[len++] = b.toByte()
                if (len == buf.size) {
                    out.write(buf, 0, len)
                    len = 0
                }
                if (escaped) {
                    escaped = false
                } else if (b == '\\'.code) {
                    escaped = true
                } else if (b == '"'.code) {
                    if (len > 0) out.write(buf, 0, len)
                    return
                }
            }
        }

        fun skipNestedJsonValue(firstByte: Int) {
            var depth = 1
            var inString = false
            var escaped = false
            if (firstByte != '{'.code && firstByte != '['.code) return
            while (depth > 0) {
                val b = stream.read()
                if (b == -1) throw IllegalArgumentException("Unexpected EOF in nested JSON")
                if (inString) {
                    if (escaped) escaped = false
                    else if (b == '\\'.code) escaped = true
                    else if (b == '"'.code) inString = false
                } else {
                    when (b) {
                        '"'.code -> inString = true
                        '{'.code, '['.code -> depth++
                        '}'.code, ']'.code -> depth--
                    }
                }
            }
        }

        var deferredCipherFile: File? = null
        var deferredCipherBytes: ByteArray? = null

        try {
            val first = nextNonWsByte()
            if (first != '{'.code) return null

            var isEncrypted = false
            var envelopeVersion: Int? = null
            var iterations = LEGACY_PBKDF2_ITERATIONS
            var saltBase64 = ""
            var ivBase64 = ""
            var sawCipherText = false
            var pendingDelimiter = -1

            while (true) {
                val next = if (pendingDelimiter != -1) {
                    val d = pendingDelimiter
                    pendingDelimiter = -1
                    d
                } else {
                    nextNonWsByte()
                }
                if (next == '}'.code) {
                    return if (sawCipherText && isEncrypted) {
                        EncryptedEnvelopeHeader(
                            isEncrypted = true,
                            version = envelopeVersion,
                            iterations = iterations,
                            saltBase64 = saltBase64,
                            ivBase64 = ivBase64,
                            deferredCipherFile = deferredCipherFile,
                            deferredCipherBytes = deferredCipherBytes
                        )
                    } else {
                        deferredCipherFile?.let { runCatching { it.delete() } }
                        null
                    }
                }
                if (next == -1) {
                    deferredCipherFile?.let { runCatching { it.delete() } }
                    return null
                }
                if (next == ','.code) continue
                if (next != '"'.code) {
                    deferredCipherFile?.let { runCatching { it.delete() } }
                    return null
                }

                val key = readJsonStringToken()
                if (nextNonWsByte() != ':'.code) {
                    deferredCipherFile?.let { runCatching { it.delete() } }
                    return null
                }
                val valStart = nextNonWsByte()
                if (valStart == -1) {
                    deferredCipherFile?.let { runCatching { it.delete() } }
                    return null
                }

                if (key == "cipherText") {
                    if (valStart != '"'.code) {
                        deferredCipherFile?.let { runCatching { it.delete() } }
                        return null
                    }
                    sawCipherText = true
                    if (isEncrypted && saltBase64.isNotBlank() && ivBase64.isNotBlank()) {
                        // Stream cursor is positioned right at the first Base64 byte of cipherText
                        return EncryptedEnvelopeHeader(
                            isEncrypted = true,
                            version = envelopeVersion,
                            iterations = iterations,
                            saltBase64 = saltBase64,
                            ivBase64 = ivBase64
                        )
                    }
                    // Metadata has not appeared yet (reordered JSON): spool cipherText and read remaining keys
                    if (cacheDir != null) {
                        val ctFile = File.createTempFile("mutate_ct_", ".b64", cacheDir)
                        deferredCipherFile = ctFile
                        BufferedOutputStream(FileOutputStream(ctFile), 32 * 1024).use { out ->
                            copyJsonStringToOutput(out)
                            out.flush()
                        }
                    } else {
                        val mem = ByteArrayOutputStream()
                        copyJsonStringToOutput(mem)
                        deferredCipherBytes = mem.toByteArray()
                    }
                    continue
                }

                when (valStart) {
                    '"'.code -> {
                        val value = readJsonStringToken()
                        when (key) {
                            "salt" -> saltBase64 = value
                            "iv" -> ivBase64 = value
                        }
                    }
                    '{'.code, '['.code -> {
                        if (sawCipherText) {
                            skipNestedJsonValue(valStart)
                        } else {
                            deferredCipherFile?.let { runCatching { it.delete() } }
                            return null
                        }
                    }
                    else -> {
                        val [token, delimiter] = readJsonPrimitiveToken(valStart.toChar())
                        when (key) {
                            "encrypted" -> isEncrypted = token.equals("true", ignoreCase = true)
                            "version" -> envelopeVersion = token.toIntOrNull() ?: -1
                            "iterations" -> iterations = token.toIntOrNull() ?: LEGACY_PBKDF2_ITERATIONS
                        }
                        if (delimiter == '}'.code) {
                            return if (sawCipherText && isEncrypted) {
                                EncryptedEnvelopeHeader(
                                    isEncrypted = true,
                                    version = envelopeVersion,
                                    iterations = iterations,
                                    saltBase64 = saltBase64,
                                    ivBase64 = ivBase64,
                                    deferredCipherFile = deferredCipherFile,
                                    deferredCipherBytes = deferredCipherBytes
                                )
                            } else {
                                deferredCipherFile?.let { runCatching { it.delete() } }
                                null
                            }
                        }
                        if (delimiter == -1) {
                            deferredCipherFile?.let { runCatching { it.delete() } }
                            return null
                        }
                        if (delimiter == ','.code) pendingDelimiter = delimiter
                    }
                }
            }
        } catch (_: Exception) {
            deferredCipherFile?.let { runCatching { it.delete() } }
            return null
        }
    }

    private fun initDecryptCipher(
        saltBase64: String,
        ivBase64: String,
        iterations: Int,
        password: String
    ): Cipher {
        val salt = Base64.getDecoder().decode(saltBase64)
        val iv = Base64.getDecoder().decode(ivBase64)

        val keySpec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        val secretKey = try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            SecretKeySpec(factory.generateSecret(keySpec).encoded, "AES")
        } finally {
            keySpec.clearPassword()
        }

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        return cipher
    }

    private fun streamDecryptJsonStringField(
        inputStream: InputStream,
        cipher: Cipher,
        outputStream: OutputStream
    ) {
        val decoder = Base64.getDecoder()
        val rawBuf = ByteArray(32 * 1024)
        val base64Buf = ByteArray(32 * 1024)
        var base64Len = 0
        var escaped = false
        var finishedString = false

        while (!finishedString) {
            val bytesRead = inputStream.read(rawBuf)
            if (bytesRead == -1) {
                throw GeneralSecurityException("TRUNCATED_ENCRYPTED_BACKUP")
            }

            for (i in 0 until bytesRead) {
                val b = rawBuf[i]
                if (escaped) {
                    escaped = false
                    base64Buf[base64Len++] = b
                } else if (b == '\\'.code.toByte()) {
                    escaped = true
                } else if (b == '"'.code.toByte()) {
                    finishedString = true
                    break
                } else if (b != ' '.code.toByte() && b != '\n'.code.toByte() &&
                    b != '\r'.code.toByte() && b != '\t'.code.toByte()
                ) {
                    base64Buf[base64Len++] = b
                }

                if (base64Len == base64Buf.size) {
                    val alignedLen = (base64Len / 4) * 4
                    if (alignedLen > 0) {
                        val decoded = decoder.decode(base64Buf.copyOf(alignedLen))
                        val decrypted = cipher.update(decoded)
                        if (decrypted != null && decrypted.isNotEmpty()) {
                            outputStream.write(decrypted)
                        }
                        val leftover = base64Len - alignedLen
                        if (leftover > 0) {
                            System.arraycopy(base64Buf, alignedLen, base64Buf, 0, leftover)
                        }
                        base64Len = leftover
                    }
                }
            }
        }

        if (base64Len > 0) {
            val decoded = decoder.decode(base64Buf.copyOf(base64Len))
            val decrypted = cipher.update(decoded)
            if (decrypted != null && decrypted.isNotEmpty()) {
                outputStream.write(decrypted)
            }
        }

        // Verifies AES-GCM authentication tag across the entire payload before JsonReader runs
        val finalBytes = cipher.doFinal()
        if (finalBytes != null && finalBytes.isNotEmpty()) {
            outputStream.write(finalBytes)
        }
    }

    private fun parseBackupStream(inputStream: InputStream): ImportedBackup {
        val pagesList = mutableListOf<WebPage>()
        val originalIds = mutableListOf<Long>()
        val contentsList = mutableListOf<WebPageContent>()
        val snapshotsList = mutableListOf<PageSnapshot>()
        var totalTextChars = 0L

        fun trackImportedText(length: Int) {
            totalTextChars += length
            if (totalTextChars > MAX_IMPORT_TOTAL_TEXT_CHARS) {
                throw IllegalArgumentException("BACKUP_LIMIT_EXCEEDED")
            }
        }

        val reader = JsonReader(InputStreamReader(inputStream, Charsets.UTF_8))
        reader.isLenient = true

        if (reader.peek() == JsonToken.BEGIN_ARRAY) {
            reader.beginArray()
            while (reader.hasNext()) {
                if (pagesList.size >= MAX_IMPORT_PAGES) {
                    throw IllegalArgumentException("BACKUP_LIMIT_EXCEEDED")
                }
                val [page, oldId, content] = parseWebPageAndContent(reader)
                trackImportedText(content.lastContent.length + content.oldContent.length)
                pagesList.add(page)
                originalIds.add(oldId)
                contentsList.add(content)
            }
            reader.endArray()
            reader.close()
            return ImportedBackup(pagesList, originalIds, contentsList, snapshotsList)
        }

        var secretsExcluded = false
        var hasPagesField = false
        var hasEncryptedFlag = false

        reader.beginObject()
        while (reader.hasNext()) {
            val fieldName = reader.nextName()
            if (reader.peek() == JsonToken.NULL) {
                reader.nextNull()
                continue
            }
            when (fieldName) {
                "version" -> {
                    val version = reader.nextInt()
                    if (version != BACKUP_FORMAT_VERSION) {
                        throw IllegalArgumentException("UNSUPPORTED_BACKUP_VERSION")
                    }
                }
                "encrypted" -> {
                    if (reader.nextBoolean()) {
                        hasEncryptedFlag = true
                    }
                }
                "secretsExcluded" -> secretsExcluded = reader.nextBoolean()
                "pages" -> {
                    if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                        hasPagesField = true
                        reader.beginArray()
                        while (reader.hasNext()) {
                            if (pagesList.size >= MAX_IMPORT_PAGES) {
                                throw IllegalArgumentException("BACKUP_LIMIT_EXCEEDED")
                            }
                            val [page, oldId, content] = parseWebPageAndContent(reader)
                            trackImportedText(content.lastContent.length + content.oldContent.length)
                            pagesList.add(page)
                            originalIds.add(oldId)
                            contentsList.add(content)
                        }
                        reader.endArray()
                    } else {
                        throw IllegalArgumentException("INVALID_BACKUP_FORMAT")
                    }
                }
                "snapshots" -> {
                    if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            if (snapshotsList.size >= MAX_IMPORT_SNAPSHOTS) {
                                throw IllegalArgumentException("BACKUP_LIMIT_EXCEEDED")
                            }
                            val snap = parseSnapshot(reader)
                            trackImportedText(snap.addedText.length + snap.removedText.length)
                            snapshotsList.add(snap)
                        }
                        reader.endArray()
                    } else {
                        reader.skipValue()
                    }
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        reader.close()

        if (hasEncryptedFlag) {
            throw GeneralSecurityException("INVALID_ENCRYPTED_BACKUP")
        }
        if (!hasPagesField) {
            throw IllegalArgumentException("INVALID_BACKUP_FORMAT")
        }

        return ImportedBackup(
            pages = pagesList,
            originalPageIds = originalIds,
            contents = contentsList,
            snapshots = snapshotsList,
            secretsExcluded = secretsExcluded
        )
    }

    private fun sanitizeImportedHeaders(rawHeaders: String): String {
        if (rawHeaders.isBlank()) return ""
        return rawHeaders.take(16_384)
            .lines()
            .map { it.trim() }
            .filter { line ->
                val colonIdx = line.indexOf(':')
                colonIdx > 0 &&
                        line.substring(0, colonIdx).trim().isNotBlank() &&
                        line.substring(colonIdx + 1).trim().isNotBlank() &&
                        !line.contains('\u0000')
            }
            .joinToString("\n")
    }

    private fun validateHttpUrlOrThrow(rawUrl: String): String {
        val trimmed = rawUrl.trim().take(4096)
        if (!isHttpOrHttpsUrl(trimmed)) {
            throw IllegalArgumentException("INVALID_BACKUP_URL")
        }
        return trimmed
    }

    private fun validateOptionalHttpUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().take(4096)
        return if (trimmed.isNotEmpty() && isHttpOrHttpsUrl(trimmed)) trimmed else ""
    }

    private fun parseWebPageAndContent(reader: JsonReader): Triple<WebPage, Long, WebPageContent> {
        var id = 0L
        var name = ""
        var url = ""
        var lastChecked = 0L
        var hasChanges = false
        var checkIntervalMin = 15L
        var cssSelector = ""
        var ignoreSelector = ""
        var keywords = ""
        var triggerType = 0
        var category = "General"
        var notifyOnErrors = true
        var isActive = true
        var lastEtag = ""
        var lastModifiedHeader = ""
        var lastStatusCode = 200
        var lastResponseTimeMs = 0L
        var lastContentLengthBytes = 0L
        var colorTag = 0
        var autoArchive = false
        var regexPattern = ""
        var isDesktopMode = false
        var isPinned = false
        var isCustomSchedule = false
        var scheduleDays = 127
        var scheduleStartHour = 9
        var scheduleEndHour = 18
        var proxyType = 0
        var proxyHost = ""
        var proxyPort = 0
        var proxyUsername = ""
        var proxyPassword = ""
        var customHeaders = ""
        var isAdaptivePolling = true
        var useJsRender = true
        var triggerTypes = ""
        var numericThreshold = ""
        var keywordDisappeared = ""
        var numericGreaterThan = ""
        var jsRenderDelaySeconds = 0
        var minChangeWords = 0
        var createdAt = 0L
        var lastChangedAt = 0L
        var errorSince = 0L
        var hasUnreadError = false
        var totalChecks = 0L
        var successChecks = 0L
        var notModifiedCount = 0L
        var totalResponseTimeMs = 0L
        var lastContent = ""
        var oldContent = ""

        reader.beginObject()
        while (reader.hasNext()) {
            val fieldName = reader.nextName()
            if (reader.peek() == JsonToken.NULL) {
                reader.nextNull()
                continue
            }
            when (fieldName) {
                "id" -> id = reader.nextLong()
                "name" -> name = reader.nextString()
                "url" -> url = reader.nextString()
                "lastChecked" -> lastChecked = reader.nextLong()
                "hasChanges" -> hasChanges = reader.nextBoolean()
                "checkIntervalMin" -> checkIntervalMin = reader.nextLong()
                "cssSelector" -> cssSelector = reader.nextString()
                "ignoreSelector" -> ignoreSelector = reader.nextString()
                "keywords" -> keywords = reader.nextString()
                "triggerType" -> triggerType = reader.nextInt()
                "category" -> category = reader.nextString()
                "notifyOnErrors" -> notifyOnErrors = reader.nextBoolean()
                "isActive" -> isActive = reader.nextBoolean()
                "lastEtag" -> lastEtag = reader.nextString()
                "lastModifiedHeader" -> lastModifiedHeader = reader.nextString()
                "lastStatusCode" -> lastStatusCode = reader.nextInt()
                "lastResponseTimeMs" -> lastResponseTimeMs = reader.nextLong()
                "lastContentLengthBytes" -> lastContentLengthBytes = reader.nextLong()
                "colorTag" -> colorTag = reader.nextInt()
                "autoArchive" -> autoArchive = reader.nextBoolean()
                "regexPattern" -> regexPattern = reader.nextString()
                "isDesktopMode" -> isDesktopMode = reader.nextBoolean()
                "isPinned" -> isPinned = reader.nextBoolean()
                "isCustomSchedule" -> isCustomSchedule = reader.nextBoolean()
                "scheduleDays" -> scheduleDays = reader.nextInt()
                "scheduleStartHour" -> scheduleStartHour = reader.nextInt()
                "scheduleEndHour" -> scheduleEndHour = reader.nextInt()
                "proxyType" -> proxyType = reader.nextInt()
                "proxyHost" -> proxyHost = reader.nextString()
                "proxyPort" -> proxyPort = reader.nextInt()
                "proxyUsername" -> proxyUsername = reader.nextString()
                "proxyPassword" -> proxyPassword = reader.nextString()
                "customHeaders" -> customHeaders = reader.nextString()
                "isAdaptivePolling" -> isAdaptivePolling = reader.nextBoolean()
                "useJsRender" -> useJsRender = reader.nextBoolean()
                "triggerTypes" -> triggerTypes = reader.nextString()
                "numericThreshold" -> numericThreshold = reader.nextString()
                "keywordDisappeared" -> keywordDisappeared = reader.nextString()
                "numericGreaterThan" -> numericGreaterThan = reader.nextString()
                "jsRenderDelaySeconds" -> jsRenderDelaySeconds = reader.nextInt()
                "minChangeWords" -> minChangeWords = reader.nextInt()
                "createdAt" -> createdAt = reader.nextLong()
                "lastChangedAt" -> lastChangedAt = reader.nextLong()
                "errorSince" -> errorSince = reader.nextLong()
                "hasUnreadError" -> hasUnreadError = reader.nextBoolean()
                "totalChecks" -> totalChecks = reader.nextLong()
                "successChecks" -> successChecks = reader.nextLong()
                "notModifiedCount" -> notModifiedCount = reader.nextLong()
                "totalResponseTimeMs" -> totalResponseTimeMs = reader.nextLong()
                "lastContent" -> lastContent = reader.nextString()
                "oldContent" -> oldContent = reader.nextString()
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        val validUrl = validateHttpUrlOrThrow(url)
        val validProxyType = if (proxyType in 0..2) proxyType else 0
        val validProxyHost = proxyHost.trim().take(256).takeIf { host ->
            host.isNotEmpty() && !host.any { it.isWhitespace() || it.isISOControl() }
        }.orEmpty()
        val validProxyPort = if (proxyPort in 1..65535) proxyPort else 0
        val validScheduleDays = (scheduleDays and 127).let { if (it == 0 && isCustomSchedule) 127 else it }

        val page = WebPage(
            id = 0L,
            url = validUrl,
            name = name.trim().take(512).ifBlank { getDomain(validUrl) },
            lastChecked = lastChecked.coerceAtLeast(0L),
            hasChanges = hasChanges,
            checkIntervalMin = checkIntervalMin.coerceIn(15L, 43_200L),
            cssSelector = cssSelector.trim().take(8_192),
            ignoreSelector = ignoreSelector.trim().take(16_384),
            regexPattern = regexPattern.trim().take(2_048),
            keywords = keywords.trim().take(4_096),
            triggerType = TriggerType.fromCode(triggerType),
            category = category.trim().take(128).ifBlank { "General" },
            notifyOnErrors = notifyOnErrors,
            isActive = isActive,
            lastEtag = lastEtag.trim().take(512),
            lastModifiedHeader = lastModifiedHeader.trim().take(512),
            lastStatusCode = lastStatusCode,
            lastResponseTimeMs = lastResponseTimeMs.coerceAtLeast(0L),
            lastContentLengthBytes = lastContentLengthBytes.coerceAtLeast(0L),
            colorTag = if (colorTag in 0..5) colorTag else 0,
            autoArchive = autoArchive,
            isDesktopMode = isDesktopMode,
            isPinned = isPinned,
            isCustomSchedule = isCustomSchedule,
            scheduleDays = validScheduleDays,
            scheduleStartHour = scheduleStartHour.coerceIn(0, 23),
            scheduleEndHour = scheduleEndHour.coerceIn(0, 23),
            proxyType = if (validProxyType != 0 && validProxyHost.isNotBlank() && validProxyPort > 0) validProxyType else 0,
            proxyHost = validProxyHost,
            proxyPort = validProxyPort,
            proxyUsername = proxyUsername.trim().take(256),
            proxyPassword = proxyPassword.trim().take(1_024),
            customHeaders = sanitizeImportedHeaders(customHeaders),
            isAdaptivePolling = isAdaptivePolling,
            useJsRender = useJsRender,
            triggerTypes = triggerTypes.trim().take(256),
            numericThreshold = numericThreshold.trim().take(64),
            keywordDisappeared = keywordDisappeared.trim().take(4_096),
            numericGreaterThan = numericGreaterThan.trim().take(64),
            jsRenderDelaySeconds = jsRenderDelaySeconds.coerceIn(0, 30),
            minChangeWords = minChangeWords.coerceIn(0, 10_000),
            createdAt = createdAt.coerceAtLeast(0L),
            lastChangedAt = lastChangedAt.coerceAtLeast(0L),
            errorSince = errorSince.coerceAtLeast(0L),
            hasUnreadError = hasUnreadError,
            totalChecks = totalChecks.coerceAtLeast(0L),
            successChecks = successChecks.coerceIn(0L, totalChecks.coerceAtLeast(0L)),
            notModifiedCount = notModifiedCount.coerceIn(0L, successChecks.coerceIn(0L, totalChecks.coerceAtLeast(0L))),
            totalResponseTimeMs = totalResponseTimeMs.coerceAtLeast(0L)
        )
        val content = WebPageContent(
            pageId = 0L,
            lastContent = lastContent.take(MAX_STORED_CONTENT_CHARS),
            oldContent = oldContent.take(MAX_STORED_CONTENT_CHARS)
        )

        return Triple(page, id, content)
    }

    private fun parseSnapshot(reader: JsonReader): PageSnapshot {
        var pageId = 0L
        var timestamp = 0L
        var addedCount = 0
        var removedCount = 0
        var addedText = ""
        var removedText = ""
        var archiveUrl = ""

        reader.beginObject()
        while (reader.hasNext()) {
            val fieldName = reader.nextName()
            if (reader.peek() == JsonToken.NULL) {
                reader.nextNull()
                continue
            }
            when (fieldName) {
                "id" -> reader.skipValue()
                "pageId" -> pageId = reader.nextLong()
                "timestamp" -> timestamp = reader.nextLong()
                "addedCount" -> addedCount = reader.nextInt()
                "removedCount" -> removedCount = reader.nextInt()
                "addedText" -> addedText = reader.nextString()
                "removedText" -> removedText = reader.nextString()
                "archiveUrl" -> archiveUrl = reader.nextString()
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        return PageSnapshot(
            id = 0L,
            pageId = pageId,
            timestamp = timestamp.coerceAtLeast(0L),
            addedCount = addedCount.coerceAtLeast(0),
            removedCount = removedCount.coerceAtLeast(0),
            addedText = addedText.take(MAX_STORED_CONTENT_CHARS),
            removedText = removedText.take(MAX_STORED_CONTENT_CHARS),
            archiveUrl = validateOptionalHttpUrl(archiveUrl)
        )
    }
}