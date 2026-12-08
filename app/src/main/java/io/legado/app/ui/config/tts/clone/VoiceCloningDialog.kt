package io.legado.app.ui.config.tts.clone

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.legado.app.model.tts.VieNeuVoiceCloner
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.button.series.MediumTonalButton
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private enum class MicState {
    IDLE,
    RECORDING,
    RECORDED
}

@Composable
fun VoiceCloningDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onVoiceCloned: (voiceId: Int, voiceName: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!show) return

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var voiceName by remember { mutableStateOf("") }
    var selectedAudioUri by remember { mutableStateOf<Uri?>(null) }
    var selectedAudioName by remember { mutableStateOf<String?>(null) }
    var isCloning by remember { mutableStateOf(false) }

    // Recording states
    var micState by remember { mutableStateOf(MicState.IDLE) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var recordedFile by remember { mutableStateOf<File?>(null) }
    var isPlayingPreview by remember { mutableStateOf(false) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    val recorder = remember { WavAudioRecorder(context) }

    // Clean up on dismiss or dispose
    DisposableEffect(Unit) {
        onDispose {
            recorder.stop()
            mediaPlayer?.runCatching {
                stop()
                release()
            }
            mediaPlayer = null
        }
    }

    fun stopAudioRecording() {
        val file = recorder.stop()
        micState = MicState.RECORDED
        recordedFile = file
        if (file != null && file.isFile && file.length() > 44) {
            selectedAudioUri = Uri.fromFile(file)
            selectedAudioName = "Bản thu âm trực tiếp (${recordingSeconds}s)"
        }
    }

    // Permission launcher for RECORD_AUDIO
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            recordingSeconds = 0
            try {
                recorder.start(scope) {
                    stopAudioRecording()
                }
                micState = MicState.RECORDING
            } catch (e: Throwable) {
                context.toastOnUi("Lỗi micro: ${e.localizedMessage}")
            }
        } else {
            context.toastOnUi("Cần cấp quyền micro để thu âm giọng nói")
        }
    }

    // Timer effect while recording
    LaunchedEffect(micState) {
        if (micState == MicState.RECORDING) {
            recordingSeconds = 0
            while (micState == MicState.RECORDING) {
                delay(1000)
                recordingSeconds++
                if (recordingSeconds >= 10) {
                    stopAudioRecording()
                    break
                }
            }
        }
    }

    // File picker fallback
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            mediaPlayer?.runCatching { stop(); release() }
            mediaPlayer = null
            isPlayingPreview = false
            micState = MicState.IDLE
            selectedAudioUri = it
            selectedAudioName = it.lastPathSegment ?: "audio_sample.wav"
        }
    }

    AppModalBottomSheet(
        show = show,
        onDismissRequest = {
            if (!isCloning) {
                recorder.stop()
                mediaPlayer?.runCatching { stop(); release() }
                onDismissRequest()
            }
        },
        title = "Tạo giọng nói AI (VieNeu Voice Cloning)",
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppText(
                text = "Thu âm giọng đọc của bạn từ 3-10 giây để trích xuất đặc trưng âm sắc (192-d speaker embedding) và tạo giọng đọc sách nói độc quyền.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            AppTextField(
                value = voiceName,
                onValueChange = { voiceName = it },
                label = "Tên giọng đọc (VD: Giọng Bác Đạt, Giọng Mỹ Linh)",
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            // Section: Micro Recording & Audio Sample
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), MaterialTheme.shapes.medium)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (micState) {
                    MicState.IDLE -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MediumTonalButton(
                                text = "Bắt đầu thu âm (3-10s)",
                                onClick = {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        recordingSeconds = 0
                                        try {
                                            recorder.start(scope) {
                                                stopAudioRecording()
                                            }
                                            micState = MicState.RECORDING
                                        } catch (e: Throwable) {
                                            context.toastOnUi("Lỗi micro: ${e.localizedMessage}")
                                        }
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            MediumTonalButton(
                                text = "Chọn file",
                                onClick = { audioPickerLauncher.launch("audio/*") },
                            )
                        }
                    }

                    MicState.RECORDING -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error)
                                )
                                AppText(
                                    text = "Đang ghi âm: 00:0${recordingSeconds}s / 10s",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            MediumTonalButton(
                                text = if (recordingSeconds >= 3) "Dừng thu" else "${3 - recordingSeconds}s nữa...",
                                onClick = {
                                    if (recordingSeconds >= 3) {
                                        stopAudioRecording()
                                    }
                                },
                            )
                        }
                    }

                    MicState.RECORDED -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MediumTonalButton(
                                text = if (isPlayingPreview) "Dừng phát" else "Nghe lại mẫu",
                                onClick = {
                                    val file = recordedFile
                                    if (file != null && file.isFile) {
                                        if (isPlayingPreview) {
                                            mediaPlayer?.runCatching { stop(); release() }
                                            mediaPlayer = null
                                            isPlayingPreview = false
                                        } else {
                                            val mp = MediaPlayer().apply {
                                                setDataSource(file.absolutePath)
                                                prepare()
                                                setOnCompletionListener {
                                                    isPlayingPreview = false
                                                }
                                                start()
                                            }
                                            mediaPlayer = mp
                                            isPlayingPreview = true
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            MediumTonalButton(
                                text = "Thu âm lại",
                                onClick = {
                                    mediaPlayer?.runCatching { stop(); release() }
                                    mediaPlayer = null
                                    isPlayingPreview = false
                                    recordingSeconds = 0
                                    try {
                                        recorder.start(scope) {
                                            stopAudioRecording()
                                        }
                                        micState = MicState.RECORDING
                                    } catch (e: Throwable) {
                                        context.toastOnUi("Lỗi micro: ${e.localizedMessage}")
                                    }
                                },
                            )
                            MediumTonalButton(
                                text = "Đổi file",
                                onClick = { audioPickerLauncher.launch("audio/*") },
                            )
                        }
                    }
                }

                selectedAudioName?.let { name ->
                    AppText(
                        text = "Đã chọn: $name",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            AnimatedVisibility(visible = isCloning) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.size(12.dp))
                    AppText(
                        text = "Đang trích xuất đặc trưng âm thanh bằng AI...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            MediumTonalButton(
                text = if (isCloning) "Đang tạo giọng..." else "Bắt đầu tạo giọng AI",
                onClick = {
                    if (voiceName.isBlank()) {
                        context.toastOnUi("Vui lòng nhập tên giọng đọc")
                    } else if (selectedAudioUri == null) {
                        context.toastOnUi("Vui lòng thu âm hoặc chọn file âm thanh mẫu")
                    } else {
                        isCloning = true
                        mediaPlayer?.runCatching { stop(); release() }
                        mediaPlayer = null
                        isPlayingPreview = false

                        scope.launch {
                            val result = VieNeuVoiceCloner.cloneVoice(context, voiceName, selectedAudioUri)
                            isCloning = false
                            result.onSuccess { voice ->
                                runCatching {
                                    context.sendBroadcast(
                                        android.content.Intent(io.legado.app.constant.IntentAction.localTtsReloadModels)
                                            .setPackage(context.packageName)
                                    )
                                }
                                context.toastOnUi("Tạo giọng ${voice.name} thành công!")
                                onVoiceCloned(voice.id, voice.name)
                                onDismissRequest()
                            }.onFailure { error ->
                                context.toastOnUi("Lỗi tạo giọng: ${error.localizedMessage}")
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
