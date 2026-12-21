package dev.wdfazik.kasaneru.ui.components

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import dev.wdfazik.kasaneru.data.IfRoute
import dev.wdfazik.kasaneru.data.ReaderTheme
import dev.wdfazik.kasaneru.ui.theme.KasaneruEmphasizedTypography
import dev.wdfazik.kasaneru.ui.theme.KasaneruExtendedShapes
import dev.wdfazik.kasaneru.ui.theme.KasaneruSerifFontFamily
import dev.wdfazik.kasaneru.ui.theme.staticColorSchemeFor
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class QuoteCardMood(val titleRu: String) {
  ROUTE("Ветка"),
  PARCHMENT("Пергамент"),
  INK("Чернила"),
}

/**
 * Expressive Quote Card Studio: lets readers preview and export a stylized, theme-matched PNG
 * quote card featuring the active IF route's palette, kanji seal watermark, and PT Serif typography.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QuoteCardSheet(
  quote: String,
  chapterTitle: String,
  route: IfRoute,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberBottomSheetState(
    SheetValue.Hidden,
    setOf(SheetValue.Hidden, SheetValue.Expanded),
  )
  val graphicsLayer = rememberGraphicsLayer()
  var mood by remember { mutableStateOf(QuoteCardMood.ROUTE) }
  var isExporting by remember { mutableStateOf(false) }

  val currentScheme = MaterialTheme.colorScheme
  val cardScheme = remember(mood, route, currentScheme) {
    when (mood) {
      QuoteCardMood.ROUTE -> currentScheme
      QuoteCardMood.PARCHMENT -> staticColorSchemeFor(ReaderTheme.SEPIA, route)
      QuoteCardMood.INK -> staticColorSchemeFor(ReaderTheme.NIGHT, route)
    }
  }

  val cleanQuote = remember(quote) {
    val trimmed = quote.trim()
    if (trimmed.length > 420) trimmed.take(417).trimEnd() + "…" else trimmed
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
          .widthIn(max = 560.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Text(
          text = "Карточка цитаты",
          style = KasaneruEmphasizedTypography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.semantics { heading() },
        )

        // Capturable stylized quote card preview
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .drawWithContent {
              graphicsLayer.record {
                this@drawWithContent.drawContent()
              }
              drawLayer(graphicsLayer)
            },
        ) {
          Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = cardScheme.surface,
            border = BorderStroke(1.dp, cardScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            ) {
              // Subtle route seal kanji watermark
              Text(
                text = route.sealKanji,
                fontFamily = KasaneruSerifFontFamily,
                fontSize = 84.sp,
                fontWeight = FontWeight.Bold,
                color = cardScheme.primary.copy(alpha = 0.09f),
                modifier = Modifier.align(Alignment.BottomEnd),
              )

              Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = "Re:Zero · ${route.tagEn}",
                    style = KasaneruEmphasizedTypography.labelMedium,
                    color = cardScheme.primary,
                  )
                  Surface(
                    shape = MaterialTheme.shapes.small,
                    color = cardScheme.tertiaryContainer,
                  ) {
                    Text(
                      text = route.sealKanji,
                      style = KasaneruEmphasizedTypography.labelSmall,
                      color = cardScheme.onTertiaryContainer,
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                  }
                }

                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                      drawRect(
                        color = cardScheme.primary,
                        size = Size(3.dp.toPx(), size.height),
                      )
                    }
                    .padding(start = 16.dp, top = 2.dp, bottom = 2.dp),
                ) {
                  Text(
                    text = "«$cleanQuote»",
                    fontFamily = KasaneruSerifFontFamily,
                    fontSize = 18.sp,
                    lineHeight = 27.sp,
                    color = cardScheme.onSurface,
                  )
                }

                HorizontalDivider(color = cardScheme.outlineVariant)

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = chapterTitle,
                    fontFamily = KasaneruSerifFontFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = 13.sp,
                    color = cardScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  Spacer(Modifier.width(12.dp))
                  Text(
                    text = route.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = cardScheme.primary,
                  )
                }
              }
            }
          }
        }

        ConnectedButtonGroup(
          items = QuoteCardMood.entries,
          selectedItem = mood,
          labelFor = { it.titleRu },
          onSelect = { mood = it },
        )

        Button(
          onClick = {
            if (isExporting) return@Button
            isExporting = true
            scope.launch {
              try {
                val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                val file = withContext(Dispatchers.IO) {
                  val dir = File(context.cacheDir, "quotes").apply { mkdirs() }
                  val outFile = File(dir, "reif_quote_${System.currentTimeMillis()}.png")
                  outFile.outputStream().use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                  }
                  // Keep quotes cache tidy (max 5 recent files)
                  dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(5)?.forEach { it.delete() }
                  outFile
                }
                val uri = FileProvider.getUriForFile(
                  context,
                  "${context.packageName}.fileprovider",
                  file,
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                  type = "image/png"
                  putExtra(Intent.EXTRA_STREAM, uri)
                  addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Поделиться карточкой цитаты"))
                onDismiss()
              } catch (_: Exception) {
                isExporting = false
              }
            }
          },
          enabled = !isExporting,
          shapes = ButtonDefaults.shapes(),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(
            imageVector = KasaneruIcons.Share,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (isExporting) "Подготовка карточки…" else "Поделиться картинкой",
            style = KasaneruEmphasizedTypography.labelLarge,
          )
        }
      }
    }
  }
}
