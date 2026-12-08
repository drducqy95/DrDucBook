package io.legado.app.domain.model

data class ExternalTtsVoiceAsset(
    val id: String,
    val displayName: String,
    val fileName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sha256: String,
    val engine: String,
    val importSupported: Boolean,
    val releaseEligible: Boolean = true,
    val artifactId: String = id,
    val sourceFiles: List<ExternalAssetSourceFile> = emptyList(),
)

data class ExternalPackageAsset(
    val id: String,
    val displayName: String,
    val fileName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sha256: String,
    val category: String,
    val downloadable: Boolean = true,
    val downloadUnavailableReason: String? = null,
    val sourceFiles: List<ExternalAssetSourceFile> = emptyList(),
)

data class ExternalAssetSourceFile(
    val fileName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sha256: String,
)

object AssetDeliveryCatalog {
    const val hfRepository = "Drduc/Legadofork"
    const val hfRevision = "main"
    const val manifestVersion = "2026.07.31-p10t01"
    const val assetUriScheme = "drducbook-asset"

    fun downloadUri(assetId: String): String =
        "$assetUriScheme://download/$assetId"

    fun catalogUri(catalogId: String): String =
        "$assetUriScheme://catalog/$catalogId"
}

object ExternalAssetCatalog {
    const val hachimiOnnxAssetId = "translation-hachimi-onnx-arm64"
    const val hachimiQtOnnxAssetId = "translation-hachimi-qt-onnx"
    const val quickTranslationCleanAssetId = "translation-quick-clean"
    const val ttsValtecModelAssetId = "tts-valtec-vietnamese"
    const val ttsZeroTtsBaseAssetId = "tts-zerotts-base"
    const val ttsPiperVivosAssetId = "tts-piper-vivos"
    const val ttsPiper25hoursAssetId = "tts-piper-25hours"
    const val ttsVieNeuTurboAssetId = "tts-vieneu-v3-turbo-gguf"
    const val ttsPiperVoiceCatalogId = "tts-piper-voices"
    const val ttsVoiceCatalogId = "tts-voices"
    const val ggufCatalogId = "local-ai-hy-mt2"
    const val translationCatalogId = "translation-models"
    const val nlpCatalogId = "nlp-models"
    const val llmCatalogId = "llm-models"

    const val nlpMinirbtH288AssetId = "nlp-minirbt-h288-onnx"
    const val llmQwen2505bAssetId = "llm-qwen25-05b-onnx"
    const val llmQwen2505bStoryMnnAssetId = "llm-qwen25-05b-story-mnn"
    const val llmSpark17bStoryMnnAssetId = "llm-spark-1.7b-story-mnn"
    const val llmRwkv604bAssetId = "llm-rwkv6-04b-onnx"

    val hachimiOnnxZipUrl = AssetDeliveryCatalog.downloadUri(hachimiOnnxAssetId)
    val hachimiQtOnnxZipUrl = AssetDeliveryCatalog.downloadUri(hachimiQtOnnxAssetId)
    val quickTranslationCleanZipUrl = AssetDeliveryCatalog.downloadUri(quickTranslationCleanAssetId)
    val ttsPiperVoiceFolderUrl = AssetDeliveryCatalog.catalogUri(ttsPiperVoiceCatalogId)
    val ttsVoiceFolderUrl = AssetDeliveryCatalog.catalogUri(ttsVoiceCatalogId)
    val ttsValtecModelZipUrl = AssetDeliveryCatalog.downloadUri(ttsValtecModelAssetId)
    val ttsZeroTtsBaseZipUrl = AssetDeliveryCatalog.downloadUri(ttsZeroTtsBaseAssetId)
    val ttsPiperVivosZipUrl = AssetDeliveryCatalog.downloadUri(ttsPiperVivosAssetId)
    val ttsPiper25hoursZipUrl = AssetDeliveryCatalog.downloadUri(ttsPiper25hoursAssetId)
    val ggufFolderUrl = AssetDeliveryCatalog.catalogUri(ggufCatalogId)
    val translationFolderUrl = AssetDeliveryCatalog.catalogUri(translationCatalogId)
    val nlpFolderUrl = AssetDeliveryCatalog.catalogUri(nlpCatalogId)
    val llmFolderUrl = AssetDeliveryCatalog.catalogUri(llmCatalogId)

    val nlpMinirbtH288ZipUrl = AssetDeliveryCatalog.downloadUri(nlpMinirbtH288AssetId)
    val llmQwen2505bZipUrl = AssetDeliveryCatalog.downloadUri(llmQwen2505bAssetId)
    val llmQwen2505bStoryMnnZipUrl = AssetDeliveryCatalog.downloadUri(llmQwen2505bStoryMnnAssetId)
    val llmSpark17bStoryMnnZipUrl = AssetDeliveryCatalog.downloadUri(llmSpark17bStoryMnnAssetId)
    val llmRwkv604bZipUrl = AssetDeliveryCatalog.downloadUri(llmRwkv604bAssetId)

