package dev.wdfazik.kasaneru.data

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private val SCENE_BREAK_RE = Regex("^(?:[×x*✳•·~—–-]\\s*){3,}$", RegexOption.IGNORE_CASE)
private val SECTION_NUM_RE = Regex("^(?:\\*{1,3})?(?:[—–-]\\s*)?(\\d{1,3})(?:\\s*[—–-])?(?:\\*{1,3})?$")
private val ENDING_MARKER_RE = Regex("^(?:\\*{1,3})?КОНЕЦ(?:\\*{1,3})?$")
private val IMAGE_LINE_RE = Regex("^!\\[([^\\]]*)\\]\\((https?://[^\\s)]+)\\)$")
private val TITLE_FRACTURE_RE = Regex(
  "(?:([А-ЯЁа-яё]{2,})((?:\\s+[А-ЯЁа-яё]){2,}|\\s+[ьъ])|(?<![А-ЯЁа-яё])([А-ЯЁа-яё](?:\\s+[А-ЯЁа-яё]){2,}))(?=\\s|$|[.,!?;:»\"])"
)
private val KATAKANA_RE = Regex("([\\u30A0-\\u30FF]+)")
private val INLINE_RE = Regex(
  "\\*\\*\\*([^*\\s][^*]*?[^*\\s]|[^*\\s])\\*\\*\\*" +
    "|\\*\\*([^*\\s][^*]*?[^*\\s]|[^*\\s])\\*\\*" +
    "|\\*([^*\\s][^*]*?[^*\\s]|[^*\\s])\\*"
)
private val MARKER_STRIP_RE = Regex("\\*{1,3}([^*]+)\\*{1,3}")
private val WHITESPACE_RE = Regex("\\s+")
private val RU_LOCALE = Locale.forLanguageTag("ru-RU")

fun isSceneBreak(line: String): Boolean = SCENE_BREAK_RE.matches(line.trim())

fun isSectionNumber(line: String): Boolean = SECTION_NUM_RE.matches(line.trim())

fun extractSectionNumber(line: String): String =
  SECTION_NUM_RE.matchEntire(line.trim())?.groupValues?.getOrNull(1) ?: line.trim()

fun isEndingMarker(line: String): Boolean = ENDING_MARKER_RE.matches(line.trim())

data class ChapterImageSpec(
  val alt: String,
  val url: String,
)

fun parseImageLine(line: String): ChapterImageSpec? {
  val match = IMAGE_LINE_RE.matchEntire(line.trim()) ?: return null
  return ChapterImageSpec(
    alt = match.groupValues[1].trim(),
    url = match.groupValues[2].trim(),
  )
}

fun isDialogue(line: String): Boolean {
  val trimmed = line.trimStart()
  return trimmed.startsWith("—") || trimmed.startsWith("– ") || trimmed.startsWith("- ")
}

fun stripInlineMarkers(text: String): String =
  MARKER_STRIP_RE.replace(text, "$1")

private val BOLD_ITALIC_SPAN = SpanStyle(fontWeight = FontWeight.SemiBold, fontStyle = FontStyle.Italic)
private val BOLD_SPAN = SpanStyle(fontWeight = FontWeight.SemiBold)
private val ITALIC_SPAN = SpanStyle(fontStyle = FontStyle.Italic)

/**
 * Parses markdown-style `*italic*`, `**bold**`, `***bold italic***` once into a base [AnnotatedString].
 * Short-circuits with zero regex work when `'*' !in text` (~90% of paragraphs).
 */
