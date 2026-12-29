package dev.wdfazik.kasaneru.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import dev.wdfazik.kasaneru.data.IfRoute
import dev.wdfazik.kasaneru.data.PrefsStore
import dev.wdfazik.kasaneru.data.ReaderFont
import dev.wdfazik.kasaneru.data.ReaderPrefs
import dev.wdfazik.kasaneru.data.ReaderTheme
import dev.wdfazik.kasaneru.data.ReadingMode
import dev.wdfazik.kasaneru.data.SepiaAccent
import dev.wdfazik.kasaneru.ui.theme.KasaneruEmphasizedTypography
import dev.wdfazik.kasaneru.ui.theme.KasaneruExtendedShapes
import dev.wdfazik.kasaneru.ui.theme.KasaneruMotion
import dev.wdfazik.kasaneru.ui.theme.LocalReducedMotion
import dev.wdfazik.kasaneru.ui.theme.readerFontFamily
import dev.wdfazik.kasaneru.ui.theme.rememberExpressivePressShape
import dev.wdfazik.kasaneru.ui.theme.rememberExpressiveSelectableShape
import dev.wdfazik.kasaneru.ui.theme.resolveSystemColorScheme
import dev.wdfazik.kasaneru.ui.theme.staticColorSchemeFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val ALIGNMENT_OPTIONS = listOf(false, true)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsSheet(
  prefs: ReaderPrefs,
  onUpdatePrefs: ((ReaderPrefs) -> ReaderPrefs) -> Unit,
  onResetStyle: () -> Unit,
  onExportBackup: suspend () -> String,
  onImportBackup: suspend (String) -> Result<String>,
  onBackupMessage: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val reducedMotion = LocalReducedMotion.current
  val sheetState = rememberBottomSheetState(
    SheetValue.Hidden,
    setOf(SheetValue.Hidden, SheetValue.Expanded),
  )
  val scrollState = rememberScrollState()
  val activeRoute = prefs.activeRoute
  val activeBaseUrl = prefs.activeBaseUrl
  var showUrlEditor by rememberSaveable { mutableStateOf(false) }
  var showResetConfirm by rememberSaveable { mutableStateOf(false) }
  var backupFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
  var urlDraft by rememberSaveable(activeRoute, activeBaseUrl) { mutableStateOf(activeBaseUrl) }
  var urlError by rememberSaveable { mutableStateOf<String?>(null) }

  var sizeDraft by remember(prefs.fontSizeSp) { mutableFloatStateOf(prefs.fontSizeSp) }
  var lineHeightDraft by remember(prefs.lineHeightMultiplier) { mutableFloatStateOf(prefs.lineHeightMultiplier) }
  var paraSpacingDraft by remember(prefs.paragraphSpacingMultiplier) { mutableFloatStateOf(prefs.paragraphSpacingMultiplier) }
  var paddingDraft by remember(prefs.horizontalPaddingDp) { mutableFloatStateOf(prefs.horizontalPaddingDp) }
  var wpmDraft by remember(prefs.readingWpm) { mutableFloatStateOf(prefs.readingWpm.toFloat()) }
  var brightnessDraft by remember(prefs.readerBrightness) {
    mutableFloatStateOf(if (prefs.readerBrightness < 0f) 0.5f else prefs.readerBrightness)
  }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    onUpdatePrefs { it.copy(notifyNewChapters = granted) }
  }

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    scope.launch {
      runCatching {
        val jsonText = onExportBackup()
        withContext(Dispatchers.IO) {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(jsonText.toByteArray(Charsets.UTF_8))
          } ?: error("Не удалось открыть файл для записи")
        }
      }.onSuccess {
        val msg = "Резервная копия сохранена"
        backupFeedback = msg to false
        onBackupMessage(msg)
      }.onFailure {
        val msg = "Не удалось сохранить резервную копию"
        backupFeedback = msg to true
        onBackupMessage(msg)
      }
    }
  }

  val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    scope.launch {
      runCatching {
        withContext(Dispatchers.IO) {
          context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: error("Не удалось открыть файл")
        }
      }.onSuccess { raw ->
        val result = onImportBackup(raw)
        result.onSuccess { msg ->
          backupFeedback = msg to false
        }.onFailure { err ->
          backupFeedback = (err.message ?: "Не удалось прочитать файл резервной копии") to true
        }
      }.onFailure {
        val msg = "Не удалось прочитать файл резервной копии"
        backupFeedback = msg to true
        onBackupMessage(msg)
      }
    }
  }

  val scrollAnimSpec = KasaneruMotion.defaultSpatial<Float>(reducedMotion)
  LaunchedEffect(showUrlEditor) {
    if (showUrlEditor) {
      delay(120)
      if (reducedMotion) {
        scrollState.scrollTo(scrollState.maxValue)
      } else {
        scrollState.animateScrollTo(scrollState.maxValue, animationSpec = scrollAnimSpec)
      }
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = KasaneruExtendedShapes.extraLargeTop,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Box(
      modifier = Modifier.fillMaxWidth(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 600.dp)
          .fillMaxWidth()
          .verticalScroll(scrollState)
          .padding(horizontal = 20.dp)
          .navigationBarsPadding()
          .imePadding()
          .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Text(
          text = "Настройки чтения",
          style = KasaneruEmphasizedTypography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.semantics { heading() },
        )

        // Section 1: Theme swatches
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SectionLabel("Оформление")
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            ReaderTheme.entries.forEach { theme ->
              ThemeSwatchItem(
                theme = theme,
                route = activeRoute,
                sepiaAccent = prefs.sepiaAccent,
                selected = prefs.theme == theme,
                reducedMotion = reducedMotion,
                onClick = { onUpdatePrefs { it.copy(theme = theme) } },
              )
            }
          }

          AnimatedVisibility(
            visible = prefs.theme == ReaderTheme.SEPIA,
            enter = androidx.compose.animation.expandVertically(
              animationSpec = KasaneruMotion.defaultSpatial(reducedMotion),
            ) + fadeIn(animationSpec = KasaneruMotion.defaultEffects(reducedMotion)),
            exit = androidx.compose.animation.shrinkVertically(
              animationSpec = KasaneruMotion.fastSpatial(reducedMotion),
            ) + fadeOut(animationSpec = KasaneruMotion.fastEffects(reducedMotion)),
          ) {
            Column(
              modifier = Modifier.padding(top = 4.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = "Акцент в «Сепии»",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              ConnectedButtonGroup(
                items = SepiaAccent.entries,
                selectedItem = prefs.sepiaAccent,
                labelFor = { accent ->
                  when (accent) {
                    SepiaAccent.ROUTE -> if (activeRoute == IfRoute.GREED) "Зелёный" else "Красный"
                    SepiaAccent.BROWN -> "Коричневый"
                  }
                },
                onSelect = { accent -> onUpdatePrefs { it.copy(sepiaAccent = accent) } },
              )
              Text(
                text = "Зелёный для Жадности и красный для Гордыни, либо коричневый везде",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Section 1.5: Reading Mode (Свиток / Книга)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SectionLabel("Режим чтения")
          ConnectedButtonGroup(
            items = ReadingMode.entries,
            selectedItem = prefs.readingMode,
            labelFor = { it.titleRu },
            onSelect = { mode -> onUpdatePrefs { it.copy(readingMode = mode) } },
          )
          Text(
            text = when (prefs.readingMode) {
              ReadingMode.SCROLL -> "Сплошная вертикальная лента — текст плавно прокручивается вниз."
              ReadingMode.BOOK -> "Страницы в книжных пропорциях с объёмным перелистыванием, обратной стороной листа, тенями и постоянным меню сверху."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        // Live two-paragraph preview right near typography controls
        val density = LocalDensity.current
        val animatedIndentFactor by animateFloatAsState(
          targetValue = if (prefs.firstLineIndent) 1.35f else 0f,
          animationSpec = KasaneruMotion.fastSpatial(reducedMotion),
          label = "previewFirstLineIndent",
        )
        val animatedHorizontalPadding by animateDpAsState(
          targetValue = paddingDraft.dp,
          animationSpec = KasaneruMotion.fastSpatial(reducedMotion),
          label = "previewHorizontalPadding",
        )
        val previewParaGap = with(density) { (sizeDraft * paraSpacingDraft).sp.toDp() }
        val previewFont = readerFontFamily(prefs.font)
        val safeIndentFactor = animatedIndentFactor.coerceAtLeast(0f)
        val previewStyle = TextStyle(
          fontFamily = previewFont,
          fontSize = sizeDraft.sp,
          lineHeight = (sizeDraft * lineHeightDraft).sp,
          textAlign = if (prefs.justifyText) TextAlign.Justify else TextAlign.Start,
          textIndent = if (safeIndentFactor > 0.01f) {
            TextIndent(firstLine = (sizeDraft * safeIndentFactor).sp)
          } else {
            TextIndent.None
          },
          lineBreak = LineBreak.Paragraph,
          hyphens = Hyphens.Auto,
        )
        Surface(
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = "Предпросмотр текста главы" }
            .animateContentSize(animationSpec = KasaneruMotion.defaultSpatial(reducedMotion)),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(
                horizontal = animatedHorizontalPadding.coerceAtLeast(8.dp),
                vertical = 14.dp,
              ),
            verticalArrangement = Arrangement.spacedBy(previewParaGap),
          ) {
            Text(
              text = activeRoute.sampleParagraph,
              style = previewStyle,
              color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
            )
            Text(
              text = activeRoute.sampleDialogue,
              style = previewStyle,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        // Section 2: Typography
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          SectionLabel("Типографика")

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Шрифт текста",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ConnectedButtonGroup(
              items = ReaderFont.entries,
              selectedItem = prefs.font,
              labelFor = { it.titleRu },
              onSelect = { font -> onUpdatePrefs { it.copy(font = font) } },
            )
          }

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Выравнивание",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ConnectedButtonGroup(
              items = ALIGNMENT_OPTIONS,
              selectedItem = prefs.justifyText,
              labelFor = { justify -> if (justify) "По ширине" else "По левому краю" },
              onSelect = { justify -> onUpdatePrefs { it.copy(justifyText = justify) } },
            )
          }

          LabeledSlider(
            label = "Размер текста",
            valueText = "${sizeDraft.roundToInt()} sp",
            value = sizeDraft,
            range = 15f..26f,
            steps = 10,
            reducedMotion = reducedMotion,
            onValueChange = { sizeDraft = it.roundToInt().toFloat() },
            onValueChangeFinished = {
              val target = sizeDraft
              onUpdatePrefs { it.copy(fontSizeSp = target) }
            },
          )

          LabeledSlider(
            label = "Межстрочный интервал",
            valueText = "%.2f×".format(lineHeightDraft),
            value = lineHeightDraft,
            range = 1.35f..2.05f,
            steps = 13,
            reducedMotion = reducedMotion,
            onValueChange = { lineHeightDraft = (it * 20f).roundToInt() / 20f },
            onValueChangeFinished = {
              val target = lineHeightDraft
              onUpdatePrefs { it.copy(lineHeightMultiplier = target) }
            },
          )

          LabeledSlider(
            label = "Отступ между абзацами",
            valueText = "%.2f×".format(paraSpacingDraft),
            value = paraSpacingDraft,
            range = 0.6f..2.0f,
            steps = 13,
            reducedMotion = reducedMotion,
            onValueChange = { paraSpacingDraft = (it * 20f).roundToInt() / 20f },
            onValueChangeFinished = {
              val target = paraSpacingDraft
              onUpdatePrefs { it.copy(paragraphSpacingMultiplier = target) }
            },
          )

          LabeledSlider(
            label = "Боковые поля",
            valueText = "${paddingDraft.roundToInt()} dp",
            value = paddingDraft,
            range = 16f..40f,
            steps = 5,
            reducedMotion = reducedMotion,
            onValueChange = { paddingDraft = it.roundToInt().toFloat() },
            onValueChangeFinished = {
              val target = paddingDraft
              onUpdatePrefs { it.copy(horizontalPaddingDp = target) }
            },
          )

          SettingSwitchRow(
            title = "Красная строка",
            subtitle = "Отступ первой строки каждого абзаца",
            checked = prefs.firstLineIndent,
            onCheckedChange = { enabled -> onUpdatePrefs { it.copy(firstLineIndent = enabled) } },
          )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Section 3: Reading behavior & notifications
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          SectionLabel("Чтение и уведомления")

          SettingSwitchRow(
            title = "Листать кнопками громкости",
            subtitle = if (prefs.readingMode == ReadingMode.BOOK) {
              "Перелистывание страниц назад и вперёд клавишами громкости"
            } else {
              "Прокрутка на экран вверх/вниз клавишами громкости"
            },
            checked = prefs.volumeKeyPaging,
            onCheckedChange = { enabled -> onUpdatePrefs { it.copy(volumeKeyPaging = enabled) } },
          )

          AnimatedVisibility(
            visible = prefs.readingMode == ReadingMode.SCROLL,
            enter = androidx.compose.animation.expandVertically(
              animationSpec = KasaneruMotion.defaultSpatial(reducedMotion),
            ) + fadeIn(animationSpec = KasaneruMotion.defaultEffects(reducedMotion)),
            exit = androidx.compose.animation.shrinkVertically(
              animationSpec = KasaneruMotion.fastSpatial(reducedMotion),
            ) + fadeOut(animationSpec = KasaneruMotion.fastEffects(reducedMotion)),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              SettingSwitchRow(
                title = "Листать касанием экрана",
                subtitle = "Верхняя зона — назад, нижняя — вперёд, центр — панель",
                checked = prefs.tapZonePaging,
                onCheckedChange = { enabled -> onUpdatePrefs { it.copy(tapZonePaging = enabled) } },
              )

              SettingSwitchRow(
                title = "Полноэкранный режим",
                subtitle = "Скрывать системную строку состояния при чтении",
                checked = prefs.immersiveMode,
                onCheckedChange = { enabled -> onUpdatePrefs { it.copy(immersiveMode = enabled) } },
              )
            }
          }

          SettingSwitchRow(
            title = "Не гасить экран при чтении",
            subtitle = "Удерживает подсветку активной, пока открыта глава",
            checked = prefs.keepScreenOn,
            onCheckedChange = { enabled -> onUpdatePrefs { it.copy(keepScreenOn = enabled) } },
          )

          Spacer(Modifier.height(4.dp))

          val isAutoBrightness = prefs.readerBrightness < 0f
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LabeledSlider(
              label = "Яркость в читалке",
              valueText = if (isAutoBrightness) "Системная" else "${(brightnessDraft * 100f).roundToInt()}%",
              value = brightnessDraft,
              range = 0.05f..1.0f,
              steps = 18,
              reducedMotion = reducedMotion,
              onValueChange = { next ->
                val snapped = (next * 20f).roundToInt() / 20f
                brightnessDraft = snapped.coerceIn(0.05f, 1f)
              },
              onValueChangeFinished = {
                val target = brightnessDraft
                onUpdatePrefs { it.copy(readerBrightness = target) }
              },
            )
            if (!isAutoBrightness) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
              ) {
                TextButton(onClick = { onUpdatePrefs { it.copy(readerBrightness = -1f) } }) {
                  Text("Сбросить на системную")
                }
              }
            }
          }

          LabeledSlider(
            label = "Скорость чтения (прогноз времени)",
            valueText = "${wpmDraft.roundToInt()} сл/мин",
            value = wpmDraft,
            range = 120f..400f,
            steps = 13,
            reducedMotion = reducedMotion,
            onValueChange = { next ->
              wpmDraft = ((next / 20f).roundToInt() * 20f).coerceIn(120f, 400f)
            },
            onValueChangeFinished = {
              val target = wpmDraft.roundToInt().coerceIn(120, 400)
              onUpdatePrefs { it.copy(readingWpm = target) }
            },
          )

          SettingSwitchRow(
            title = "Уведомлять о новых главах",
            subtitle = "Фоновая проверка обновлений на сайте раз в 12 часов",
            checked = prefs.notifyNewChapters,
            onCheckedChange = { enabled ->
              if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                  context,
                  Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                  notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  return@SettingSwitchRow
                }
              }
              onUpdatePrefs { it.copy(notifyNewChapters = enabled) }
            },
          )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Section 4: Source URL with fluid AnimatedContent transition
        val urlEnterEffects = KasaneruMotion.defaultEffects<Float>(reducedMotion)
        val urlExitEffects = KasaneruMotion.fastEffects<Float>(reducedMotion)
        val urlSizeSpatial = KasaneruMotion.defaultSpatial<IntSize>(reducedMotion)

        AnimatedContent(
          targetState = showUrlEditor,
          transitionSpec = {
            (fadeIn(animationSpec = urlEnterEffects) togetherWith fadeOut(animationSpec = urlExitEffects))
              .using(SizeTransform(clip = false) { _, _ -> urlSizeSpatial })
          },
          label = "sourceUrlEditorTransition",
        ) { editing ->
          if (!editing) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(
                modifier = Modifier
                  .weight(1f)
                  .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = "Источник глав · ${activeRoute.sinNameRu} (HTTPS)",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = activeBaseUrl,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              TextButton(
                onClick = {
                  urlDraft = activeBaseUrl
                  urlError = null
                  showUrlEditor = true
                },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
              ) {
                Text("Изменить")
              }
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = urlDraft,
                onValueChange = {
                  urlDraft = it
                  urlError = null
                },
                label = { Text("URL сайта GitHub Pages (https://)") },
                isError = urlError != null,
                supportingText = urlError?.let { msg -> { Text(msg) } },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
              ) {
                TextButton(
                  onClick = {
                    urlDraft = activeBaseUrl
                    urlError = null
                    showUrlEditor = false
                  },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) { Text("Отмена") }
                Spacer(Modifier.width(8.dp))
                Button(
                  onClick = {
                    val trimmed = urlDraft.trim()
                    if (!trimmed.startsWith("https://", ignoreCase = true) || trimmed.length < 12) {
                      urlError = "Укажите корректный адрес, начинающийся с https://"
                    } else {
                      val normalized = PrefsStore.normalizeBaseUrl(trimmed, activeRoute.defaultBaseUrl)
                      onUpdatePrefs { it.withBaseUrl(activeRoute, normalized) }
                      showUrlEditor = false
                    }
                  },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) { Text("Сохранить", style = KasaneruEmphasizedTypography.labelLarge) }
              }
            }
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Section 5: Backup & Restore (zero-permission JSON export/import)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SectionLabel("Резервная копия")
          Text(
            text = "Сохраните прогресс чтения, закладки и настройки в JSON-файл или восстановите их на другом устройстве.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          AnimatedVisibility(
            visible = backupFeedback != null,
            enter = androidx.compose.animation.expandVertically(
              animationSpec = KasaneruMotion.defaultSpatial(reducedMotion),
            ) + fadeIn(animationSpec = KasaneruMotion.defaultEffects(reducedMotion)),
            exit = androidx.compose.animation.shrinkVertically(
              animationSpec = KasaneruMotion.fastSpatial(reducedMotion),
            ) + fadeOut(animationSpec = KasaneruMotion.fastEffects(reducedMotion)),
          ) {
            val (msg, isError) = backupFeedback ?: ("" to false)
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = msg,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = { exportLauncher.launch("reif-backup.json") },
              modifier = Modifier.weight(1f),
            ) {
              Text("Экспорт")
            }
            OutlinedButton(
              onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
              modifier = Modifier.weight(1f),
            ) {
              Text("Импорт")
            }
          }
        }

        Spacer(Modifier.height(2.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = { showResetConfirm = true },
            modifier = Modifier.weight(1f),
          ) {
            Text("Сбросить стиль", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
          Button(
            onClick = onDismiss,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.weight(1f),
          ) {
            Text("Готово", style = KasaneruEmphasizedTypography.labelLarge)
          }
        }
      }
    }
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      title = {
        Text(
          text = "Сбросить стиль чтения?",
          style = KasaneruEmphasizedTypography.headlineSmall,
        )
      },
      text = {
        Text(
          text = "Шрифт, размер текста, отступы и тема оформления вернутся к значениям по умолчанию. Прогресс чтения и закладки сохранятся.",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showResetConfirm = false
            onResetStyle()
          },
          shapes = ButtonDefaults.shapes(),
        ) {
          Text("Сбросить", style = KasaneruEmphasizedTypography.labelLarge)
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) {
          Text("Отмена")
        }
      },
    )
  }
}

