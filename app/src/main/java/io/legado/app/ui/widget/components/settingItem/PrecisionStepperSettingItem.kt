package io.legado.app.ui.widget.components.settingItem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.drducbook.app.R
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.button.series.SmallOutlinedButton
import io.legado.app.ui.widget.components.card.TextCard
import io.legado.app.ui.widget.components.dialog.NumberInputDialog
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun PrecisionStepperSettingItem(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    imageVector: ImageVector? = null,
    color: Color? = LegadoTheme.colorScheme.surfaceContainerLow,
    enabled: Boolean = true,
    stepSize: Float = 0.1f,
    defaultValue: Float = 1.0f,
    valueFormat: ((Float) -> String) = { String.format(java.util.Locale.US, "%.1fx", it) },
) {
    var showInputDialog by remember { mutableStateOf(false) }

    TinySettingItem(
        title = title,
        description = description,
        imageVector = imageVector,
        modifier = modifier,
        color = color,
        enabled = enabled,
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Minus button
                SmallOutlinedButton(
                    onClick = {
                        val roundedCurrent = (value * 10f).roundToInt()
                        val stepInt = (stepSize * 10f).roundToInt().coerceAtLeast(1)
                        val newValue = ((roundedCurrent - stepInt) / 10f).coerceIn(valueRange)
                        onValueChange(newValue)
                    },
                    enabled = enabled && value > valueRange.start,
                    icon = Icons.Default.Remove,
                    contentDescription = stringResource(R.string.a11y_decrease),
                )

                // Click-to-type Value Box
                TextCard(
                    cornerRadius = 8.dp,
                    horizontalPadding = 10.dp,
                    verticalPadding = 6.dp,
                    text = valueFormat(value),
                    backgroundColor = LegadoTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (enabled) LegadoTheme.colorScheme.onSurface else LegadoTheme.colorScheme.outline,
                    modifier = Modifier.clickable(enabled = enabled) {
                        showInputDialog = true
                    }
                )

                // Plus button
                SmallOutlinedButton(
                    onClick = {
                        val roundedCurrent = (value * 10f).roundToInt()
                        val stepInt = (stepSize * 10f).roundToInt().coerceAtLeast(1)
                        val newValue = ((roundedCurrent + stepInt) / 10f).coerceIn(valueRange)
                        onValueChange(newValue)
                    },
                    enabled = enabled && value < valueRange.endInclusive,
                    icon = Icons.Default.Add,
                    contentDescription = stringResource(R.string.a11y_increase),
                )

                // Quick Reset button (if not default)
                if (abs(value - defaultValue) > 0.01f) {
                    SmallOutlinedButton(
                        onClick = { onValueChange(defaultValue) },
                        enabled = enabled,
                        icon = Icons.Default.Refresh,
                        contentDescription = "Reset",
                    )
                }
            }
        }
    )

    if (showInputDialog) {
        NumberInputDialog(
            show = true,
            title = title,
            initialValue = value,
            valueRange = valueRange,
            stepSize = stepSize,
            onDismissRequest = { showInputDialog = false },
            onConfirm = { newVal ->
                val rounded = (newVal * 10f).roundToInt() / 10f
                onValueChange(rounded.coerceIn(valueRange))
            }
        )
    }
}