fun parseBaseInlineFormatting(text: String): AnnotatedString {
  if ('*' !in text) return AnnotatedString(text)
  return buildAnnotatedString {
    var last = 0
    for (match in INLINE_RE.findAll(text)) {
      if (match.range.first > last) {
        append(text, last, match.range.first)
      }
      val boldItalic = match.groups[1]?.value
      val bold = match.groups[2]?.value
      val italic = match.groups[3]?.value
      when {
        boldItalic != null -> {
          pushStyle(BOLD_ITALIC_SPAN)
          append(boldItalic)
          pop()
        }
        bold != null -> {
          pushStyle(BOLD_SPAN)
          append(bold)
          pop()
        }
        italic != null -> {
          pushStyle(ITALIC_SPAN)
          append(italic)
          pop()
        }
      }
      last = match.range.last + 1
    }
    if (last < text.length) {
      append(text, last, text.length)
    }
  }
}

/**
 * Applies optional drop-cap and search-query highlights on top of a pre-parsed [AnnotatedString].
 * Returns [base] directly with zero allocation when neither decoration applies.
 */
fun applyParagraphDecorations(
  base: AnnotatedString,
  dropCapColor: Color? = null,
  dropCapFontSize: TextUnit = TextUnit.Unspecified,
  highlightQuery: String = "",
  highlightBackground: Color = Color.Unspecified,
  highlightForeground: Color = Color.Unspecified,
): AnnotatedString {
  val plain = base.text
  val needle = highlightQuery.trim()
  val needsDropCap = dropCapColor != null && dropCapFontSize != TextUnit.Unspecified &&
    plain.isNotEmpty() && plain[0].isLetterOrDigit()
  val needsHighlight = needle.isNotEmpty() && highlightBackground != Color.Unspecified &&
    plain.contains(needle, ignoreCase = true)
  if (!needsDropCap && !needsHighlight) return base

  return buildAnnotatedString {
    append(base)
    if (needsDropCap) {
      addStyle(
        SpanStyle(
          color = dropCapColor,
          fontSize = dropCapFontSize,
          fontWeight = FontWeight.SemiBold,
        ),
        start = 0,
        end = 1,
      )
    }
    if (needsHighlight) {
      val span = SpanStyle(
        background = highlightBackground,
        color = highlightForeground,
        fontWeight = FontWeight.SemiBold,
      )
      var searchStart = 0
      while (searchStart < plain.length) {
        val found = plain.indexOf(needle, startIndex = searchStart, ignoreCase = true)
        if (found < 0) break
        val end = (found + needle.length).coerceAtMost(plain.length)
        addStyle(span, start = found, end = end)
        searchStart = end
      }
    }
  }
}

fun parseInlineFormatting(
  text: String,
  dropCapColor: Color? = null,
  dropCapFontSize: TextUnit = TextUnit.Unspecified,
  highlightQuery: String = "",
  highlightBackground: Color = Color.Unspecified,
  highlightForeground: Color = Color.Unspecified,
): AnnotatedString = applyParagraphDecorations(
  base = parseBaseInlineFormatting(text),
  dropCapColor = dropCapColor,
  dropCapFontSize = dropCapFontSize,
  highlightQuery = highlightQuery,
  highlightBackground = highlightBackground,
  highlightForeground = highlightForeground,
)

fun countWords(paragraphs: List<String>): Int =
  paragraphs.sumOf { line ->
    if (isSceneBreak(line) || isSectionNumber(line) || isEndingMarker(line) || parseImageLine(line) != null) 0
    else MARKER_STRIP_RE.replace(line, "$1").split(WHITESPACE_RE).count { it.isNotBlank() }
  }

fun formatNumberRu(n: Int): String =
  NumberFormat.getIntegerInstance(RU_LOCALE).format(n).replace('\u00A0', ' ')

fun pluralRu(n: Int, one: String, few: String, many: String): String {
  val m10 = n % 10
  val m100 = n % 100
  return when {
    m10 == 1 && m100 != 11 -> one
    m10 in 2..4 && m100 !in 12..14 -> few
    else -> many
  }
}

fun minutesForWords(words: Int, wpm: Int = 200): Int =
  max(1, (words / wpm.coerceIn(100, 500).toDouble()).roundToInt())