@Composable
private fun SectionLabel(text: String) {
  Text(
    text = text,
    style = KasaneruEmphasizedTypography.titleMedium,
    color = MaterialTheme.colorScheme.onSurface,
    modifier = Modifier.semantics { heading() },
  )
}

@Composable
private fun ThemeSwatchItem(
  theme: ReaderTheme,
  route: IfRoute,
  sepiaAccent: SepiaAccent,
  selected: Boolean,
  reducedMotion: Boolean,
  onClick: () -> Unit,
) {
  val systemScheme = if (theme == ReaderTheme.SYSTEM) resolveSystemColorScheme(route) else null
  val previewScheme = if (theme == ReaderTheme.SYSTEM) {
    systemScheme!!
  } else {
    staticColorSchemeFor(theme, route, sepiaAccent)
  }
  val previewSurface = previewScheme.surface
  val previewText = previewScheme.onSurface
  val previewAccent = previewScheme.primary

  val interactionSource = remember { MutableInteractionSource() }
  val swatchShape = rememberExpressiveSelectableShape(
    selected = selected,
    interactionSource = interactionSource,
    unselectedRadius = 16.dp,
    selectedRadius = 10.dp,
    pressedRadius = 7.dp,
    reducedMotion = reducedMotion,
  )
  val borderWidth by animateDpAsState(
    targetValue = if (selected) 2.dp else 1.dp,
    animationSpec = KasaneruMotion.fastSpatial(reducedMotion),
    label = "swatchBorderWidth",
  )
  val borderColor by animateColorAsState(
    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
    animationSpec = KasaneruMotion.fastEffects(reducedMotion),
    label = "swatchBorderColor",
  )
  val labelColor by animateColorAsState(
    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    animationSpec = KasaneruMotion.fastEffects(reducedMotion),
    label = "swatchLabelColor",
  )

  val checkScaleSpec = KasaneruMotion.fastSpatial<Float>(reducedMotion)
  val checkFadeSpec = KasaneruMotion.fastEffects<Float>(reducedMotion)

  Column(
    modifier = Modifier
      .defaultMinSize(minWidth = 76.dp, minHeight = 48.dp)
      .clip(MaterialTheme.shapes.largeIncreased) // Optical roundness: 20dp outer - 4dp padding = 16dp inner swatch
      .selectable(
        selected = selected,
        interactionSource = interactionSource,
        indication = LocalIndication.current,
        role = Role.RadioButton,
        onClick = onClick,
      )
      .padding(4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(
      modifier = Modifier
        .size(width = 68.dp, height = 46.dp)
        .clip(swatchShape)
        .background(previewSurface)
        .border(
          width = borderWidth.coerceAtLeast(1.dp),
          color = borderColor,
          shape = swatchShape,
        )
        .padding(8.dp),
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.align(Alignment.CenterStart),
      ) {
        Box(
          modifier = Modifier
            .size(width = 24.dp, height = 4.dp)
            .clip(CircleShape)
            .background(previewAccent),
        )
        Box(
          modifier = Modifier
            .size(width = 40.dp, height = 3.dp)
            .clip(CircleShape)
            .background(previewText.copy(alpha = 0.7f)),
        )
        Box(
          modifier = Modifier
            .size(width = 30.dp, height = 3.dp)
            .clip(CircleShape)
            .background(previewText.copy(alpha = 0.45f)),
        )
      }

      androidx.compose.animation.AnimatedVisibility(
        visible = selected,
        enter = scaleIn(animationSpec = checkScaleSpec, initialScale = 0.5f) + fadeIn(animationSpec = checkFadeSpec),
        exit = scaleOut(animationSpec = checkScaleSpec, targetScale = 0.5f) + fadeOut(animationSpec = checkFadeSpec),
        modifier = Modifier.align(Alignment.TopEnd),
      ) {
        Box(
          modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = KasaneruIcons.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(12.dp),
          )
        }
      }
    }

    Text(
      text = theme.titleRu,
      style = if (selected) KasaneruEmphasizedTypography.labelMedium else MaterialTheme.typography.labelMedium,
      color = labelColor,
      maxLines = 1,
    )
  }
}

