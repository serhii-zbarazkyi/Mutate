package com.serhiizbarazkyi.mutate.util

import kotlin.math.min

enum class InlineDiffKind {
    EQUAL,
    ADDED,
    REMOVED
}

data class InlineDiffSegment(
    val text: String,
    val kind: InlineDiffKind
)

data class ChangedFragmentPair(
    val removedText: String,
    val addedText: String,
    val segments: List<InlineDiffSegment>
)

data class StructuredDiff(
    val modified: List<ChangedFragmentPair>,
    val addedOnly: List<String>,
    val removedOnly: List<String>,
    val addedHighlightsByIndex: Map<Int, List<InlineDiffSegment>>,
    val removedHighlightsByIndex: Map<Int, List<InlineDiffSegment>>
) {
    val totalCardsCount: Int
        get() = modified.size + addedOnly.size + removedOnly.size
}

private const val MAX_INLINE_DIFF_TOKENS = 450
private const val MIN_DICE_SIMILARITY = 0.50

private val WORD_DIFF_TOKEN_REGEX = Regex(
    """\s+|\d{1,3}(?:[\u00A0\u202F ]\d{3})+(?:[.,]\d+)?|\d+(?:[.,]\d+)+|[\p{L}_][\p{L}\p{N}_]*(?:[.,]\d+)+|[\p{L}\p{N}_]+(?:['’-][\p{L}\p{N}_]+)*|[^\s\p{L}\p{N}_]"""
)

internal fun tokenizeForWordDiff(text: String): List<String> =
    WORD_DIFF_TOKEN_REGEX.findAll(text).map { it.value }.toList()

private fun countWordTokens(tokens: List<String>): Map<String, Int> {
    val counts = HashMap<String, Int>()
    for (token in tokens) {
        if (token.any { it.isLetterOrDigit() }) {
            val key = token.lowercase()
            counts[key] = (counts[key] ?: 0) + 1
        }
    }
    return counts
}

private fun computePairScore(oldText: String, newText: String): Double? {
    val oldTokens = countWordTokens(tokenizeForWordDiff(oldText))
    val newTokens = countWordTokens(tokenizeForWordDiff(newText))
    val totalOld = oldTokens.values.sum()
    val totalNew = newTokens.values.sum()
    if (totalOld == 0 || totalNew == 0) return null

    var commonCount = 0
    var commonStrongAnchors = 0
    for ([key, oldCount] in oldTokens) {
        val newCount = newTokens[key] ?: continue
        val overlap = min(oldCount, newCount)
        commonCount += overlap
        if (key.length >= 2) {
            commonStrongAnchors += overlap
        }
    }

    val dice = (2.0 * commonCount) / (totalOld + totalNew).toDouble()
    if (dice < MIN_DICE_SIMILARITY) return null

    val maxSize = maxOf(totalOld, totalNew)
    val requiredAnchors = if (maxSize <= 2) 1 else 2
    if (commonStrongAnchors < requiredAnchors) return null

    return dice
}

internal fun computeInlineWordDiff(
    oldText: String,
    newText: String,
    maxTokens: Int = MAX_INLINE_DIFF_TOKENS
): List<InlineDiffSegment>? {
    val oldTokens = tokenizeForWordDiff(oldText)
    val newTokens = tokenizeForWordDiff(newText)
    val n = oldTokens.size
    val m = newTokens.size
    if (n == 0 || m == 0 || n > maxTokens || m > maxTokens) return null

    // Trim common prefix and suffix to shrink the LCS DP matrix for typical edits.
    var prefix = 0
    val minLen = min(n, m)
    while (prefix < minLen && oldTokens[prefix] == newTokens[prefix]) {
        prefix++
    }

    var oldEnd = n
    var newEnd = m
    while (oldEnd > prefix && newEnd > prefix && oldTokens[oldEnd - 1] == newTokens[newEnd - 1]) {
        oldEnd--
        newEnd--
    }

    val midOldLen = oldEnd - prefix
    val midNewLen = newEnd - prefix

    val rawSegments = ArrayList<InlineDiffSegment>(n + m)
    if (prefix > 0) {
        rawSegments.add(
            InlineDiffSegment(
                text = oldTokens.subList(0, prefix).joinToString(""),
                kind = InlineDiffKind.EQUAL
            )
        )
    }

    if (midOldLen > 0 || midNewLen > 0) {
        val cols = midNewLen + 1
        val dp = IntArray((midOldLen + 1) * cols)
        for (i in midOldLen - 1 downTo 0) {
            val rowOffset = i * cols
            val nextRowOffset = (i + 1) * cols
            val oldTok = oldTokens[prefix + i]
            for (j in midNewLen - 1 downTo 0) {
                dp[rowOffset + j] = if (oldTok == newTokens[prefix + j]) {
                    dp[nextRowOffset + j + 1] + 1
                } else {
                    maxOf(dp[nextRowOffset + j], dp[rowOffset + j + 1])
                }
            }
        }

        var i = 0
        var j = 0
        while (i < midOldLen && j < midNewLen) {
            val oldTok = oldTokens[prefix + i]
            val newTok = newTokens[prefix + j]
            if (oldTok == newTok) {
                rawSegments.add(InlineDiffSegment(oldTok, InlineDiffKind.EQUAL))
                i++
                j++
            } else if (dp[(i + 1) * cols + j] >= dp[i * cols + j + 1]) {
                rawSegments.add(InlineDiffSegment(oldTok, InlineDiffKind.REMOVED))
                i++
            } else {
                rawSegments.add(InlineDiffSegment(newTok, InlineDiffKind.ADDED))
                j++
            }
        }
        while (i < midOldLen) {
            rawSegments.add(InlineDiffSegment(oldTokens[prefix + i], InlineDiffKind.REMOVED))
            i++
        }
        while (j < midNewLen) {
            rawSegments.add(InlineDiffSegment(newTokens[prefix + j], InlineDiffKind.ADDED))
            j++
        }
    }

    if (oldEnd < n) {
        rawSegments.add(
            InlineDiffSegment(
                text = oldTokens.subList(oldEnd, n).joinToString(""),
                kind = InlineDiffKind.EQUAL
            )
        )
    }

    val merged = mergeDiffSegments(rawSegments)
    var equalNonWs = 0
    var changedNonWs = 0
    for ([text, kind] in merged) {
        val count = tokenizeForWordDiff(text).count { it.any { ch -> ch.isLetterOrDigit() } }
        if (kind == InlineDiffKind.EQUAL) equalNonWs += count else changedNonWs += count
    }
    if (equalNonWs == 0 || changedNonWs > equalNonWs * 2) return null

    return merged
}

