package io.legado.app.ui.game

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.ui.game.sheet.GameSaveSlotsSheet
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel

@Composable
fun GameHubScreen(
    onBack: () -> Unit,
    viewModel: GameViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Xử lý nút Back của Android / Cử chỉ vuốt cạnh
    BackHandler {
        if (state.activeSheet == GameSheet.SaveSlots) {
            viewModel.onIntent(GameIntent.DismissSheet)
        } else if (state.screenMode == GameScreenMode.WORLD_MAP) {
            viewModel.onIntent(GameIntent.SwitchToMandala)
        } else {
            onBack()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is GameEffect.ShowToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
                GameEffect.Vibrate -> {
                    // Rung phản hồi nhẹ khi di chuyển hoặc sự kiện
                }
                GameEffect.NavigateBack -> onBack()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(
            targetState = state.screenMode,
            label = "GameScreenCrossfade",
            modifier = Modifier.fillMaxSize()
        ) { screenMode ->
            when (screenMode) {
                GameScreenMode.MULTIVERSE_MANDALA -> {
                    MultiverseMandalaScreen(
                        state = state,
                        onIntent = viewModel::onIntent,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                GameScreenMode.WORLD_MAP -> {
                    EasternWorldMapScreen(
                        state = state,
                        onIntent = viewModel::onIntent,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        if (state.activeSheet == null && state.activeDialog == null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 56.dp, end = 12.dp),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
            ) {
                IconButton(onClick = { viewModel.onIntent(GameIntent.OpenSaveSlots) }) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = "Lưu tiến trình",
                        tint = Color(0xFFFFD54F),
                    )
                }
            }
        }

        GameSaveSlotsSheet(
            show = state.activeSheet == GameSheet.SaveSlots,
            slots = state.saveSlots,
            onDismissRequest = { viewModel.onIntent(GameIntent.DismissSheet) },
            onSaveSlot = { slotId, label ->
                viewModel.onIntent(GameIntent.SaveGameToSlot(slotId, label))
            },
            onLoadSlot = { slotId ->
                viewModel.onIntent(GameIntent.LoadGameFromSlot(slotId))
            },
            onDeleteSlot = { slotId ->
                viewModel.onIntent(GameIntent.DeleteGameSaveSlot(slotId))
            },
        )
    }
}