    val translationAssets: List<ExternalPackageAsset> = listOf(
        ExternalPackageAsset(
            id = hachimiOnnxAssetId,
            displayName = "HachimiMT zh-vi ONNX arm64",
            fileName = "legado-hachimi-onnx-arm64-20260721.zip",
            downloadUrl = hachimiOnnxZipUrl,
            sizeBytes = 58_266_032L,
            sha256 = "8429161d6e3fdd504dedaf69054b2ab7b672c948948a38322b701900d10cf3db",
            category = "translation",
        ),
        ExternalPackageAsset(
            id = hachimiQtOnnxAssetId,
            displayName = "HachimiMT-60-QT zh-vi ONNX (QT/Hán Việt)",
            fileName = "hachimi-mt60-qt-zh-vi-onnx.zip",
            downloadUrl = hachimiQtOnnxZipUrl,
            sizeBytes = 176_484_951L,
            sha256 = "0826c36e241e6338a8e43f6d9a99ff06285834a19d8f29dcfc4e434232c08294",
            category = "translation",
        ),
        ExternalPackageAsset(
            id = quickTranslationCleanAssetId,
            displayName = "Quick Translation clean pack",
            fileName = "legado-qt-clean-20260721.zip",
            downloadUrl = quickTranslationCleanZipUrl,
            sizeBytes = 575_677L,
            sha256 = "e5223206d5d119916620c1101208aa1d7c10d1df26ea2e996d89c441e18591ca",
            category = "translation",
        ),
    )

    val nlpAssets: List<ExternalPackageAsset> = listOf(
        ExternalPackageAsset(
            id = nlpMinirbtH288AssetId,
            displayName = "DrDucBook MiniRBT-h288 NER ONNX INT8 (Multi-Genre Entity Extractor)",
            fileName = "legado-nlp-minirbt-h288-onnx.zip",
            downloadUrl = nlpMinirbtH288ZipUrl,
            sizeBytes = 9_750_355L,
            sha256 = "fcd30acca27aec94275c186ec4eedbb25ceb05aaef8571f7f11671a96313f7f8",
            category = "nlp",
            sourceFiles = listOf(
                ExternalAssetSourceFile(
                    fileName = "model_int8.onnx",
                    downloadUrl = "https://huggingface.co/Drduc/Legadofork/resolve/main/nlp/drduc_minirbt_ner_int8.onnx",
                    sizeBytes = 12_465_053L,
                    sha256 = "5998a641db572d0a2ad0e0fcc930111b10551525053fb7aa22b791d783e5980e",
                ),
                ExternalAssetSourceFile(
                    fileName = "vocab.txt",
                    downloadUrl = "https://huggingface.co/Drduc/Legadofork/resolve/main/nlp/vocab.txt",
                    sizeBytes = 109_540L,
                    sha256 = "45bbac6b341c319adc98a532532882e91a9cefc0329aa57bac9ae761c27b291c",
                ),
            ),
        ),
    )

    val llmAssets: List<ExternalPackageAsset> = listOf(
        ExternalPackageAsset(
            id = llmSpark17bStoryMnnAssetId,
            displayName = "Spark-X2.6-1.7B Story MNN INT4 (P191 OpenCL Accelerated Mobile Translation)",
            fileName = "spark-1.7b-story-mnn-int4.zip",
            downloadUrl = llmSpark17bStoryMnnZipUrl,
            sizeBytes = 900_891_772L,
            sha256 = "5a8bf449ec301147e6626c7d11e6efaa52e336cfa3636c52cdb8c25f9c17cfa4",
            category = "llm",
            sourceFiles = listOf(
                ExternalAssetSourceFile(
                    fileName = "llm.mnn",
                    downloadUrl = "",
                    sizeBytes = 5_600_312L,
                    sha256 = "",
                ),
                ExternalAssetSourceFile(
                    fileName = "llm.mnn.weight",
                    downloadUrl = "",
                    sizeBytes = 1_027_576_666L,
                    sha256 = "",
                ),
                ExternalAssetSourceFile(
                    fileName = "config.json",
                    downloadUrl = "",
                    sizeBytes = 642L,
                    sha256 = "",
                ),
                ExternalAssetSourceFile(
                    fileName = "tokenizer.mtok",
                    downloadUrl = "",
                    sizeBytes = 3_666_869L,
                    sha256 = "",
                ),
            ),
        ),
        ExternalPackageAsset(
            id = llmQwen2505bStoryMnnAssetId,
            displayName = "Qwen2.5-0.5B Story MNN INT4 (P188 Dual-Direction Zh-Vi and En-Vi)",
            fileName = "qwen2.5-0.5b-story-mnn-v1.zip",
            downloadUrl = llmQwen2505bStoryMnnZipUrl,
            sizeBytes = 261_359_999L,
            sha256 = "c43525def45993a06240cb53905d023a8587f474958ebac5dc0a8a2403bea502",
            category = "llm",
            sourceFiles = listOf(
                ExternalAssetSourceFile(
                    fileName = "llm.mnn",
                    downloadUrl = "",
                    sizeBytes = 678_400L,
                    sha256 = "",
                ),
                ExternalAssetSourceFile(
                    fileName = "llm.mnn.weight",
                    downloadUrl = "",
                    sizeBytes = 278_321_152L,
                    sha256 = "",
                ),
                ExternalAssetSourceFile(
                    fileName = "config.json",
                    downloadUrl = "",
                    sizeBytes = 1_283L,
                    sha256 = "",
                ),
                ExternalAssetSourceFile(
                    fileName = "tokenizer.json",
                    downloadUrl = "",
                    sizeBytes = 11_421_892L,
                    sha256 = "",
                ),
            ),
        ),
        ExternalPackageAsset(
            id = llmQwen2505bAssetId,
            displayName = "Qwen2.5-0.5B-Instruct ONNX INT4 (Timeline, World & NMT)",
            fileName = "legado-llm-qwen25-05b-onnx.zip",
            downloadUrl = llmQwen2505bZipUrl,
            sizeBytes = 793_188_683L,
            sha256 = "",
            category = "llm",
            sourceFiles = listOf(
                ExternalAssetSourceFile(
                    fileName = "model_int4.onnx",
                    downloadUrl = "https://huggingface.co/onnx-community/Qwen2.5-0.5B-Instruct-ONNX/resolve/aaabb83c90b732de9a0b4408002d099d92969cd1/onnx/model_q4.onnx",
                    sizeBytes = 786_156_820L,
                    sha256 = "02dac8a9a02d49b97c81cc12e90c27e56efae218bfa01513a21fa892a2bdefd3",
                ),
                ExternalAssetSourceFile(
                    fileName = "tokenizer.json",
                    downloadUrl = "https://huggingface.co/onnx-community/Qwen2.5-0.5B-Instruct-ONNX/resolve/aaabb83c90b732de9a0b4408002d099d92969cd1/tokenizer.json",
                    sizeBytes = 7_031_863L,
                    sha256 = "29503e9663ee5b7f65e04bb44f7225f2607fcd7995d7803632f42156db47ecfe",
                ),
            ),
        ),
        ExternalPackageAsset(
            id = llmRwkv604bAssetId,
            displayName = "RWKV-7 G1d Translate 0.4B Q8_0 (GGUF, mobile CPU)",
            fileName = "legado-llm-rwkv7-g1d-04b-q8_0.zip",
            downloadUrl = llmRwkv604bZipUrl,
            sizeBytes = 501_498_208L,
            sha256 = "",
            category = "llm",
            sourceFiles = listOf(
                ExternalAssetSourceFile(
                    fileName = "model.gguf",
                    downloadUrl = "https://huggingface.co/mollysama/rwkv-mobile-models/resolve/e042fb85e997e47fd4c403985d180ae3a8401316/gguf/RWKV_v7_G1d_0.4B_Translate_ctx4096_20260607-Q8_0.gguf",
                    sizeBytes = 501_498_208L,
                    sha256 = "f0f1c64455d075236df309457e4730fe763489e5fc8c038ce3f29d9963dec96b",
                ),
            ),
        ),
    )

