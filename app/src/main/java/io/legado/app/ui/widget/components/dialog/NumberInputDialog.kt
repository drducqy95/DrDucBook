package io.legado.app.ui.widget.components.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.drducbook.app.R
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.alert.AppAlertDialog

@Composable
fun NumberInputDialog(
    show: Boolean,
    title: String,
    initialValue: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    stepSize: Float = 0.1f,
    onDismissRequest: () -> Unit,
    onConfirm: (Float) -> Unit,
) {
    var text by remember(show, initialValue) {
        val formatted = if (initialValue % 1f == 0f) {
            String.format(java.util.Locale.US, "%.1f", initialValue)
        } else {
            String.format(java.util.Locale.US, "%.2f", initialValue)
        }
        mutableStateOf(formatted)
    }

    AppAlertDialog(
        show = show,
        onDismissRequest = onDismissRequest,
        title = title,
        content = {
            Column {
                AppTextField(
                    value = text,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d*$"""))) {
                            text = input
                        }
                    },
                    label = "${valueRange.start}x - ${valueRange.endInclusive}x",
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmText = stringResource(R.string.ok),
        onConfirm = {
            val num = text.toFloatOrNull() ?: initialValue
            val coerced = num.coerceIn(valueRange)
            onConfirm(coerced)
            onDismissRequest()
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismissRequest,
    )
}
