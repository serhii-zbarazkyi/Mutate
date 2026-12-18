package com.serhiizbarazkyi.mutate

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color

enum class SiteColorTag(
    val id: Int,
    @get:StringRes val labelRes: Int,
    val color: Color
) {
    NONE(0, R.string.color_tag_none, Color.Transparent),
    RED(1, R.string.color_tag_red, Color(0xFFE53935)),
    YELLOW(2, R.string.color_tag_yellow, Color(0xFFFBC02D)),
    BLUE(4, R.string.color_tag_blue, Color(0xFF1E88E5)),
    GREEN(3, R.string.color_tag_green, Color(0xFF43A047)),
    PURPLE(5, R.string.color_tag_purple, Color(0xFF8E24AA));

    companion object {
        fun fromId(id: Int): SiteColorTag = entries.find { it.id == id } ?: NONE
    }
}
