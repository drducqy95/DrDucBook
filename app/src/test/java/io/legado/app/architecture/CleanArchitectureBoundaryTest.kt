package io.legado.app.architecture

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Automated ratchet preventing architectural and R8/Compose regressions (P205 Phase 08).
 * Baselines reflect the verified state after P205; tighten ceilings downward as future refactors land.
 */
class CleanArchitectureBoundaryTest {

    private fun repoRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            if ((File(dir, "settings.gradle").isFile || File(dir, "settings.gradle.kts").isFile) &&
                File(dir, "app/src/main/java").isDirectory
            ) {
                return dir
            }
            dir = dir.parentFile
        }
        error("Could not locate repository root from user.dir=${System.getProperty("user.dir")}")
    }

    private fun kotlinFilesUnder(dir: File): List<File> {
        if (!dir.isDirectory) return emptyList()
        return dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
    }

    @Test
    fun domainAndDataUiImportRatchetDoesNotRegress() {
        val root = repoRoot()
        val appSrc = File(root, "app/src/main/java/io/legado/app")
        val uiRef = Regex("\\bio\\.legado\\.app\\.ui\\.")
        val androidUiImport = Regex("^import .*\\.(AppCompatActivity|Fragment|RecyclerView)\\b", RegexOption.MULTILINE)

        val domainToUi = kotlinFilesUnder(File(appSrc, "domain"))
            .sumOf { uiRef.findAll(it.readText()).count() }
        val dataToUi = kotlinFilesUnder(File(appSrc, "data"))
            .sumOf { uiRef.findAll(it.readText()).count() }
        val domainToAndroidUi = kotlinFilesUnder(File(appSrc, "domain"))
            .sumOf { androidUiImport.findAll(it.readText()).count() }

        assertTrue("domain -> ui references must be 0, found: $domainToUi", domainToUi == 0)
        assertTrue("data -> ui references must be 0, found: $dataToUi", dataToUi == 0)
        assertTrue("domain -> Android UI imports must stay 0, found: $domainToAndroidUi", domainToAndroidUi == 0)
    }

    @Test
    fun allExternalFunJniBridgesCarryKeepAnnotation() {
        val root = repoRoot()
        val roots = listOf(
            File(root, "app/src/main/java"),
            File(root, "modules/native-core/src/main/java"),
            File(root, "modules/vieneu-tts/src/main/java"),
        )
        val externalFunRegex = Regex("\\bexternal\\s+fun\\b")
        val missingKeep = roots.flatMap { kotlinFilesUnder(it) }
            .filter { file ->
                val text = file.readText()
                externalFunRegex.containsMatchIn(text) && !text.contains("@Keep")
            }
            .map { it.relativeTo(root).path }

        assertTrue("JNI files with external fun missing @Keep: $missingKeep", missingKeep.isEmpty())
    }

    @Test
    fun allComposeUiStateDataClassesAreAnnotatedStableOrImmutable() {
        val root = repoRoot()
        val uiDir = File(root, "app/src/main/java/io/legado/app/ui")
        val uiStateDecl = Regex("^\\s*(?:private |internal |public )?data class (\\w*UiState)\\b")
        val missing = mutableListOf<String>()

        kotlinFilesUnder(uiDir).forEach { file ->
            val lines = file.readLines()
            lines.forEachIndexed { index, line ->
                val match = uiStateDecl.find(line) ?: return@forEachIndexed
                val window = lines.subList(maxOf(0, index - 4), index).joinToString("\n")
                if (!window.contains("@Stable") && !window.contains("@Immutable")) {
                    missing += "${file.relativeTo(root).path}:${index + 1} (${match.groupValues[1]})"
                }
            }
        }

        assertTrue("UiState classes missing @Stable/@Immutable: $missing", missing.isEmpty())
    }

    @Test
    fun composeUiStateClassesUseImmutableCollections() {
        val root = repoRoot()
        val uiDir = File(root, "app/src/main/java/io/legado/app/ui")
        val uiStateDecl = Regex("^\\s*(?:private |internal |public )?data class (\\w*UiState)\\b")
        val rawColl = Regex("\\b(?:val|var)\\s+(\\w+)\\s*:\\s*((?:Mutable)?(?:List|Set|Map)\\s*<)")
        val violations = mutableListOf<String>()

        kotlinFilesUnder(uiDir).forEach { file ->
            val lines = file.readLines()
            lines.forEachIndexed { i, line ->
                val match = uiStateDecl.find(line) ?: return@forEachIndexed
                val clsName = match.groupValues[1]
                var depth = 0
                var started = false
                for (j in i until minOf(lines.size, i + 120)) {
                    val l = lines[j]
                    depth += l.count { it == '(' } - l.count { it == ')' }
                    if ('(' in l) started = true
                    rawColl.find(l)?.let { cm ->
                        violations += "${file.relativeTo(root).path}:${j + 1} ($clsName.${cm.groupValues[1]}: ${cm.groupValues[2].trim()})"
                    }
                    if (started && depth <= 0) break
                }
            }
        }

        assertTrue("UiState classes with raw List/Set/Map properties: $violations", violations.isEmpty())
    }
}
