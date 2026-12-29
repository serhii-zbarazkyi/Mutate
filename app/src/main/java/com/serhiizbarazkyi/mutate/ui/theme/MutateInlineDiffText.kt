package com.serhiizbarazkyi.mutate.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.serhiizbarazkyi.mutate.util.InlineDiffKind
import com.serhiizbarazkyi.mutate.util.InlineDiffSegment

@Composable
fun rememberInlineDiffStyles(): Pair<SpanStyle, SpanStyle> {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val activeColor = MutateStatusColors.active()
    val errorColor = MaterialTheme.colorScheme.error

    val addedStyle = SpanStyle(
        color = activeColor,
        background = activeColor.copy(alpha = if (isDark) 0.22f else 0.16f),
        fontWeight = FontWeight.Medium
    )
    val removedStyle = SpanStyle(
        color = errorColor,
        background = errorColor.copy(alpha = if (isDark) 0.22f else 0.14f),
        textDecoration = TextDecoration.LineThrough
    )
    return addedStyle to removedStyle
}

fun buildInlineDiffAnnotatedString(
    segments: List<InlineDiffSegment>,
    addedStyle: SpanStyle,
    removedStyle: SpanStyle,
    equalColor: Color = Color.Unspecified
): AnnotatedString = buildAnnotatedString {
    val equalStyle = SpanStyle(color = equalColor)
    var prevSeg: InlineDiffSegment? = null
    for (seg in segments) {
        if (prevSeg != null &&
            prevSeg.kind == InlineDiffKind.REMOVED &&
            seg.kind == InlineDiffKind.ADDED &&
            prevSeg.text.lastOrNull()?.isWhitespace() != true &&
            seg.text.firstOrNull()?.isWhitespace() != true
        ) {
            pushStyle(equalStyle)
            append(' ')
            pop()
        }
        val style = when (seg.kind) {
            InlineDiffKind.EQUAL -> equalStyle
            InlineDiffKind.ADDED -> addedStyle
            InlineDiffKind.REMOVED -> removedStyle
        }
        pushStyle(style)
        append(seg.text)
        pop()
        prevSeg = seg
    }
}

fun buildAddedOnlyAnnotatedString(
    segments: List<InlineDiffSegment>,
    addedStyle: SpanStyle,
    equalColor: Color = Color.Unspecified
): AnnotatedString = buildAnnotatedString {
    val equalStyle = SpanStyle(color = equalColor)
    for (seg in segments) {
        if (seg.kind == InlineDiffKind.REMOVED) continue
        pushStyle(if (seg.kind == InlineDiffKind.ADDED) addedStyle else equalStyle)
        append(seg.text)
        pop()
    }
}

fun buildRemovedOnlyAnnotatedString(
    segments: List<InlineDiffSegment>,
    removedStyle: SpanStyle,
    equalColor: Color = Color.Unspecified
): AnnotatedString = buildAnnotatedString {
    val equalStyle = SpanStyle(color = equalColor)
    for (seg in segments) {
        if (seg.kind == InlineDiffKind.ADDED) continue
        pushStyle(if (seg.kind == InlineDiffKind.REMOVED) removedStyle else equalStyle)
        append(seg.text)
        pop()
    }
}