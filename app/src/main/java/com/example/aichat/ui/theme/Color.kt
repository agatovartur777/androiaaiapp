package com.example.aichat.ui.theme

import androidx.compose.ui.graphics.Color

// AI Room palette "dark navy + mint": accent #14B8A6 -> #3B82F6, dark backdrop #07111F, light #F2F8FA.
val NeonViolet = Color(0xFF14B8A6)   // accent start (name kept for references)
val NeonMagenta = Color(0xFF5EEAD4)  // tertiary: light mint
val NeonCyan = Color(0xFF3B82F6)     // accent end / secondary
val NightBase = Color(0xFF050A14)
val NightMid = Color(0xFF07111F)
val NightTop = Color(0xFF0C1B2E)

// Light primary is a deeper teal: white text on it stays readable (#14B8A6 is too light for text).
val LavenderIndigo = Color(0xFF0F766E)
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