    val ttsImportableModels: List<ExternalTtsVoiceAsset> = listOf(
        ExternalTtsVoiceAsset(
            id = ttsVieNeuTurboAssetId,
            displayName = "VieNeu-TTS v3 Turbo Q8 GGUF (Tiếng Việt/Anh)",
            fileName = "vieneu-tts-v3-turbo-package",
            downloadUrl = AssetDeliveryCatalog.downloadUri(ttsVieNeuTurboAssetId),
            sizeBytes = 233_502_094L,
            sha256 = "",
            engine = "audio.cpp GGUF + SEA-G2P",
            importSupported = true,
            sourceFiles = listOf(
                ExternalAssetSourceFile(
                    fileName = "model.gguf",
                    downloadUrl = "https://huggingface.co/phuocnguyen90/VieNeu-TTS-v3-Turbo-GGUF/resolve/dedc3ddd2d6ce768fffdfe7237eeefdd1698a1a6/model.gguf",
                    sizeBytes = 170_482_368L,
                    sha256 = "40aa7282ab00e0e7911e00ca49268c674318ec8ce20947c85516c483ec3a8bb7",
                ),
                ExternalAssetSourceFile(
                    fileName = "config.json",
                    downloadUrl = "https://huggingface.co/phuocnguyen90/VieNeu-TTS-v3-Turbo-GGUF/resolve/dedc3ddd2d6ce768fffdfe7237eeefdd1698a1a6/config.json",
                    sizeBytes = 2_152L,
                    sha256 = "a9f8d9c4b4736448ab355d1a98cfe48f5e39aecf2916c37b0806c228612e9a2d",
                ),
                ExternalAssetSourceFile(
                    fileName = "tokenizer.json",
                    downloadUrl = "https://huggingface.co/phuocnguyen90/VieNeu-TTS-v3-Turbo-GGUF/resolve/dedc3ddd2d6ce768fffdfe7237eeefdd1698a1a6/tokenizer.json",
                    sizeBytes = 22_320L,
                    sha256 = "6cc6bcbe380b8c37bd9f2514e37c5dfa3e00e122c6e3125dae5c4afe48e39158",
                ),
                ExternalAssetSourceFile(
                    fileName = "tokenizer_config.json",
                    downloadUrl = "https://huggingface.co/phuocnguyen90/VieNeu-TTS-v3-Turbo-GGUF/resolve/dedc3ddd2d6ce768fffdfe7237eeefdd1698a1a6/tokenizer_config.json",
                    sizeBytes = 8_617L,
                    sha256 = "92275a9c86820184aef42a27439b1aab4605d96a694a1cc6e23970c6152c3fa6",
                ),
                ExternalAssetSourceFile(
                    fileName = "special_tokens_map.json",
                    downloadUrl = "https://huggingface.co/phuocnguyen90/VieNeu-TTS-v3-Turbo-GGUF/resolve/dedc3ddd2d6ce768fffdfe7237eeefdd1698a1a6/special_tokens_map.json",
                    sizeBytes = 1_108L,
                    sha256 = "e7ad7c838b1e3c669a85e7caf940c01267e4d2448c99a14228e6d1708d7e99e6",
                ),
                ExternalAssetSourceFile(
                    fileName = "speech_tokenizer/config.json",
                    downloadUrl = "https://huggingface.co/phuocnguyen90/VieNeu-TTS-v3-Turbo-GGUF/resolve/dedc3ddd2d6ce768fffdfe7237eeefdd1698a1a6/speech_tokenizer/config.json",
                    sizeBytes = 7_385L,
                    sha256 = "b38892f8ba00efc18af2ad9eca999c7603f871548c2e7f99258cb1cefc70ee06",
                ),
ExternalAssetSourceFile(
                    fileName = "voices/0/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/minh_quan_pro/ref_codes.txt",
                    sizeBytes = 4348L,
                    sha256 = "3e4e64aaaf657e68e906e16fdb7955e596f5b4ff94ef77dbd2313469312e5b2d",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/0/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/minh_quan_pro/speaker.emb.txt",
                    sizeBytes = 2206L,
                    sha256 = "f7bdb7235f5e3c14f9a45e60da8700df9b05eb6f880adf1cc143458c3c12b281",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/1/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/truc_ly/ref_codes.txt",
                    sizeBytes = 3737L,
                    sha256 = "8d4fc8795ae19bf23f86fa2ed26843ebb0d6ec14a6a4488a821d951766ee74e5",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/1/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/truc_ly/speaker.emb.txt",
                    sizeBytes = 2211L,
                    sha256 = "eb918bb627224ae35385cd129324c2e3bd393dfea9ffe0cf732bf5b8667bd433",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/2/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/quynh_anh/ref_codes.txt",
                    sizeBytes = 4460L,
                    sha256 = "363b2eee93aeca4f789e1ce63ad904d7e0bef88bb20c830dd2e559ea3fe0054a",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/2/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/quynh_anh/speaker.emb.txt",
                    sizeBytes = 2211L,
                    sha256 = "ab66bc624b0ffaa735c8ece1aa71b12f18b48bddc2e7cd27ba9eec3d85c2bce9",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/3/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/my_duyen/ref_codes.txt",
                    sizeBytes = 4729L,
                    sha256 = "2e60ac6335aebc9f948cbf8b905d9625f5ef9a268b45be41e8cb47e887d781a5",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/3/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/my_duyen/speaker.emb.txt",
                    sizeBytes = 2215L,
                    sha256 = "a4d6fb831600f6f819fb92e138000d59335bac644662747487a0e36811388a40",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/4/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/duc_tri/ref_codes.txt",
                    sizeBytes = 4864L,
                    sha256 = "a7ca96c6852e5c54189e35712bef8874e6fa7db9ef40d2b35415e37a96ed1627",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/4/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/duc_tri/speaker.emb.txt",
                    sizeBytes = 2204L,
                    sha256 = "ae7ac1ce851c516ab7cbf1b2dcf6d1f217d845ad8d89e67f6884c8f4ae2b2ece",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/5/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/kim_thanh/ref_codes.txt",
                    sizeBytes = 4587L,
                    sha256 = "f8eaa7d25a67a804639d679e84d704474e6cd56128f35c542c17f9c44a58cc95",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/5/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/kim_thanh/speaker.emb.txt",
                    sizeBytes = 2209L,
                    sha256 = "88fcba766014f1fccdc1fdd70410dafc39a873efdbb489fe31838e2f605598ff",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/6/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/thuy_dung/ref_codes.txt",
                    sizeBytes = 3460L,
                    sha256 = "794a29bd068791315eb5855422135ed5e35fbe6c57f6fe257142b42633cb15aa",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/6/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/thuy_dung/speaker.emb.txt",
                    sizeBytes = 2206L,
                    sha256 = "9bbb198a7eb0166913d0c3369729dc440ca010e118590fce01640ff3b70bb3ee",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/7/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/mai_anh/ref_codes.txt",
                    sizeBytes = 4635L,
                    sha256 = "3821233d371217dbde7953d0a477bce826c2a536e69a4b64059a54b0fb5f3ab9",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/7/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/mai_anh/speaker.emb.txt",
                    sizeBytes = 2212L,
                    sha256 = "675f85a6cbd97efdf8fdc14cd42b81b519781926885a98e8e9eb8d5343488781",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/8/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/anh_khoi/ref_codes.txt",
                    sizeBytes = 3373L,
                    sha256 = "d5f29595ee58520b3b2ed500326ad7c4a1c673a9ec6a40e2c6a51bce2e94f08a",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/8/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/anh_khoi/speaker.emb.txt",
                    sizeBytes = 2211L,
                    sha256 = "37712a86e25ba1301051a23cdf8eab06097b549c3005d8d4bc9a7702202bb55c",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/9/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/thien_tam_duc/ref_codes.txt",
                    sizeBytes = 6224L,
                    sha256 = "3ecf6314ae2c75df07d69f0e3fa390620c6302caf4253dd38ac678bd063d5979",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/9/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/thien_tam_duc/speaker.emb.txt",
                    sizeBytes = 2215L,
                    sha256 = "75eb3563bb0bd59ba867c81bfa4bd2ee1ceaa6ea562c9294e234f51e8a977b4e",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/10/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/ngoc_huyen/ref_codes.txt",
                    sizeBytes = 4019L,
                    sha256 = "6798a6cb4ec607d1403ae249a711bda931eb8d3049bdec26f8a758be42a574e4",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/10/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/ngoc_huyen/speaker.emb.txt",
                    sizeBytes = 2218L,
                    sha256 = "648be3a2c36191cf35c0234d7c2089aa64cdd2ff4714e5774f1d92b2399b5a9d",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/11/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/quang_son/ref_codes.txt",
                    sizeBytes = 2738L,
                    sha256 = "52b29d11b493dedf4502d3754b004bdda247e00e91997f24929d6609d3b2fece",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/11/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/quang_son/speaker.emb.txt",
                    sizeBytes = 2217L,
                    sha256 = "e7b702c59974a5eae4a438ea03feedf5bb184b27f5b25b7e853f645cd127e28c",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/12/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/ngoc_tran/ref_codes.txt",
                    sizeBytes = 2869L,
                    sha256 = "ec7356e9a9ec8976fe1b622acc596d07754a01e95a41f94ef7a3554432d7dd29",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/12/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/ngoc_tran/speaker.emb.txt",
                    sizeBytes = 2204L,
                    sha256 = "eb3c7956ffc73c9b9f67e507aedf35fd9562d7b8d0ba8caa347367139f06ff9c",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/13/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/thai_son/ref_codes.txt",
                    sizeBytes = 3117L,
                    sha256 = "63aa0153fe57ce4e18500cef90fbb0dd80d74dd478627bde4294b4d91b31f94d",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/13/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/thai_son/speaker.emb.txt",
                    sizeBytes = 2209L,
                    sha256 = "3349e8a1bda30f29ffbb7cb8f7c08c8408778e1739c9a0f3fc9bac4acf30e748",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/14/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/thanh_binh/ref_codes.txt",
                    sizeBytes = 2655L,
                    sha256 = "b43c63e1c703718dc62477fb32b752e0748e272d725dc3997855a864fd107f25",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/14/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/thanh_binh/speaker.emb.txt",
                    sizeBytes = 2226L,
                    sha256 = "df8e0cdc1b6b438ea97771d79893a486ca80c01ea7fb1416610f8d16003e021d",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/15/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/ngoc_linh/ref_codes.txt",
                    sizeBytes = 3705L,
                    sha256 = "14b7a39788e6c06196ff272123713f4d7a4684dd9439f609036481e1fd41acff",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/15/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/ngoc_linh/speaker.emb.txt",
                    sizeBytes = 2207L,
                    sha256 = "05615861f5f2a2486f27f5a496a411b70c237b67f60b3641051e0763057cc34e",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/16/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/thuc_doan/ref_codes.txt",
                    sizeBytes = 2499L,
                    sha256 = "9d084951e34f7c2d3cf7c6bb0f2fbcdc6e61e1e369bb0dfed1c2874077ca6bad",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/16/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/thuc_doan/speaker.emb.txt",
                    sizeBytes = 2205L,
                    sha256 = "aae1818cda77c25d6ccd39c64387695b895fa5e85c7b279205fea744fb95a400",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/17/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/minh_triet/ref_codes.txt",
                    sizeBytes = 3559L,
                    sha256 = "301649bbc47e2276392091055b42967928541453550013d4ada494284797c617",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/17/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/minh_triet/speaker.emb.txt",
                    sizeBytes = 2209L,
                    sha256 = "b9a5fbefa992a012f3fc8d898aebda5248aef9cd7984d1a28bd0cf273a882537",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/18/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/minh_duc/ref_codes.txt",
                    sizeBytes = 3191L,
                    sha256 = "2c1fec0bc3d151a71335b2ea465b2c57e0a902eabf2456456337f3fd596f9fa2",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/18/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/minh_duc/speaker.emb.txt",
                    sizeBytes = 2214L,
                    sha256 = "308923f826c1471cc3a8118968c520c5813ed5c9ef3401659a5d9d03e5335b4b",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/19/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/pham_tuyen/ref_codes.txt",
                    sizeBytes = 3957L,
                    sha256 = "e08e6ade6d79f14f365b9d6b0f5e976e4c1eda0327b51e77c11423f250788865",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/19/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/pham_tuyen/speaker.emb.txt",
                    sizeBytes = 2215L,
                    sha256 = "ab1d8fb2de077d233327df815458c535e884408de13ad83ef0a5f860a6ba0b14",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/20/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/doan_trang/ref_codes.txt",
                    sizeBytes = 3647L,
                    sha256 = "001ca36e9d4b8aa73c81e7f8a5e0f88750d2684e861035af8a0fe743e9abaeaa",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/20/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/doan_trang/speaker.emb.txt",
                    sizeBytes = 2209L,
                    sha256 = "4307777ca15abfaa8954dc20a5a3320dbac314644b3c73a528721c0feca0d8b6",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/21/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/xuan_vinh/ref_codes.txt",
                    sizeBytes = 763L,
                    sha256 = "0ac59a700170192d25caca083464d408efac0090febdf0ef81dffe9f1ef3d052",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/21/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/xuan_vinh/speaker.emb.txt",
                    sizeBytes = 2221L,
                    sha256 = "6894bdd8957297c9069e9ae1a0473518af20c91f4ea37d072332c62415e668bb",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/22/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/manh_dung/ref_codes.txt",
                    sizeBytes = 3635L,
                    sha256 = "5fd0ea71fe3ac0d1eff233324f603be920f50e88bcb9240e48c3040b8ed03b9a",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/22/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/manh_dung/speaker.emb.txt",
                    sizeBytes = 2216L,
                    sha256 = "6f80acfe4fff4eb53e5ce3a1f58f2d39303669250d1a8d621019d88679bec357",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/23/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/adam/ref_codes.txt",
                    sizeBytes = 2426L,
                    sha256 = "fcbdcd6208768abfe843dd2be76ddaab41439319063c57a7f7337e7f1bf0ae31",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/23/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/adam/speaker.emb.txt",
                    sizeBytes = 2232L,
                    sha256 = "c5c036de55f8b3d85e457cded1194a4a34b1fe3cb58ffefd7a068588ddac359c",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/24/ref_codes.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/adam_bua/ref_codes.txt",
                    sizeBytes = 5811L,
                    sha256 = "31689128ddb421780ee146e6c0df5e8d0b54e6b370042f721bb816ac1d55f1a2",
                ),
                ExternalAssetSourceFile(
                    fileName = "voices/24/speaker.emb.txt",
                    downloadUrl = "https://huggingface.co/pnnbao-ump/VieNeu-TTS-v3-Turbo/resolve/61b85e3d937fbbacb387714180e8182823512523/gguf/voices/adam_bua/speaker.emb.txt",
                    sizeBytes = 2214L,
                    sha256 = "857cc3c5efac88ccad9424c381749a89db1944f7825486779d51001671f2634f",
                ),
                ExternalAssetSourceFile(
                    fileName = "sea_g2p.bin",
                    downloadUrl = "https://github.com/pnnbao97/sea-g2p/releases/download/v0.10.0/sea_g2p.bin",
                    sizeBytes = 62_829_820L,
                    sha256 = "4346e690d0711ebc5231e7a42c5c88aaf6e40377e894b4617c018fd81c6f4096",
                ),
            ),
        ),
        ExternalTtsVoiceAsset(
            id = ttsValtecModelAssetId,
            displayName = "Valtec Vietnamese TTS",
            fileName = "legado-tts-valtec-vietnamese-20260721.zip",
            downloadUrl = ttsValtecModelZipUrl,
            sizeBytes = 159_792_388L,
            sha256 = "c7ae93f15ec2aa39b7e9f6e4ca520c9c86298b7183c5b8c99ea6eb768eeeb77e",
            engine = "Valtec VITS ONNX",
            importSupported = true,
        ),
        ExternalTtsVoiceAsset(
            id = ttsZeroTtsBaseAssetId,
            displayName = "ZeroTTS Vietnamese (Base + Mai Chi)",
            fileName = "legado-tts-zerotts-base.zip",
            downloadUrl = ttsZeroTtsBaseZipUrl,
            sizeBytes = 443_902_601L,
            sha256 = "57bbbbd098ac4a048d8d3b2264ebf31f785af17c66b2a2649aee830b38685cbd",
            engine = "ZeroTTS ONNX",
            importSupported = true,
        ),
        ExternalTtsVoiceAsset(
            id = ttsPiperVivosAssetId,
            displayName = "Piper Vivos Vietnamese (Nữ)",
            fileName = "legado-tts-piper-vivos.zip",
            downloadUrl = ttsPiperVivosZipUrl,
            sizeBytes = 27_795_005L,
            sha256 = "",
            engine = "Piper ONNX",
            importSupported = true,
            sourceFiles = listOf(
                ExternalAssetSourceFile(
                    fileName = "vi_VN-vivos-x_low.onnx",
                    downloadUrl = "https://huggingface.co/rhasspy/piper-voices/resolve/c10ece1aade47bb51c153c893d14e5bf8e5b7117/vi/vi_VN/vivos/x_low/vi_VN-vivos-x_low.onnx",
                    sizeBytes = 27_789_413L,
                    sha256 = "6ab13374eb0862021a545befe7727aef59e16117f1c075aa9e0362237ecc98ae",
                ),
                ExternalAssetSourceFile(
                    fileName = "vi_VN-vivos-x_low.onnx.json",
                    downloadUrl = "https://huggingface.co/rhasspy/piper-voices/resolve/c10ece1aade47bb51c153c893d14e5bf8e5b7117/vi/vi_VN/vivos/x_low/vi_VN-vivos-x_low.onnx.json",
                    sizeBytes = 5_592L,
                    sha256 = "9dc373d69b0e4f39d864cb8ac9fe42cee49817a0f02d831e57a9ce6e944e234a",
                ),
            ),
        ),
        ExternalTtsVoiceAsset(
            id = ttsPiper25hoursAssetId,
            displayName = "Piper 25hours Single Vietnamese (Nữ Tự Nhiên)",
            fileName = "legado-tts-piper-25hours.zip",
            downloadUrl = ttsPiper25hoursZipUrl,
            sizeBytes = 63_108_702L,
            sha256 = "",
            engine = "Piper ONNX",
            importSupported = true,
            sourceFiles = listOf(
                ExternalAssetSourceFile(
                    fileName = "vi_VN-25hours_single-low.onnx",
                    downloadUrl = "https://huggingface.co/rhasspy/piper-voices/resolve/c10ece1aade47bb51c153c893d14e5bf8e5b7117/vi/vi_VN/25hours_single/low/vi_VN-25hours_single-low.onnx",
                    sizeBytes = 63_104_526L,
                    sha256 = "266945c4a80cb3301450c8ba6fcf6ba3542c56cf952a08a8ff3d2d4ff0ab5609",
                ),
                ExternalAssetSourceFile(
                    fileName = "vi_VN-25hours_single-low.onnx.json",
                    downloadUrl = "https://huggingface.co/rhasspy/piper-voices/resolve/c10ece1aade47bb51c153c893d14e5bf8e5b7117/vi/vi_VN/25hours_single/low/vi_VN-25hours_single-low.onnx.json",
                    sizeBytes = 4_176L,
                    sha256 = "344b5849f5bc585031a63b9cc75f96e2c469f3d98879d8d3acbc2fce6d470064",
                ),
            ),
        ),
    )

