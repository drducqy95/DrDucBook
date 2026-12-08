package io.legado.app.ui.assetdelivery.hf

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.base.BaseComposeActivity
import org.koin.androidx.viewmodel.ext.android.viewModel

class HuggingFaceAssetManagerActivity : BaseComposeActivity() {

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, HuggingFaceAssetManagerActivity::class.java))
        }
    }

    private val viewModel: HuggingFaceAssetViewModel by viewModel()

    @Composable
    override fun Content() {
        val state = viewModel.uiState.collectAsStateWithLifecycle().value
        HuggingFaceAssetManagerScreen(
            state = state,
            onIntent = viewModel::onIntent,
            effects = viewModel.effects,
            onBack = { finish() },
        )
    }
}
