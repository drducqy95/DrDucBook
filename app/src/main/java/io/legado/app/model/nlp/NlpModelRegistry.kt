package io.legado.app.model.nlp

import android.content.Context
import io.legado.app.domain.model.ExternalAssetCatalog
import io.legado.app.help.asset.ExternalAssetResolver
import java.io.File
import java.io.IOException

data class NlpModelDescriptor(
    val id: String,
    val displayName: String,
    val type: NlpModelType,
    val requiredFiles: List<String>,
    val minRamRequiredMb: Int = 1000,
    val recommendedRamMb: Int = 2000,
)

enum class NlpModelType {
    EXTRACTOR,    // UIE, MiniRBT (NER & RE)
    GENERATIVE,   // Qwen, RWKV, Aquila (LLM / NMT)
}

class NlpModelRegistry(private val context: Context) {

    fun modelRoot(): File {
        val dir = File(context.filesDir, "models/nlp")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun modelDirectory(modelId: String): File {
        if (modelId == MINIRBT_H288_ID) {
            ExternalAssetResolver.resolveMiniRbtNerDir(context)?.let { return it }
        }
        return File(modelRoot(), modelId)
    }

    fun isInstalled(modelId: String): Boolean {
        if (modelId == MINIRBT_H288_ID && ExternalAssetResolver.isMiniRbtNerInstalled(context)) {
            return true
        }
        val dir = modelDirectory(modelId)
        if (!dir.isDirectory) return false
        val required = requiredFilesFor(modelId)
        return required.all { fileName ->
            File(dir, fileName).isFile ||
                (fileName == "model.onnx" && File(dir, "model_int4.onnx").isFile) ||
                (fileName == "model.onnx" && File(dir, "model_int8.onnx").isFile)
        }
    }

    fun missingFiles(modelId: String): List<String> {
        if (isInstalled(modelId)) return emptyList()
        val dir = modelDirectory(modelId)
        val required = requiredFilesFor(modelId)
        return required.filterNot { fileName ->
            File(dir, fileName).isFile ||
                (fileName == "model.onnx" && File(dir, "model_int4.onnx").isFile) ||
                (fileName == "model.onnx" && File(dir, "model_int8.onnx").isFile)
        }
    }

    fun installedDirectory(modelId: String): File {
        if (!isInstalled(modelId)) {
            val missing = missingFiles(modelId)
            throw IOException("Mô hình NLP '$modelId' chưa được cài đặt. Thiếu các tệp: ${missing.joinToString()}")
        }
        return modelDirectory(modelId)
    }

    fun listInstalledModels(): List<String> {
        val result = mutableSetOf<String>()
        if (ExternalAssetResolver.isMiniRbtNerInstalled(context)) {
            result.add(MINIRBT_H288_ID)
        }
        val root = modelRoot()
        val dirs = root.listFiles { file -> file.isDirectory } ?: emptyArray()
        dirs.forEach { dir ->
            if (isInstalled(dir.name)) {
                result.add(dir.name)
            }
        }
        return result.toList()
    }

    companion object {
        const val MINIRBT_H288_ID = ExternalAssetCatalog.nlpMinirbtH288AssetId
        const val QWEN25_05B_ID = ExternalAssetCatalog.llmQwen2505bAssetId
        const val QWEN25_05B_STORY_MNN_ID = ExternalAssetCatalog.llmQwen2505bStoryMnnAssetId
        const val SPARK_17B_STORY_MNN_ID = ExternalAssetCatalog.llmSpark17bStoryMnnAssetId
        const val RWKV6_04B_ID = ExternalAssetCatalog.llmRwkv604bAssetId
        const val AQUILA_135M_ID = "llm-aquila-135m-onnx"

        fun isMnnLlmModel(modelId: String): Boolean =
            modelId == QWEN25_05B_STORY_MNN_ID || modelId == SPARK_17B_STORY_MNN_ID

        val ALL_DESCRIPTORS = mapOf(
            MINIRBT_H288_ID to NlpModelDescriptor(
                id = MINIRBT_H288_ID,
                displayName = "DrDucBook MiniRBT-h288 NER ONNX INT8",
                type = NlpModelType.EXTRACTOR,
                requiredFiles = listOf("model.onnx", "vocab.txt"),
                minRamRequiredMb = 200,
                recommendedRamMb = 400,
            ),
            SPARK_17B_STORY_MNN_ID to NlpModelDescriptor(
                id = SPARK_17B_STORY_MNN_ID,
                displayName = "Spark-X2.6-1.7B Story MNN INT4 (Zh-Vi / OpenCL)",
                type = NlpModelType.GENERATIVE,
                requiredFiles = listOf("llm.mnn", "llm.mnn.weight", "config.json", "tokenizer.mtok"),
                minRamRequiredMb = 1200,
                recommendedRamMb = 2200,
            ),
            QWEN25_05B_STORY_MNN_ID to NlpModelDescriptor(
                id = QWEN25_05B_STORY_MNN_ID,
                displayName = "Qwen2.5-0.5B Story MNN INT4 (Legado Zh-Vi / En-Vi)",
                type = NlpModelType.GENERATIVE,
                requiredFiles = listOf("llm.mnn", "llm.mnn.weight", "config.json", "tokenizer.json"),
                minRamRequiredMb = 450,
                recommendedRamMb = 800,
            ),
            QWEN25_05B_ID to NlpModelDescriptor(
                id = QWEN25_05B_ID,
                displayName = "Qwen2.5-0.5B-Instruct ONNX",
                type = NlpModelType.GENERATIVE,
                requiredFiles = listOf("model.onnx", "tokenizer.json"),
                minRamRequiredMb = 4000,
                recommendedRamMb = 6000,
            ),
            RWKV6_04B_ID to NlpModelDescriptor(
                id = RWKV6_04B_ID,
                displayName = "RWKV-7 G1d Translate 0.4B Q8_0 (GGUF)",
                type = NlpModelType.GENERATIVE,
                requiredFiles = listOf("model.gguf"),
                minRamRequiredMb = 2000,
                recommendedRamMb = 4000,
            ),
            AQUILA_135M_ID to NlpModelDescriptor(
                id = AQUILA_135M_ID,
                displayName = "Aquila-135M-Vi ONNX",
                type = NlpModelType.GENERATIVE,
                requiredFiles = listOf("model.onnx", "tokenizer.json"),
                minRamRequiredMb = 1500,
                recommendedRamMb = 2000,
            ),
        )

        fun requiredFilesFor(modelId: String): List<String> =
            ALL_DESCRIPTORS[modelId]?.requiredFiles ?: listOf("model.onnx")
    }
}
