package dev.wdfazik.kasaneru.data

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

const val GREED_DEFAULT_BASE_URL = "https://wdfazik.github.io/rezero.kasaneru/"
const val PRIDE_DEFAULT_BASE_URL = "https://wdfazik.github.io/rezero.ayamatsu/"
const val DEFAULT_BASE_URL = GREED_DEFAULT_BASE_URL
private val NEWLINE_RE = Regex("\\r?\\n")

@Serializable
enum class IfRoute(
  val id: String,
  val displayName: String,
  val sinNameRu: String,
  val subtitleRu: String,
  val leadRu: String,
  val tagEn: String,
  val japaneseTitle: String,
  val sealKanji: String,
  val defaultBaseUrl: String,
  val aboutLead: String,
  val aboutBody: String,
  val sampleParagraph: String,
  val sampleDialogue: String,
) {
  GREED(
    id = "greed",
    displayName = "Kasaneru",
    sinNameRu = "Жадность",
    subtitleRu = "Альтернативная история Жадности",
    leadRu = "— Почему же любовь всегда угасает?",
    tagEn = "Greed IF",
    japaneseTitle = "重ねる",
    sealKanji = "強欲",
    defaultBaseUrl = GREED_DEFAULT_BASE_URL,
    aboutLead = "Петля за петлёй. Желание за желанием. Kasaneru — по-японски «наслаивать»: каждый новый круг ложится поверх прежнего, и ни один не стирается до конца.",
    aboutBody = "Неофициальный фанатский перевод альтернативной истории Жадности (Re:Zero · Greed IF). Оригинальная серия Re:Zero и её персонажи принадлежат Таппэю Нагацуки и KADOKAWA.",
    sampleParagraph = "Спиной он ловил тяжёлый взгляд, но бой с белой стаей в ночном лесу не утихал ни на секунду.",
    sampleDialogue = "— Тц! Заткнись! Пасть закрой!",
  ),
  PRIDE(
    id = "pride",
    displayName = "Ayamatsu",
    sinNameRu = "Гордыня",
    subtitleRu = "Альтернативная история Гордыни",
    leadRu = "— Открыл в себе нечто новое? Хэппи бёздэй. С днем рождения, Райнхард.",
    tagEn = "Pride IF",
    japaneseTitle = "過つ",
    sealKanji = "傲慢",
    defaultBaseUrl = PRIDE_DEFAULT_BASE_URL,
    aboutLead = "Шаг за шагом. Ошибка за ошибкой. Ayamatsu — по-японски «ошибаться, сбиваться с пути»: одна неверная развилка в самом начале, и целый мир обращается в пепел.",
    aboutBody = "Неофициальный фанатский перевод ранобэ-версии альтернативной истории Гордыни (Re:Zero · Pride IF). Оригинальная серия Re:Zero и её персонажи принадлежат Таппэю Нагацуки и KADOKAWA.",
    sampleParagraph = "В самом центре тела вспыхнул неистовый «жар» — и целиком завладел сознанием.",
    sampleDialogue = "— Я обязательно спасу тебя.",
  ),
  ;

  companion object {
    fun fromIdOrNull(id: String?): IfRoute? =
      entries.find { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) }
  }
}

enum class ChapterKind {
  PROLOGUE,
  CHAPTER,
  INTERLUDE,
  SPECIAL,
  AFTERWORD,
}

@Immutable
@Serializable
data class CatalogResponse(
  val arcs: List<ArcInfo> = emptyList(),
  val chapters: List<ChapterMeta> = emptyList(),
  val upcoming: String? = null,
)

@Immutable
@Serializable
data class ArcInfo(
  val id: String,
  val title: String,
  val japanese: String = "",
)

@Immutable
@Serializable
data class ChapterMeta(
  val id: String,
  val kind: String = "",
  val number: Int? = null,
  val arc: String = "",
  val label: String = "",
  val title: String,
  val japanese: String = "",
  val file: String = "",
  val words: Int = 0,
) {
  val fileName: String
    get() = file.ifBlank { "$id.json" }

  @Transient
  val resolvedKind: ChapterKind = when {
    kind.equals("prologue", ignoreCase = true) ||
      id.startsWith("prologue", ignoreCase = true) ||
      label.startsWith("Пролог", ignoreCase = true) -> ChapterKind.PROLOGUE
    kind.equals("interlude", ignoreCase = true) ||
      id.startsWith("interlude", ignoreCase = true) ||
      label.startsWith("Интерлюдия", ignoreCase = true) -> ChapterKind.INTERLUDE
    kind.equals("afterword", ignoreCase = true) ||
      id.startsWith("afterword", ignoreCase = true) ||
      label.startsWith("Послесловие", ignoreCase = true) ||
      title.equals("Послесловие", ignoreCase = true) -> ChapterKind.AFTERWORD
    kind.equals("special", ignoreCase = true) ||
      id.contains("final", ignoreCase = true) ||
      id.contains("special", ignoreCase = true) ||
      label.contains("■") -> ChapterKind.SPECIAL
    else -> ChapterKind.CHAPTER
  }

  val isPrologue: Boolean
    get() = resolvedKind == ChapterKind.PROLOGUE

  fun kindDisplay(computedNumber: Int? = number): String = when (resolvedKind) {
    ChapterKind.PROLOGUE -> "Пролог"
    ChapterKind.INTERLUDE -> "Интерлюдия"
    ChapterKind.AFTERWORD -> "Послесловие"
    ChapterKind.SPECIAL -> label.ifBlank { "Глава ■" }
    ChapterKind.CHAPTER -> computedNumber?.let { "Глава $it" } ?: label.ifBlank { "Глава" }
  }
}

