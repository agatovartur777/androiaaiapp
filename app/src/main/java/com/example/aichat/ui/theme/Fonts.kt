package com.example.aichat.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.aichat.R

/**
 * Headings font (Russo One, SIL OFL), bundled as res/font/russo_one.ttf, Regular 400 only.
 * Used for the secondary headings and buttons. Cyrillic is supported. Bold is synthesized by the system.
 * Fallback: if the file cannot be loaded, the system default font is used.
 */
val HackedFontFamily: FontFamily = FontFamily(
    Font(R.font.russo_one, FontWeight.Normal)
)

/**
 * Glitch font for the main headings only (chat header «AI ROOM», drawer «ИСТОРИЯ», settings «НАСТРОЙКИ»,
 * onboarding titles). Rubik Glitch (SIL OFL), bundled as res/font/rubik_glitch.ttf, Regular 400 only.
 * Cyrillic is supported. Fallback: the system default font if the file cannot be loaded.
 */
val GlitchFontFamily: FontFamily = FontFamily(
    Font(R.font.rubik_glitch, FontWeight.Normal)
)
