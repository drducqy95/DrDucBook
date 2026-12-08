package io.legado.app.ui.game

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
        if (state.screenMode == GameScreenMode.WORLD_MAP) {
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
}
