package com.nad.riyadalsalheen.model

/** The app's themes, saved by name. */
enum class AppTheme(val isDark: Boolean) { LIGHT(false), DARK(true), SEPIA(false), GRUVBOX(true), BLACK(true) }

/** The sections after the hadith's text, each open or closed on every hadith; saved by name. */
enum class Section(val startsOpen: Boolean) { MEANINGS(true), BENEFITS(true), NARRATORS(false) }

/** The hadith text's size, in sp. */
object TextSize {
    const val MIN = 17f
    const val MAX = 38f
    const val STEP = 3f
    const val DEFAULT = 23f
}