@Immutable
@Serializable
data class ChapterContent(
  val id: String,
  val title: String,
  val subtitle: String = "",
  val japanese: String = "",
  val paragraphs: List<String> = emptyList(),
  val text: String = "",
) {
  /**
   * Returns normalized paragraphs, collapsing duplicate/leading/trailing scene breaks,
   * and supporting both the modern paragraphs array and legacy text field.
   */
  fun resolvedParagraphs(): List<String> {
    val raw = if (paragraphs.isNotEmpty()) {
      paragraphs.map { it.trim() }.filter { it.isNotEmpty() }
    } else {
      var lines = text.split(NEWLINE_RE).map { it.trim() }
      val firstBreak = lines.indexOfFirst { isSceneBreak(it) }
      if (firstBreak in 0..5 && lines.take(firstBreak).all { it.length < 80 }) {
        lines = lines.drop(firstBreak + 1)
      }
      lines.filter { it.isNotEmpty() }
    }

    val cleaned = mutableListOf<String>()
    var lastWasBreak = true
    for (line in raw) {
      if (isSceneBreak(line)) {
        if (!lastWasBreak) {
          cleaned.add("× × ×")
          lastWasBreak = true
        }
      } else {
        cleaned.add(line)
        lastWasBreak = false
      }
    }
    if (cleaned.lastOrNull()?.let { isSceneBreak(it) } == true) {
      cleaned.removeAt(cleaned.lastIndex)
    }
    return cleaned
  }
}

@Immutable
@Serializable
data class ChapterProgress(
  val pct: Float = 0f,
  val itemIndex: Int = 0,
  val itemOffset: Int = 0,
  val done: Boolean = false,
  val updatedAt: Long = 0L,
)

@Immutable
@Serializable
data class ParagraphBookmark(
  val chapterId: String,
  val chapterTitle: String,
  val paragraphIndex: Int,
  val snippet: String,
  val createdAt: Long = 0L,
  val note: String = "",
) {
  val key: String
    get() = "$chapterId:$paragraphIndex"
}

enum class ReaderTheme(val titleRu: String) {
  SYSTEM("Авто"),
  NIGHT("Ночь"),
  OLED("OLED"),
  PAPER("Бумага"),
  SEPIA("Сепия"),
}

@Serializable
enum class SepiaAccent(val titleRu: String) {
  ROUTE("Цвет ветки"),
  BROWN("Коричневый"),
}

enum class ReaderFont(val titleRu: String) {
  SERIF("С засечками"),
  SANS("Без засечек"),
}

@Serializable
enum class ReadingMode(val titleRu: String) {
  SCROLL("Свиток"),
  BOOK("Книга"),
}

enum class HomeFilter(val titleRu: String) {
  ALL("Все"),
  UNREAD("Непрочитанные"),
  BOOKMARKS("Закладки"),
}

@Immutable
@Serializable
data class ReaderPrefs(
  val activeRoute: IfRoute = IfRoute.GREED,
  val theme: ReaderTheme = ReaderTheme.NIGHT,
  val sepiaAccent: SepiaAccent = SepiaAccent.ROUTE,
  val readingMode: ReadingMode = ReadingMode.SCROLL,
  val font: ReaderFont = ReaderFont.SERIF,
  val fontSizeSp: Float = 19f,
  val lineHeightMultiplier: Float = 1.60f,
  val paragraphSpacingMultiplier: Float = 1.25f,
  val horizontalPaddingDp: Float = 22f,
  val justifyText: Boolean = false,
  val firstLineIndent: Boolean = false,
  val keepScreenOn: Boolean = true,
  val volumeKeyPaging: Boolean = false,
  val tapZonePaging: Boolean = false,
  val immersiveMode: Boolean = false,
  val notifyNewChapters: Boolean = true,
  val readingWpm: Int = 200,
  val readerBrightness: Float = -1f,
  val autoScrollSpeedPxPerSec: Float = 56f,
  val baseUrl: String = GREED_DEFAULT_BASE_URL,
  val prideBaseUrl: String = PRIDE_DEFAULT_BASE_URL,
) {
  fun baseUrlFor(route: IfRoute): String = when (route) {
    IfRoute.GREED -> baseUrl
    IfRoute.PRIDE -> prideBaseUrl
  }

  val activeBaseUrl: String
    get() = baseUrlFor(activeRoute)

  fun withBaseUrl(route: IfRoute, url: String): ReaderPrefs = when (route) {
    IfRoute.GREED -> copy(baseUrl = url)
    IfRoute.PRIDE -> copy(prideBaseUrl = url)
  }
}

@Serializable
data class RouteBackupData(
  val progressMap: Map<String, ChapterProgress> = emptyMap(),
  val bookmarks: List<ParagraphBookmark> = emptyList(),
  val lastChapterId: String? = null,
)

@Serializable
data class KasaneruBackup(
  val version: Int = 2,
  val exportedAt: Long = 0L,
  val progressMap: Map<String, ChapterProgress> = emptyMap(),
  val bookmarks: List<ParagraphBookmark> = emptyList(),
  val lastChapterId: String? = null,
  val routes: Map<String, RouteBackupData> = emptyMap(),
  val prefs: ReaderPrefs? = null,
)
