package io.legado.app.ui.config.themeConfig

import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.drducbook.app.R
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.button.series.SmallTonalButton
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.icon.BundledIconRegistry
import io.legado.app.ui.widget.components.icon.IconPresetPickerSheet
import java.io.File

private data class NavIconDestination(
    val key: String,
    @param:StringRes val labelRes: Int,
    val path: String,
    val onSetPath: (String) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NavIconManageSheet(
    show: Boolean,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    var activeDest by remember { mutableStateOf<String?>(null) }
    var pickerForDest by remember { mutableStateOf<NavIconDestination?>(null) }

    val destinations = listOf(
        NavIconDestination("home", R.string.home, ThemeConfig.navIconHome) { ThemeConfig.navIconHome = it },
        NavIconDestination("bookshelf", R.string.bookshelf, ThemeConfig.navIconBookshelf) { ThemeConfig.navIconBookshelf = it },
        NavIconDestination("explore", R.string.discovery, ThemeConfig.navIconExplore) { ThemeConfig.navIconExplore = it },
        NavIconDestination("downloads", R.string.download, ThemeConfig.navIconDownloads) { ThemeConfig.navIconDownloads = it },
        NavIconDestination("workspace", R.string.workspace_title, ThemeConfig.navIconWorkspace) { ThemeConfig.navIconWorkspace = it },
        NavIconDestination("my", R.string.my, ThemeConfig.navIconMy) { ThemeConfig.navIconMy = it },
    )

    val ioScope = androidx.compose.runtime.rememberCoroutineScope()
    val selectImage = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        val dest = activeDest ?: return@rememberLauncherForActivityResult
        activeDest = null
        uri?.let {
            ioScope.launch {
                val savedPath = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val inputStream = context.contentResolver.openInputStream(it) ?: return@withContext null
                    val iconDir = File(context.filesDir, "nav_icons")
                    iconDir.mkdirs()
                    val destFile = File(iconDir, "$dest.png")
                    inputStream.use { input ->
                        destFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    destFile.absolutePath
                } ?: return@launch
                destinations.firstOrNull { d -> d.key == dest }?.onSetPath?.invoke(savedPath)
            }
        }
    }

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.theme_config_nav_icons),
    ) {
        Column(modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp)) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 3,
            ) {
                destinations.forEach { dest ->
                    val label = stringResource(dest.labelRes)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        NormalCard(
                            onClick = {
                                pickerForDest = dest
                            },
                            cornerRadius = 12.dp,
                            containerColor = LegadoTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        ) {
                            if (dest.path.isNotEmpty()) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    if (dest.path.startsWith("bundled://")) {
                                        val iconKey = dest.path.removePrefix("bundled://")
                                        AppIcon(
                                            imageVector = BundledIconRegistry.getVector(iconKey),
                                            contentDescription = label,
                                            modifier = Modifier
                                                .size(32.dp)
                                                .align(Alignment.Center),
                                            tint = LegadoTheme.colorScheme.primary,
                                        )
                                    } else {
                                        AsyncImage(
                                            model = dest.path,
                                            contentDescription = label,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Fit
                                        )
                                    }
                                    SmallTonalButton(
                                        onClick = { dest.onSetPath("") },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(24.dp),
                                        icon = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.close)
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AppIcon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = stringResource(
                                            R.string.theme_config_add_nav_icon,
                                            label
                                        ),
                                        modifier = Modifier.size(32.dp),
                                        tint = LegadoTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        AppText(
                            text = label,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        }
    }

    pickerForDest?.let { dest ->
        IconPresetPickerSheet(
            show = true,
            currentIcon = if (dest.path.startsWith("bundled://")) dest.path.removePrefix("bundled://") else null,
            onDismissRequest = { pickerForDest = null },
            onSelectBundledIcon = { key ->
                dest.onSetPath("bundled://$key")
                pickerForDest = null
            },
            onPickCustomImage = {
                activeDest = dest.key
                selectImage.launch("image/*")
                pickerForDest = null
            },
            onResetDefault = {
                dest.onSetPath("")
                pickerForDest = null
            },
        )
    }
}