private fun mergeDiffSegments(raw: List<InlineDiffSegment>): List<InlineDiffSegment> {
    if (raw.isEmpty()) return emptyList()

    val coalesced = ArrayList<InlineDiffSegment>(raw.size)
    for ([text, kind] in raw) {
        if (text.isEmpty()) continue
        val last = coalesced.lastOrNull()
        if (last != null && last.kind == kind) {
            coalesced[coalesced.lastIndex] = InlineDiffSegment(last.text + text, last.kind)
        } else {
            coalesced.add(InlineDiffSegment(text, kind))
        }
    }

    // Group contiguous changed runs bridged only by whitespace-only EQUAL segments
    // so multi-word replacements collapse into one clean REMOVED + ADDED pair
    // without introducing duplicate spaces in added-only / removed-only outputs.
    val result = ArrayList<InlineDiffSegment>(coalesced.size)
    var idx = 0
    while (idx < coalesced.size) {
        val current = coalesced[idx]
        if (current.kind == InlineDiffKind.EQUAL) {
            result.add(current)
            idx++
            continue
        }

        val removedBuilder = StringBuilder()
        val addedBuilder = StringBuilder()
        var hasRemoved = false
        var hasAdded = false
        var runEnd = idx

        while (runEnd < coalesced.size) {
            val seg = coalesced[runEnd]
            if (seg.kind == InlineDiffKind.EQUAL) {
                val hasMoreChangesAfterSpace =
                    seg.text.isBlank() &&
                            runEnd + 1 < coalesced.size &&
                            coalesced[runEnd + 1].kind != InlineDiffKind.EQUAL
                if (!hasMoreChangesAfterSpace) break
                removedBuilder.append(seg.text)
                addedBuilder.append(seg.text)
            } else if (seg.kind == InlineDiffKind.REMOVED) {
                hasRemoved = true
                removedBuilder.append(seg.text)
            } else {
                hasAdded = true
                addedBuilder.append(seg.text)
            }
            runEnd++
        }

        if (hasRemoved) {
            result.add(InlineDiffSegment(removedBuilder.toString(), InlineDiffKind.REMOVED))
        }
        if (hasAdded) {
            result.add(InlineDiffSegment(addedBuilder.toString(), InlineDiffKind.ADDED))
        }
        idx = runEnd
    }

    return result
}

private data class PairCandidate(
    val removedIdx: Int,
    val addedIdx: Int,
    val score: Double
)

fun buildStructuredDiff(
    removed: List<String>,
    added: List<String>
): StructuredDiff {
    if (removed.isEmpty() || added.isEmpty()) {
        return StructuredDiff(
            modified = emptyList(),
            addedOnly = added,
            removedOnly = removed,
            addedHighlightsByIndex = emptyMap(),
            removedHighlightsByIndex = emptyMap()
        )
    }

    val candidates = mutableListOf<PairCandidate>()
    for (rIdx in removed.indices) {
        for (aIdx in added.indices) {
            val score = computePairScore(removed[rIdx], added[aIdx]) ?: continue
            candidates.add(PairCandidate(rIdx, aIdx, score))
        }
    }
    candidates.sortByDescending { it.score }

    val usedRemoved = BooleanArray(removed.size)
    val usedAdded = BooleanArray(added.size)
    val matchedByAddedIdx = HashMap<Int, ChangedFragmentPair>()
    val addedHighlights = HashMap<Int, List<InlineDiffSegment>>()
    val removedHighlights = HashMap<Int, List<InlineDiffSegment>>()

    for ([removedIdx, addedIdx] in candidates) {
        if (usedRemoved[removedIdx] || usedAdded[addedIdx]) continue
        val segments = computeInlineWordDiff(removed[removedIdx], added[addedIdx])
            ?: continue
        usedRemoved[removedIdx] = true
        usedAdded[addedIdx] = true
        matchedByAddedIdx[addedIdx] = ChangedFragmentPair(
            removedText = removed[removedIdx],
            addedText = added[addedIdx],
            segments = segments
        )
        addedHighlights[addedIdx] = segments
        removedHighlights[removedIdx] = segments
    }

    val modified = added.indices.mapNotNull { matchedByAddedIdx[it] }
    val addedOnly = added.indices.filterNot { usedAdded[it] }.map { added[it] }
    val removedOnly = removed.indices.filterNot { usedRemoved[it] }.map { removed[it] }

    return StructuredDiff(
        modified = modified,
        addedOnly = addedOnly,
        removedOnly = removedOnly,
        addedHighlightsByIndex = addedHighlights,
        removedHighlightsByIndex = removedHighlights
    )
}

fun buildStructuredDiff(diff: DiffResult): StructuredDiff =
    buildStructuredDiff(removed = diff.removed, added = diff.added)