fun minutesLabelRu(minutes: Int): String =
  "$minutes ${pluralRu(minutes, "минута", "минуты", "минут")}"

fun hasFracturedTitle(title: String): Boolean = TITLE_FRACTURE_RE.containsMatchIn(title)

fun hasKatakana(japanese: String): Boolean = KATAKANA_RE.containsMatchIn(japanese)

enum class TitleEchoVariant {
  Toc,
  Header,
}

fun formatChapterTitle(
  title: String,
  baseColor: Color,
  sealColor: Color,
  accentColor: Color,
  phase: Float = 0f,
  settleProgress: Float = 1f,
  variant: TitleEchoVariant = TitleEchoVariant.Toc,
): AnnotatedString = buildAnnotatedString {
  var last = 0
  val settled = settleProgress.coerceIn(0f, 1f)
  val stepRad = if (variant == TitleEchoVariant.Header) 0.22 else 0.21
  for (match in TITLE_FRACTURE_RE.findAll(title)) {
    if (match.range.first > last) {
      append(title.substring(last, match.range.first))
    }
    val stem = match.groups[1]?.value.orEmpty()
    val tailRaw = match.groups[2]?.value ?: match.groups[3]?.value.orEmpty()
    val letters = tailRaw.trim().split(WHITESPACE_RE).filter { it.isNotEmpty() }
    if (stem.isNotEmpty()) {
      append(stem)
      // Word Joiner (U+2060) prevents line breaks between the stem and fractured tail
      append("\u2060")
    }
    letters.forEachIndexed { idx, ch ->
      val stagger = (idx * 0.06f).coerceAtMost(0.36f)
      val glyphSettled = if (settled >= 1f) {
        1f
      } else {
        ((settled - stagger) / (1f - stagger)).coerceIn(0f, 1f)
      }
      val ghost = 1f - glyphSettled
      val breath = (0.5 - 0.5 * cos(phase * 2.0 * PI - idx * stepRad)).toFloat()
      val baseAlpha = (0.94f - idx * 0.024f).coerceAtLeast(0.74f)
      val staticShift = (if (idx % 2 == 0) -1f else 1f) * (0.010f + (idx % 3) * 0.004f)

      val sealMix: Float
      val alpha: Float
      val shift: BaselineShift
      val shadowOffset: Offset
      val shadowBlur: Float
      val shadowColor: Color

      if (variant == TitleEchoVariant.Toc) {
        // TOC: zero spatial movement — calm ink-lumen & soft afterimage breath
        sealMix = 0.48f + breath * 0.16f
        alpha = (baseAlpha - breath * 0.10f).coerceIn(0.64f, 0.96f)
        shift = BaselineShift(staticShift)
        shadowOffset = Offset(x = 1.4f + breath * 0.8f, y = -0.6f)
        shadowBlur = 2.0f + breath * 2.2f
        shadowColor = lerp(accentColor, sealColor, 0.35f + breath * 0.35f)
          .copy(alpha = 0.16f + breath * 0.12f)
      } else {
        // Chapter Header: monotonic convergence + whisper-subtle levitation & layered afterimage
        sealMix = (0.48f + breath * 0.24f + ghost * 0.18f).coerceAtMost(0.90f)
        alpha = (baseAlpha - breath * 0.12f - ghost * 0.34f).coerceIn(0.42f, 0.96f)
        shift = BaselineShift(staticShift + breath * 0.018f - ghost * 0.022f)
        shadowOffset = Offset(
          x = 1.8f + breath * 1.8f + ghost * 4.5f,
          y = -0.8f - breath * 0.6f + ghost * 1.0f,
        )
        shadowBlur = 2.4f + breath * 3.2f + ghost * 5.0f
        shadowColor = lerp(
          accentColor,
          sealColor,
          (0.40f + breath * 0.40f + ghost * 0.20f).coerceAtMost(1f),
        ).copy(alpha = 0.20f + breath * 0.16f + ghost * 0.14f)
      }

      val tint = lerp(baseColor, sealColor, sealMix).copy(alpha = alpha)
      pushStyle(
        SpanStyle(
          fontFamily = FontFamily.SansSerif,
          fontStyle = FontStyle.Normal,
          fontWeight = FontWeight.Medium,
          fontSize = 0.76.em,
          letterSpacing = 1.4.sp,
          color = tint,
          baselineShift = shift,
          shadow = Shadow(
            color = shadowColor,
            offset = shadowOffset,
            blurRadius = shadowBlur,
          ),
        ),
      )
      append(ch.uppercase(RU_LOCALE))
      pop()
      if (idx < letters.lastIndex) append("\u2060")
    }
    last = match.range.last + 1
  }
  if (last < title.length) {
    append(title.substring(last))
  }
}

