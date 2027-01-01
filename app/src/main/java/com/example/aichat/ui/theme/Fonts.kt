package com.example.aichat.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import com.example.aichat.R

/**
 * Display font for the brand accents (title, drawer headings, buttons, provider name).
 *
 * Name kept as HackedFontFamily so every screen picks it up without changes. It is now Unbounded (SIL OFL),
 * loaded from Google Fonts through the downloadable-fonts provider, in Regular (400) and Bold (700).
 * Unbounded supports Cyrillic.
 *
 * Fallback: if the font cannot be downloaded (no network, Google Play services missing or not configured),
 * Compose uses the system default font, so text still shows. Body text stays on the system font.
 */
@OptIn(ExperimentalTextApi::class)
val HackedFontFamily: FontFamily = run {
    val provider = GoogleFont.Provider(
        providerAuthority = "com.google.android.gms.fonts",
        providerPackage = "com.google.android.gms",
        certificates = R.array.com_google_android_gms_fonts_certs
    )
    val unbounded = GoogleFont("Unbounded")
    FontFamily(
        Font(googleFont = unbounded, fontProvider = provider, weight = FontWeight.Normal),
        Font(googleFont = unbounded, fontProvider = provider, weight = FontWeight.Bold)
    )
}