@Composable
private fun SettingSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 56.dp)
      .clip(MaterialTheme.shapes.medium)
      .toggleable(
        value = checked,
        role = Role.Switch,
        onValueChange = onCheckedChange,
      )
      .padding(vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(end = 12.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = null,
      thumbContent = if (checked) {
        {
          Icon(
            imageVector = KasaneruIcons.Check,
            contentDescription = null,
            modifier = Modifier.size(SwitchDefaults.IconSize),
          )
        }
      } else null,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LabeledSlider(
  label: String,
  valueText: String,
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  steps: Int,
  reducedMotion: Boolean,
  onValueChange: (Float) -> Unit,
  onValueChangeFinished: () -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  var isDragging by remember { mutableStateOf(false) }
  var lastHapticLabel by remember { mutableStateOf(valueText) }
  val sliderState = remember(range, steps) {
    SliderState(
      value.coerceIn(range),
      steps,
      range,
    )
  }
  LaunchedEffect(value) {
    if (!isDragging) {
      sliderState.value = value.coerceIn(range)
    }
  }
  val badgeScale by animateFloatAsState(
    targetValue = if (isDragging && !reducedMotion) 1.07f else 1f,
    animationSpec = KasaneruMotion.fastSpatial(reducedMotion),
    label = "sliderValueScale",
  )
  val badgeBg by animateColorAsState(
    targetValue = if (isDragging) {
      MaterialTheme.colorScheme.primaryContainer
    } else {
      Color.Transparent
    },
    animationSpec = KasaneruMotion.fastEffects(reducedMotion),
    label = "sliderValueBg",
  )
  val badgeTextColor by animateColorAsState(
    targetValue = if (isDragging) {
      MaterialTheme.colorScheme.onPrimaryContainer
    } else {
      MaterialTheme.colorScheme.primary
    },
    animationSpec = KasaneruMotion.fastEffects(reducedMotion),
    label = "sliderValueColor",
  )

  Column {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clearAndSetSemantics {},
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Box(
        modifier = Modifier
          .graphicsLayer {
            scaleX = badgeScale
            scaleY = badgeScale
          }
          .clip(CircleShape)
          .background(badgeBg)
          .padding(horizontal = 8.dp, vertical = 2.dp),
      ) {
        Text(
          text = valueText,
          style = KasaneruEmphasizedTypography.labelLarge,
          color = badgeTextColor,
        )
      }
    }
    Slider(
      state = sliderState,
      colors = SliderDefaults.colors(
        inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
      ),
      onValueChange = { next ->
        isDragging = true
        sliderState.value = next
        onValueChange(next)
        if (lastHapticLabel != valueText) {
          lastHapticLabel = valueText
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
      },
      onValueChangeFinished = {
        isDragging = false
        onValueChangeFinished()
      },
      modifier = Modifier.semantics {
        contentDescription = "$label: $valueText"
      },
    )
  }
}