    val ttsZeroTtsVoiceAssets: List<ExternalTtsVoiceAsset> = listOf(
        zeroTtsVoice("baotrang", "Bảo Trang (Nữ, tin tức)", "legado-tts-zerotts-baotrang.zip", 30_860L, "c6a03ce35d67abcfb073e2037352ff058dce1d8fc8618b4a29fe79dcacb18a25"),
        zeroTtsVoice("kimoanh", "Kim Oanh (Nữ, truyền cảm)", "legado-tts-zerotts-kimoanh.zip", 30_858L, "47481d6aeddc1ea352aacdc1830cd91a99014b016c39700e8298445706a38578"),
        zeroTtsVoice("giahuy", "Gia Huy (Nam, tâm tình)", "legado-tts-zerotts-giahuy.zip", 30_856L, "a7e1d6cc311a7941c0bd4762ec50032e76d82f78c5b646a861c442e95ce7851b"),
        zeroTtsVoice("huuduc", "Hữu Đức (Nam, điềm đạm)", "legado-tts-zerotts-huuduc.zip", 30_856L, "45bd920aee3f87c9ee7697b3f0653aa2ec304e90874d71374d20e551fdac8285"),
        zeroTtsVoice("quangminh", "Quang Minh (Nam, dứt khoát)", "legado-tts-zerotts-quangminh.zip", 30_862L, "d462265c312f917b4f160b885a8baf7aa51ea1c546f0dc1590e2578ccd031e62"),
        zeroTtsVoice("tiendat", "Tiến Đạt (Nam, sôi nổi)", "legado-tts-zerotts-tiendat.zip", 30_858L, "5aad2870e9c464a1ba18d32bddabd62635d204eb1e424da59f3e933fa6463302"),
        zeroTtsVoice("hamy", "Hà My (Nữ, biểu cảm)", "legado-tts-zerotts-hamy.zip", 30_852L, "eeb74773a977ff1aa36d226723a9090e389dfba0abddba293886f25eb21124c4"),
    )

