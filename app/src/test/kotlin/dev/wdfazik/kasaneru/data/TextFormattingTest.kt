package dev.wdfazik.kasaneru.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.sp
import dev.wdfazik.kasaneru.ui.theme.staticColorSchemeFor
import dev.wdfazik.kasaneru.ui.theme.titleEchoColorFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextFormattingTest {

  @Test
  fun sceneBreakAndSectionNumberDetection() {
    assertTrue(isSceneBreak("× × ×"))
    assertTrue(isSceneBreak("* * *"))
    assertTrue(isSceneBreak("***"))
    assertFalse(isSceneBreak("Обычный абзац."))
    assertFalse(isSceneBreak("— Реплика."))

    assertTrue(isSectionNumber("1"))
    assertTrue(isSectionNumber("12"))
    assertTrue(isSectionNumber("**3**"))
    assertEquals("3", extractSectionNumber("**3**"))
    assertFalse(isSectionNumber("2026"))
    assertFalse(isSectionNumber("1 абзац"))
    assertEquals(2, countWords(listOf("1", "Первый абзац.", "2")))
  }

  @Test
  fun inlineFormattingAndDropCapWork() {
    val parsed = parseInlineFormatting(
      text = "К горлу подкатила тошнота. *Похрен.* **Важно.**",
      dropCapColor = Color.Green,
      dropCapFontSize = 28.sp,
    )
    assertEquals("К горлу подкатила тошнота. Похрен. Важно.", parsed.text)
    // 2 inline spans + 1 drop-cap span
    assertEquals(3, parsed.spanStyles.size)

    val words = countWords(listOf("Первый абзац.", "× × ×", "*Похрен.*"))
    assertEquals(3, words)
  }

  @Test
  fun russianPluralsAndNumberFormatWork() {
    assertEquals("глава", pluralRu(1, "глава", "главы", "глав"))
    assertEquals("главы", pluralRu(2, "глава", "главы", "глав"))
    assertEquals("глав", pluralRu(5, "глава", "главы", "глав"))
    assertEquals("глав", pluralRu(11, "глава", "главы", "глав"))
    assertEquals("глава", pluralRu(21, "глава", "главы", "глав"))
    assertEquals("1 062", formatNumberRu(1062))
  }

  @Test
  fun chapterContentCollapsesDuplicateAndTrailingBreaks() {
    val modern = ChapterContent(
      id = "p1",
      title = "T",
      paragraphs = listOf("× × ×", "A", "* * *", "***", "B", "× × ×"),
    )
    assertEquals(listOf("A", "× × ×", "B"), modern.resolvedParagraphs())

    val legacy = ChapterContent(
      id = "p1",
      title = "T",
      text = "ПРОЛОГ\n«T»\n× × ×\nПервый.\nВторой.",
    )
    assertEquals(listOf("Первый.", "Второй."), legacy.resolvedParagraphs())
  }

  @Test
  fun normalizeBaseUrlForcesHttpsAndTrailingSlash() {
    assertEquals(
      "https://wdfazik.github.io/rezero.kasaneru/",
      PrefsStore.normalizeBaseUrl("http://wdfazik.github.io/rezero.kasaneru"),
    )
    assertEquals(
      "https://example.com/site/",
      PrefsStore.normalizeBaseUrl("example.com/site"),
    )
  }

  @Test
  fun bookmarkKeyAndOledThemeExist() {
    val bm = ParagraphBookmark(
      chapterId = "prologue-01",
      chapterTitle = "Щит Святилища",
      paragraphIndex = 7,
      snippet = "Похрен.",
    )
    assertEquals("prologue-01:7", bm.key)
    assertTrue(ReaderTheme.entries.contains(ReaderTheme.OLED))
  }

  @Test
  fun prologueHasNoNumberAndFirstChapterIsOne() {
    val list = listOf(
      ChapterMeta(id = "prologue-01", kind = "prologue", label = "Пролог первый", title = "Щит"),
      ChapterMeta(id = "prologue-02", label = "Пролог второй", title = "Второй"),
      ChapterMeta(id = "chapter-01", kind = "chapter", label = "Глава первая", title = "Повторя т ь жизнь"),
      ChapterMeta(id = "chapter-02", kind = "chapter", label = "Глава вторая", title = "Повтор я т ь жизнь"),
    )
    val nums = computeChapterNumbers(list)
    assertEquals(null, nums["prologue-01"])
    assertEquals(null, nums["prologue-02"])
    assertEquals(1, nums["chapter-01"])
    assertEquals(2, nums["chapter-02"])
  }

  @Test
  fun fracturedTitleAndKatakanaStyling() {
    val cases = listOf(
      "Повторя т ь жизнь с Ведьмой в альтернативном мире" to 2,
      "Повто р я т ь жизнь с Ведьмой в альтернативном мире" to 4,
      "Пов т о р я т ь жизнь с Ведьмой в альтернативном мире" to 6,
      "П о в т о р я т ь жизнь с Ведьмой в альтернативном мире" to 9,
    )
    for ((title, expectedGlyphs) in cases) {
      val styled = formatChapterTitle(
        title = title,
        baseColor = Color.White,
        sealColor = Color.Red,
        accentColor = Color.Green,
      )
      assertEquals("Mismatch for: $title", expectedGlyphs, styled.spanStyles.size)
    }

    val jp = formatJapaneseTitle("魔女と重ねル異世界生活", Color.Red)
    assertEquals(1, jp.spanStyles.size)

    // TOC variant must keep baselineShift strictly constant across phases (zero spatial jitter)
    val tocStart = formatChapterTitle(
      title = "П о в т о р я т ь жизнь с Ведьмой",
      baseColor = Color.White,
      sealColor = Color.Red,
      accentColor = Color.Green,
      phase = 0f,
      variant = TitleEchoVariant.Toc,
    )
    val tocMid = formatChapterTitle(
      title = "П о в т о р я т ь жизнь с Ведьмой",
      baseColor = Color.White,
      sealColor = Color.Red,
      accentColor = Color.Green,
      phase = 0.5f,
      variant = TitleEchoVariant.Toc,
    )
    assertEquals(
      tocStart.spanStyles.map { it.item.baselineShift },
      tocMid.spanStyles.map { it.item.baselineShift },
    )

    // Header variant converges monotonically from veiled alpha (0f) to resting alpha (1f)
    val headerEnter = formatChapterTitle(
      title = "Повторя т ь жизнь с Ведьмой",
      baseColor = Color.White,
      sealColor = Color.Red,
      accentColor = Color.Green,
      phase = 0f,
      settleProgress = 0f,
      variant = TitleEchoVariant.Header,
    )
    val headerSettled = formatChapterTitle(
      title = "Повторя т ь жизнь с Ведьмой",
      baseColor = Color.White,
      sealColor = Color.Red,
      accentColor = Color.Green,
      phase = 0f,
      settleProgress = 1f,
      variant = TitleEchoVariant.Header,
    )
    assertTrue(headerEnter.spanStyles.first().item.color.alpha < headerSettled.spanStyles.first().item.color.alpha)
  }

  @Test
  fun inlineFormattingHighlightsSearchMatchesAcrossMarkers() {
    val parsed = parseInlineFormatting(
      text = "Привет, *Субару*! Как дела, субару?",
      highlightQuery = "субару",
      highlightBackground = Color.Yellow,
      highlightForeground = Color.Black,
    )
    assertEquals("Привет, Субару! Как дела, субару?", parsed.text)
    // 1 italic span + 2 search highlight spans
    assertEquals(3, parsed.spanStyles.size)
    assertEquals("Привет, Субару!", stripInlineMarkers("Привет, *Субару*!"))
  }

  @Test
  fun prideIfDividersSectionsEndingAndChapterKindsWork() {
    assertTrue(isSceneBreak("—  ×  ×  ×  —"))
    assertTrue(isSectionNumber("— 1 —"))
    assertEquals("1", extractSectionNumber("— 1 —"))
    assertTrue(isEndingMarker("КОНЕЦ"))
    val img = parseImageLine("![Финальная иллюстрация](https://imgsharehub.com/i/cf2qcu10.webp)")
    assertEquals("Финальная иллюстрация", img?.alt)
    assertEquals("https://imgsharehub.com/i/cf2qcu10.webp", img?.url)
    assertEquals(2, countWords(listOf("— 1 —", "Жар начала.", "КОНЕЦ", "![img](https://imgsharehub.com/i/cf2qcu10.webp)")))

    val chapters = listOf(
      ChapterMeta(id = "prologue", kind = "prologue", label = "Пролог", title = "Жар начала"),
      ChapterMeta(id = "chapter-01", kind = "chapter", label = "Глава первая", title = "Хаотичный первый день"),
      ChapterMeta(id = "interlude-01", kind = "interlude", label = "Интерлюдия", title = "День как день I"),
      ChapterMeta(id = "chapter-02", kind = "chapter", label = "Глава вторая", title = "Бурная неделя"),
      ChapterMeta(id = "chapter-final", kind = "special", label = "Глава ■", title = "Ошибаться с нуля"),
      ChapterMeta(id = "afterword", kind = "afterword", label = "От автора", title = "Послесловие"),
    )
    val nums = computeChapterNumbers(chapters)
    assertEquals(null, nums["prologue"])
    assertEquals(1, nums["chapter-01"])
    assertEquals(null, nums["interlude-01"])
    assertEquals(2, nums["chapter-02"])
    assertEquals(null, nums["chapter-final"])
    assertEquals(null, nums["afterword"])
  }

  @Test
  fun titleEchoColorMeetsContrastAcrossAllThemesAndRoutes() {
    fun contrastRatio(a: Color, b: Color): Float {
      val la = a.luminance()
      val lb = b.luminance()
      val hi = maxOf(la, lb)
      val lo = minOf(la, lb)
      return (hi + 0.05f) / (lo + 0.05f)
    }

    val staticThemes = listOf(
      ReaderTheme.NIGHT,
      ReaderTheme.OLED,
      ReaderTheme.PAPER,
      ReaderTheme.SEPIA,
    )
    for (route in IfRoute.entries) {
      for (theme in staticThemes) {
        val accents = if (theme == ReaderTheme.SEPIA) SepiaAccent.entries else listOf(SepiaAccent.ROUTE)
        for (accent in accents) {
          val scheme = staticColorSchemeFor(theme, route, accent)
          val echo = titleEchoColorFor(theme, route, accent, scheme)
          val surfaceContrast = contrastRatio(echo, scheme.surface)
          val rowContrast = contrastRatio(echo, scheme.surfaceContainerLow)
          assertTrue(
            "Low surface contrast ($surfaceContrast) for $route / $theme / $accent",
            surfaceContrast >= 4.5f,
          )
          assertTrue(
            "Low row contrast ($rowContrast) for $route / $theme / $accent",
            rowContrast >= 4.5f,
          )
        }
      }
    }
  }
}
