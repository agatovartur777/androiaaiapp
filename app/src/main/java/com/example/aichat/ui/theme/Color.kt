package com.example.aichat.ui.theme

import androidx.compose.ui.graphics.Color

// AI Room palette "teal + navy": deep navy backgrounds, teal -> blue accents.
// Accent values are slightly deeper than the mint tones so white text on buttons stays readable.
val NeonViolet = Color(0xFF0D9488)   // accent start (name kept for references)
val NeonMagenta = Color(0xFF2DD4BF)  // tertiary
val NeonCyan = Color(0xFF3B82F6)     // accent end / secondary
val NightBase = Color(0xFF050A14)
val NightMid = Color(0xFF07111F)
val NightTop = Color(0xFF0C1B2E)

val LavenderIndigo = Color(0xFF0F766E)  // light primary (deep teal, contrast on white)
val LightBase = Color(0xFFF2F8FA)
val LightMid = Color(0xFFE1EEF5)
val InkIndigo = Color(0xFF102A3C)

// Legacy names kept so existing references still compile; they map to the same palette.
val Purple80 = NeonViolet
val PurpleGrey80 = Color(0xFFBFD6DE)
val Pink80 = NeonMagenta
val Purple40 = LavenderIndigo
val PurpleGrey40 = Color(0xFF4F6670)
val Pink40 = Color(0xFF1E6F9F)
