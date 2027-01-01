package com.example.aichat.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.aichat.R

/**
 * Display font for the brand accents (title, drawer headings, buttons, provider name).
 *
 * Name kept as HackedFontFamily so every screen picks it up without changes. It is Russo One (SIL OFL),
 * bundled as res/font/russo_one.ttf (Regular 400 only). Bundled, so it works offline and needs no Google Play
 * services. Cyrillic is supported. Bold requests are synthesized by the system from this Regular file.
 *
 * Fallback: if the font file cannot be loaded, Compose uses the system default font, so text still shows.
 * Body text stays on the system font.
 */
val HackedFontFamily: FontFamily = FontFamily(
    Font(R.font.russo_one, FontWeight.Normal)
)
