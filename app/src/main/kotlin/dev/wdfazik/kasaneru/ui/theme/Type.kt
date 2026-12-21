package dev.wdfazik.kasaneru.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.wdfazik.kasaneru.R
import dev.wdfazik.kasaneru.data.ReaderFont

val KasaneruSerifFontFamily = FontFamily(
  Font(R.font.pt_serif_regular, FontWeight.Normal, FontStyle.Normal),
  Font(R.font.pt_serif_italic, FontWeight.Normal, FontStyle.Italic),
  Font(R.font.pt_serif_bold, FontWeight.Medium, FontStyle.Normal),
  Font(R.font.pt_serif_bold, FontWeight.SemiBold, FontStyle.Normal),
  Font(R.font.pt_serif_bold, FontWeight.Bold, FontStyle.Normal),
  Font(R.font.pt_serif_bold_italic, FontWeight.Medium, FontStyle.Italic),
  Font(R.font.pt_serif_bold_italic, FontWeight.SemiBold, FontStyle.Italic),
  Font(R.font.pt_serif_bold_italic, FontWeight.Bold, FontStyle.Italic),
)

val KasaneruSansFontFamily = FontFamily(
  Font(R.font.pt_sans_regular, FontWeight.Normal, FontStyle.Normal),
  Font(R.font.pt_sans_italic, FontWeight.Normal, FontStyle.Italic),
  Font(R.font.pt_sans_bold, FontWeight.Medium, FontStyle.Normal),
  Font(R.font.pt_sans_bold, FontWeight.SemiBold, FontStyle.Normal),
  Font(R.font.pt_sans_bold, FontWeight.Bold, FontStyle.Normal),
  Font(R.font.pt_sans_bold_italic, FontWeight.Medium, FontStyle.Italic),
  Font(R.font.pt_sans_bold_italic, FontWeight.SemiBold, FontStyle.Italic),
  Font(R.font.pt_sans_bold_italic, FontWeight.Bold, FontStyle.Italic),
)

fun readerFontFamily(font: ReaderFont): FontFamily = when (font) {
  ReaderFont.SERIF -> KasaneruSerifFontFamily
  ReaderFont.SANS -> KasaneruSansFontFamily
}

private val BaseDisplayLarge = TextStyle(
  fontFamily = KasaneruSerifFontFamily,
  fontWeight = FontWeight.Normal,
  fontSize = 57.sp,
  lineHeight = 64.sp,
  letterSpacing = (-0.25).sp,
)
private val BaseDisplayMedium = TextStyle(
  fontFamily = KasaneruSerifFontFamily,
  fontWeight = FontWeight.Normal,
  fontSize = 45.sp,
  lineHeight = 52.sp,
)
private val BaseDisplaySmall = TextStyle(
  fontFamily = KasaneruSerifFontFamily,
  fontWeight = FontWeight.Normal,
  fontSize = 36.sp,
  lineHeight = 44.sp,
)
private val BaseHeadlineLarge = TextStyle(
  fontFamily = KasaneruSerifFontFamily,
  fontWeight = FontWeight.Normal,
  fontSize = 32.sp,
  lineHeight = 40.sp,
)
private val BaseHeadlineMedium = TextStyle(
  fontFamily = KasaneruSerifFontFamily,
  fontWeight = FontWeight.Normal,
  fontSize = 28.sp,
  lineHeight = 36.sp,
)
private val BaseHeadlineSmall = TextStyle(
  fontFamily = KasaneruSerifFontFamily,
  fontWeight = FontWeight.Normal,
  fontSize = 24.sp,
  lineHeight = 32.sp,
)
private val BaseTitleLarge = TextStyle(
  fontFamily = KasaneruSerifFontFamily,
  fontWeight = FontWeight.Normal,
  fontSize = 22.sp,
  lineHeight = 28.sp,
)
private val BaseTitleMedium = TextStyle(
  fontFamily = KasaneruSansFontFamily,
  fontWeight = FontWeight.Normal,
  fontSize = 16.sp,
  lineHeight = 24.sp,
  letterSpacing = 0.15.sp,
)
private val BaseTitleSmall = TextStyle(
  fontFamily = KasaneruSansFontFamily,
  fontWeight = FontWeight.Normal,
  fontSize = 14.sp,
  lineHeight = 20.sp,
  letterSpacing = 0.1.sp,
)
private val BaseBodyLarge = TextStyle(
  fontFamily = KasaneruSansFontFamily,
  fontWeight = FontWeight.Normal,
  fontSize = 16.sp,
  lineHeight = 24.sp,
  letterSpacing = 0.5.sp,
)
private val BaseBodyMedium = TextStyle(
  fontFamily = KasaneruSansFontFamily,
  fontWeight = FontWeight.Normal,
  fontSize = 14.sp,
  lineHeight = 20.sp,
  letterSpacing = 0.25.sp,
)
private val BaseBodySmall = TextStyle(
  fontFamily = KasaneruSansFontFamily,
  fontWeight = FontWeight.Normal,
  fontSize = 12.sp,
  lineHeight = 16.sp,
  letterSpacing = 0.4.sp,
)
private val BaseLabelLarge = TextStyle(
  fontFamily = KasaneruSansFontFamily,
  fontWeight = FontWeight.Normal,
  fontSize = 14.sp,
  lineHeight = 20.sp,
  letterSpacing = 0.1.sp,
)
private val BaseLabelMedium = TextStyle(
  fontFamily = KasaneruSansFontFamily,
  fontWeight = FontWeight.Normal,
  fontSize = 12.sp,
  lineHeight = 16.sp,
  letterSpacing = 0.5.sp,
)
private val BaseLabelSmall = TextStyle(
  fontFamily = KasaneruSansFontFamily,
  fontWeight = FontWeight.Normal,
  fontSize = 11.sp,
  lineHeight = 16.sp,
  letterSpacing = 0.5.sp,
)

