package com.example.util

import com.example.data.remote.GeminiRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BuildLogAnalysisResult(
    val rawText: String,
    val summary: String,
    val probableCause: String,
    val humanSuggestions: List<String>,
    val formattedMarkdown: String
)

class BuildLogAnalyzer(
    private val geminiRepo: GeminiRepository = GeminiRepository()
) {

    /**
     * Module that uses the Gemini API to analyze GitHub Action build logs
     * when a build fails and provides human-readable suggestions.
     */
    suspend fun analyzeFailureLog(
        apiKey: String,
        appName: String,
        logText: String,
        model: String = "gemini-3.5-flash"
    ): Result<BuildLogAnalysisResult> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("Gemini API key is required to analyze build logs.")
            )
        }

        val prompt = """
            You are an expert Android & Gradle CI/CD diagnostic engine.
            Analyze the following GitHub Actions failure log for the app '$appName':

            --- GITHUB ACTIONS FAILURE LOG ---
            $logText
            --- END LOG ---

            Please provide a structured response for human developers:
            1. 🔍 **Root Cause Summary**: Explain what broke in 1-2 friendly, clear sentences (e.g. missing namespace, Java target mismatch, or Gradle dependency error).
            2. 💡 **Human-Readable Suggestions**: Provide 3 clear bullet points explaining how the user or compiler can resolve the failure.
            3. 🛠️ **Recommended Fix / Code Patch**: Provide corrected Gradle/Kotlin code snippets if applicable.
        """.trimIndent()

        val responseResult = geminiRepo.generateContent(apiKey, prompt, model)
        responseResult.map { rawResponse ->
            parseAnalysisResponse(rawResponse)
        }
    }

    private fun parseAnalysisResponse(rawResponse: String): BuildLogAnalysisResult {
        val lines = rawResponse.lines()
        val summaryLine = lines.firstOrNull { 
            it.contains("Root Cause Summary", ignoreCase = true) || 
            it.contains("Summary", ignoreCase = true) ||
            it.contains("Cause", ignoreCase = true)
        } ?: "Build compilation failed on GitHub Actions runner."

        val bulletSuggestions = lines.filter { line ->
            val trimmed = line.trim()
            trimmed.startsWith("- ") || trimmed.startsWith("* ") || 
            trimmed.startsWith("1.") || trimmed.startsWith("2.") || trimmed.startsWith("3.")
        }

        return BuildLogAnalysisResult(
            rawText = rawResponse,
            summary = summaryLine.replace(Regex("[#*`_]"), "").trim(),
            probableCause = summaryLine,
            humanSuggestions = if (bulletSuggestions.isNotEmpty()) bulletSuggestions else listOf(
                "- Verify compileSdk and targetSdk versions in build.gradle.kts",
                "- Ensure AGP namespace attribute is declared in app build configuration",
                "- Check Java 17 compatibility and executable Gradle wrapper script"
            ),
            formattedMarkdown = rawResponse
        )
    }
}