    val ttsPiperVoiceAssets: List<ExternalTtsVoiceAsset> = listOf(
        piperVoice("adam1", "Piper TTS - Adam", "legado-tts-piper-adam1-20260721.zip", "1EUNrzzbTT0EFaFKRsDEf7gVhh_g-KU_X", 58_448_025L, "51e6cae08373ade2ef91a4bec82ae2bf111cb6c17647cc82b141bfeccbc8e659"),
        piperVoice("banmai", "Piper TTS - Ban Mai (Nữ)", "legado-tts-piper-banmai-20260721.zip", "1IOcdK07hiLvdAqohcdJZPFUgtPTjriQe", 58_430_260L, "410222473232bb8cde8303dfa17fc738660685f9b902892256b1c04f6d3e52e5"),
        piperVoice("calmwoman3688", "Piper TTS - Nữ Điềm Đạm", "legado-tts-piper-calmwoman3688-20260721.zip", "1kzx7vReciU1wBGdwmGXbtAeCnT75ea4a", 58_432_695L, "77ad227a798fbbb5969ea10db65f54f4add03f224b20a35ccec9d7f1dc837055"),
        piperVoice("chieuthanh", "Piper TTS - Chiêu Thành", "legado-tts-piper-chieuthanh-20260721.zip", "1fEBZGZ5mJ5xU3SK3Dt81f3eHvjEVbwIp", 58_440_934L, "1012a3acee36bada7ce6023eff85e8551325d7fafdef0964a70561b89cde5910"),
        piperVoice("deepman3909", "Piper TTS - Nam Trầm Ấm", "legado-tts-piper-deepman3909-20260721.zip", "1e9YBjIOApRTLH6qmsHSVIwMjeF_Nc7Kq", 58_444_508L, "f8c46a694ac57f2f04cae0ab6fa7af084617c1af3d6e2998accf3fcaa6522270"),
        piperVoice("duyoryx3175", "Piper TTS - Duy Oryx", "legado-tts-piper-duyoryx3175-20260721.zip", "1yB-rYtDCu3C_r4XZhhZ6nu-OK63h_r03", 58_444_175L, "bcf6394fbed721647703f99345b9ea937b468256a442cf7904be72bef73e2864"),
        piperVoice("lacphi", "Piper TTS - Lạc Phi", "legado-tts-piper-lacphi-20260721.zip", "1FkHNjy9WNy0333gsF8aenEZs1fweIaBQ", 58_429_963L, "f0ce5413241e8bb660c2581fa7a45a25c8f8766b63564467756b8a84358f5b13"),
        piperVoice("maiphuong", "Piper TTS - Mai Phương", "legado-tts-piper-maiphuong-20260721.zip", "13R6v31oZYRUQspGbbr_O0LhY5n8EbOTr", 58_432_249L, "16f4fa823ebd3d9d7fc0a916d58e4932d31b8e3209e584fa996b6b76ae7d79f2"),
        piperVoice("manhdung", "Piper TTS - Mạnh Dũng", "legado-tts-piper-manhdung-20260721.zip", "15KyPYDX9saCskFD8rMNCijm2HBOOj9PM", 58_443_193L, "834a7ac43a077fa779ff001276226da5a73495327a75a87f3a3621919e36cabe"),
        piperVoice("minhkhang", "Piper TTS - Minh Khang", "legado-tts-piper-minhkhang-20260721.zip", "1-MBhZcNaQC-lgxaJapCDHb9EDnYgruQ2", 58_446_255L, "1a0644260a248bd64261593b34d3a6484e1075357a74992233b4563706056f4c"),
        piperVoice("minhquang", "Piper TTS - Minh Quang", "legado-tts-piper-minhquang-20260721.zip", "13w8ZgR80Csb74p2Ie38vBSg7LglBPhmG", 58_442_099L, "7db7c95d19b8132f17e9e9402123215e6d69752af889481bc0ba1f177ebad998"),
        piperVoice("minhthu", "Piper TTS - Minh Thư", "legado-tts-piper-minhthu-20260721.zip", "1ZtmIW1ynYzhcYeBkHPcfUEm8S4Pv6z14", 58_430_939L, "282ad75f2e486965dca9f8e1069f344d65c86a34f948c289d3a22f9afbf23fce"),
        piperVoice("mytam2794", "Piper TTS - Mỹ Tâm", "legado-tts-piper-mytam2794-20260721.zip", "1XRz_M-txSI0RK2bImoWqjbitDiYY0rDX", 58_433_934L, "0abf27881ff2bdd4be0ef330618ee8aae376aa787fd9b393b920cab3754a6511"),
        piperVoice("ngochuyennew", "Piper TTS - Ngọc Huyền (Mới)", "legado-tts-piper-ngochuyennew-20260721.zip", "1xz32HNVd4cSa9xiLuOyT2Zak6nA1x6lk", 58_432_963L, "2e68c4f9a568dfaa6828a90d72f5b6ed8361a68df66408c20eb8e2fece467c01"),
        piperVoice("ngocngan3701", "Piper TTS - Ngọc Ngạn", "legado-tts-piper-ngocngan3701-20260721.zip", "1bqKdyNbJogj_rAHMnU62rL9sDlAblaoO", 58_445_159L, "a41984e207ace58f6230c1e4f113dcfee8a3717733fc71ebb2d6af88ef9b0595"),
        piperVoice("phuongtrang", "Piper TTS - Phương Trang", "legado-tts-piper-phuongtrang-20260721.zip", "1g6orO0a3uETPBsKnWNO2OivBEljVLOlm", 58_429_369L, "5694d62d2f285414933733c690174a9953e945a43c43c93aa25e2c82f50492ee"),
        piperVoice("taian4", "Piper TTS - Tài An", "legado-tts-piper-taian4-20260721.zip", "1PrWdw73lxONWl2xa9SxCR3lVYYvHGKFD", 58_443_311L, "675c1d067dfcca97c46a3e33dd48e94b84448a70f9ab02705ff931a4c2073c50"),
        piperVoice("thanhphuong2", "Piper TTS - Thanh Phương", "legado-tts-piper-thanhphuong2-20260721.zip", "1n4HOJBCfD-0FybdTzDKEqtKy2ZQ-XVv1", 58_433_972L, "dd1d2c8bd72906dc75a1dd2bbcf0e1dd6e77949e2a39ad5d0b9eaf6b9b8f05f3"),
        piperVoice("thientam", "Piper TTS - Thiện Tâm", "legado-tts-piper-thientam-20260721.zip", "17j05kTlf-EwL8TaEBeKAKM4a17RMVNFR", 58_433_428L, "0b0e1d03bdfc0d430335b15ae6363fce547c884fe66d85065a2bb7b3a227de27"),
        piperVoice("tranthanh3870", "Piper TTS - Trấn Thành", "legado-tts-piper-tranthanh3870-20260721.zip", "147pmcX81QhpItH5ihhoysPwatO_0ZDAQ", 58_446_645L, "32066dd276636d55a8ea61d46ffb14a89272eed1aef8150b6d5ab5da208e563d"),
        piperVoice("vietthao3886", "Piper TTS - Việt Thảo", "legado-tts-piper-vietthao3886-20260721.zip", "1bpSC3IpYhtPz2uoXqpjkDaQ2wuqlwX1y", 58_444_466L, "dd1704f69a86eaaf3c4ffe8b4b93df050536686f8f5f96184cf16e1b697a5216"),
        piperVoice("yannew", "Piper TTS - An Nhiên (Yan)", "legado-tts-piper-yannew-20260721.zip", "1QEVm7uncARhMkmrl3yMbVI-LaE2zVqyc", 58_447_476L, "f181534cc9549206a23f58b34f72e7a787bf7a23516903264195b24f5f142d7c"),
    )