/**
 * Full Material Design 3 Expressive 30-style [Typography] (15 baseline + 15 native `*Emphasized`
 * slots in material3 1.5.0).
 *
 * Brand typeface (PT Serif) drives display, headline, and titleLarge;
 * Plain typeface (PT Sans) drives body, label, and titleMedium/titleSmall.
 * Because PT Serif / PT Sans ship Regular + Bold weights, baseline stays Regular (`Normal`)
 * and native `*Emphasized` slots step up to `Bold`, preserving crisp baseline-vs-emphasized
 * contrast both in app UI and inside native M3E 1.5.0 components.
 */
val KasaneruTypography = Typography(
  displayLarge = BaseDisplayLarge,
  displayMedium = BaseDisplayMedium,
  displaySmall = BaseDisplaySmall,
  headlineLarge = BaseHeadlineLarge,
  headlineMedium = BaseHeadlineMedium,
  headlineSmall = BaseHeadlineSmall,
  titleLarge = BaseTitleLarge,
  titleMedium = BaseTitleMedium,
  titleSmall = BaseTitleSmall,
  bodyLarge = BaseBodyLarge,
  bodyMedium = BaseBodyMedium,
  bodySmall = BaseBodySmall,
  labelLarge = BaseLabelLarge,
  labelMedium = BaseLabelMedium,
  labelSmall = BaseLabelSmall,
  displayLargeEmphasized = BaseDisplayLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
  displayMediumEmphasized = BaseDisplayMedium.copy(fontWeight = FontWeight.Bold),
  displaySmallEmphasized = BaseDisplaySmall.copy(fontWeight = FontWeight.Bold),
  headlineLargeEmphasized = BaseHeadlineLarge.copy(fontWeight = FontWeight.Bold),
  headlineMediumEmphasized = BaseHeadlineMedium.copy(fontWeight = FontWeight.Bold),
  headlineSmallEmphasized = BaseHeadlineSmall.copy(fontWeight = FontWeight.Bold),
  titleLargeEmphasized = BaseTitleLarge.copy(fontWeight = FontWeight.Bold),
  titleMediumEmphasized = BaseTitleMedium.copy(fontWeight = FontWeight.Bold),
  titleSmallEmphasized = BaseTitleSmall.copy(fontWeight = FontWeight.Bold),
  bodyLargeEmphasized = BaseBodyLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.15.sp),
  bodyMediumEmphasized = BaseBodyMedium.copy(fontWeight = FontWeight.Bold),
  bodySmallEmphasized = BaseBodySmall.copy(fontWeight = FontWeight.Bold),
  labelLargeEmphasized = BaseLabelLarge.copy(fontWeight = FontWeight.Bold),
  labelMediumEmphasized = BaseLabelMedium.copy(fontWeight = FontWeight.Bold),
  labelSmallEmphasized = BaseLabelSmall.copy(fontWeight = FontWeight.Bold),
)

/**
 * Convenience aliases to the native [KasaneruTypography] emphasized slots plus editorial
 * [chapterItemTitle] for chapter list and pager titles.
 */
object KasaneruEmphasizedTypography {
  val headlineMedium: TextStyle = KasaneruTypography.headlineMediumEmphasized
  val headlineSmall: TextStyle = KasaneruTypography.headlineSmallEmphasized
  val titleLarge: TextStyle = KasaneruTypography.titleLargeEmphasized
  val titleMedium: TextStyle = KasaneruTypography.titleMediumEmphasized
  val titleSmall: TextStyle = KasaneruTypography.titleSmallEmphasized
  val labelLarge: TextStyle = KasaneruTypography.labelLargeEmphasized
  val labelMedium: TextStyle = KasaneruTypography.labelMediumEmphasized
  val labelSmall: TextStyle = KasaneruTypography.labelSmallEmphasized

  val chapterItemTitle: TextStyle = TextStyle(
    fontFamily = KasaneruSerifFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 18.sp,
    lineHeight = 24.sp,
  )
}
