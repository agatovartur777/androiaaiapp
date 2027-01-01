package com.example.aichat.ui.theme

import android.os.Build
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.example.aichat.R

/**
 * The one custom font of the app: Exo 2 (SIL OFL), bundled as res/font/exo2.ttf. It is a variable font (wght 100–900).
 * Used only for the titles, the logo «AI ROOM» and the onboarding texts. Body text, buttons, captions and time
 * stay on the system font.
 *
 * Name kept as HackedFontFamily so every place that used the old display font picks this one up.
 * Weights: Normal 400, Medium 500, SemiBold 600, Bold 700, set through the wght axis on API 26+.
 * Below API 26 (minSdk is 24) the file's default instance is used, and the system synthesizes bold where needed.
 * Cyrillic is supported. Fallback: the system default font if the file cannot be loaded.
 */
@OptIn(ExperimentalTextApi::class)
val HackedFontFamily: FontFamily = FontFamily(
    exo2(FontWeight.Normal, 400),
    exo2(FontWeight.Medium, 500),
    exo2(FontWeight.SemiBold, 600),
    exo2(FontWeight.Bold, 700)
)

@OptIn(ExperimentalTextApi::class)
private fun exo2(weight: FontWeight, wght: Int): Font =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Font(
            resId = R.font.exo2,
            weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(wght))
        )
    } else {
        Font(resId = R.font.exo2, weight = weight)
    }