fun formatJapaneseTitle(
  japanese: String,
  sealColor: Color,
  phase: Float = 0f,
  settleProgress: Float = 1f,
  variant: TitleEchoVariant = TitleEchoVariant.Toc,
): AnnotatedString = buildAnnotatedString {
  var last = 0
  val ghost = 1f - settleProgress.coerceIn(0f, 1f)
  val breath = (0.5 - 0.5 * cos(phase * 2.0 * PI)).toFloat()

  val kanaAlpha: Float
  val shift: BaselineShift
  val shadow: Shadow

  if (variant == TitleEchoVariant.Toc) {
    kanaAlpha = (0.88f - breath * 0.14f).coerceIn(0.68f, 0.96f)
    shift = BaselineShift(0f)
    shadow = Shadow(
      color = sealColor.copy(alpha = 0.18f + breath * 0.14f),
      offset = Offset.Zero,
      blurRadius = 5f + breath * 4f,
    )
  } else {
    kanaAlpha = (0.94f - breath * 0.14f - ghost * 0.34f).coerceIn(0.45f, 0.96f)
    shift = BaselineShift(breath * 0.014f - ghost * 0.018f)
    shadow = Shadow(
      color = sealColor.copy(alpha = (0.22f + breath * 0.18f + ghost * 0.16f).coerceAtMost(0.58f)),
      offset = Offset(x = ghost * 3.5f, y = 0f),
      blurRadius = 6f + breath * 5f + ghost * 5f,
    )
  }

  for (match in KATAKANA_RE.findAll(japanese)) {
    if (match.range.first > last) {
      append(japanese.substring(last, match.range.first))
    }
    pushStyle(
      SpanStyle(
        color = sealColor.copy(alpha = kanaAlpha),
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        baselineShift = shift,
        shadow = shadow,
      ),
    )
    append(match.value)
    pop()
    last = match.range.last + 1
  }
  if (last < japanese.length) {
    append(japanese.substring(last))
  }
}

fun computeChapterNumbers(chapters: List<ChapterMeta>): Map<String, Int?> {
  var seq = 0
  return buildMap {
    for (ch in chapters) {
      if (ch.resolvedKind != ChapterKind.CHAPTER) {
        put(ch.id, null)
      } else {
        seq += 1
        put(ch.id, ch.number ?: seq)
      }
    }
  }
}

fun humanizeErrorRu(error: Throwable): String = when (error) {
  is UnknownHostException -> "Нет подключения к сети. Проверьте интернет и попробуйте снова."
  is SocketTimeoutException -> "Сервер отвечает слишком долго. Попробуйте обновить чуть позже."
  is IOException -> {
    val msg = error.message.orEmpty()
    when {
      "HTTP 404" in msg -> "Глава или каталог не найдены на сервере (404)."
      "CLEARTEXT" in msg.uppercase() -> "Разрешены только защищённые адреса https://."
      else -> "Ошибка сети при загрузке данных. Проверьте подключение."
    }
  }
  else -> "Не удалось обработать данные главы. Попробуйте обновить."
}