    val releaseEligibleTtsVoiceCatalog: List<ExternalTtsVoiceAsset> =
        (ttsImportableModels + ttsPiperVoiceAssets + ttsZeroTtsVoiceAssets).filter { it.releaseEligible }

    val ttsVoiceCatalog: List<ExternalTtsVoiceAsset> =
        ttsImportableModels + ttsPiperVoiceAssets + ttsZeroTtsVoiceAssets

    val externalPackageAssets: List<ExternalPackageAsset> = translationAssets + nlpAssets + llmAssets

    private fun zeroTtsVoice(
        id: String,
        displayName: String,
        fileName: String,
        sizeBytes: Long = 31_000L,
        sha256: String = "",
    ): ExternalTtsVoiceAsset = ExternalTtsVoiceAsset(
        id = "tts-zerotts-$id",
        displayName = "ZeroTTS - $displayName",
        fileName = fileName,
        downloadUrl = AssetDeliveryCatalog.downloadUri("tts-zerotts-$id"),
        sizeBytes = sizeBytes,
        sha256 = sha256,
        engine = "ZeroTTS ONNX Voice Addon",
        importSupported = true,
        releaseEligible = true,
        artifactId = "tts-zerotts-$id",
    )

    private fun piperVoice(
        id: String,
        displayName: String,
        fileName: String,
        driveId: String,
        sizeBytes: Long,
        sha256: String,
        releaseEligible: Boolean = true,
    ): ExternalTtsVoiceAsset = ExternalTtsVoiceAsset(
        id = id,
        displayName = displayName,
        fileName = fileName,
        downloadUrl = AssetDeliveryCatalog.downloadUri("tts-piper-$id"),
        sizeBytes = sizeBytes,
        sha256 = sha256,
        engine = "Piper ONNX",
        importSupported = true,
        releaseEligible = releaseEligible,
        artifactId = "tts-piper-$id",
    )
}
