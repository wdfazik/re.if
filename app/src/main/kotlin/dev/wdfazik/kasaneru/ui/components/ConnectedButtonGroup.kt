package dev.wdfazik.kasaneru.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.wdfazik.kasaneru.ui.theme.KasaneruEmphasizedTypography
import dev.wdfazik.kasaneru.ui.theme.KasaneruMotion
import dev.wdfazik.kasaneru.ui.theme.LocalReducedMotion

/**
 * Native Material 3 Expressive Connected Button Group (single-select, material3 1.5.0).
 *
 * Built on official [ToggleButton] + [ButtonGroupDefaults.ConnectedSpaceBetween] +
 * [ButtonGroupDefaults.connectedLeadingButtonShapes] / [connectedMiddleButtonShapes] /
 * [connectedTrailingButtonShapes], replacing the retired `SingleChoiceSegmentedButtonRow`.
 */
private val ConnectedButtonPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ConnectedButtonGroup(
  items: List<T>,
  selectedItem: T,
  labelFor: (T) -> String,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
  selectedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
  selectedContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
  unselectedContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
  unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
  unselectedBorderColor: Color? = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
  showSelectedCheckmark: Boolean = true,
) {
  val reducedMotion = LocalReducedMotion.current
  val checkExpandSpec = KasaneruMotion.fastSpatial<IntSize>(reducedMotion)
  val fastFadeSpec = KasaneruMotion.fastEffects<Float>(reducedMotion)

  val unselectedBorder = androidx.compose.runtime.remember(unselectedBorderColor) {
    unselectedBorderColor?.let { BorderStroke(1.dp, it) }
  }

  val buttonColors = ToggleButtonDefaults.colors(
    containerColor = unselectedContainerColor,
    contentColor = unselectedContentColor,
    checkedContainerColor = selectedContainerColor,
    checkedContentColor = selectedContentColor,
  )

  Row(
    modifier = modifier
      .fillMaxWidth()
      .selectableGroup(),
    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    items.forEachIndexed { index, item ->
      val selected = item == selectedItem
      val shapes = when {
        items.size <= 1 -> ToggleButtonDefaults.shapesFor(ToggleButtonDefaults.size)
        index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
        index == items.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
      }

      ToggleButton(
        checked = selected,
        onCheckedChange = { if (!selected) onSelect(item) },
        shapes = shapes,
        colors = buttonColors,
        border = if (!selected) unselectedBorder else null,
        contentPadding = ConnectedButtonPadding,
        modifier = Modifier
          .weight(1f)
          .semantics { role = Role.RadioButton },
      ) {
        if (showSelectedCheckmark) {
          AnimatedVisibility(
            visible = selected,
            enter = expandHorizontally(animationSpec = checkExpandSpec) + fadeIn(animationSpec = fastFadeSpec),
            exit = shrinkHorizontally(animationSpec = checkExpandSpec) + fadeOut(animationSpec = fastFadeSpec),
          ) {
            Icon(
              imageVector = KasaneruIcons.Check,
              contentDescription = null,
              modifier = Modifier
                .padding(end = 6.dp)
                .size(16.dp),
            )
          }
        }
        Text(
          text = labelFor(item),
          style = if (selected) {
            KasaneruEmphasizedTypography.labelLarge
          } else {
            MaterialTheme.typography.labelLarge
          },
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
