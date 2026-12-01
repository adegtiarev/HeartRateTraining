package arg.adegtiarev.heartratetraining.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import arg.adegtiarev.heartratetraining.R

internal val Rubik = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(R.font.rubik, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
    }
)

internal val PlexMono = FontFamily(Font(R.font.ibm_plex_mono_bold, FontWeight.Bold))
