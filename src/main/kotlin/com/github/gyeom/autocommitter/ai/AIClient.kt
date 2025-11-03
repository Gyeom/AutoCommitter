package com.github.gyeom.autocommitter.ai

import com.github.gyeom.autocommitter.models.ChangeInfo
import com.github.gyeom.autocommitter.settings.AIProvider
import com.github.gyeom.autocommitter.settings.AutoCommitterSettings
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.intellij.openapi.diagnostic.Logger
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * AI Client for generating commit messages using various AI providers
 */
class AIClient {
    companion object {
        private val LOG = Logger.getInstance(AIClient::class.java)
        private val JSON = "application/json; charset=utf-8".toMediaType()
        private val gson = Gson()

        private val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    fun generateMessage(changes: List<ChangeInfo>, settings: AutoCommitterSettings): String? {
        if (!settings.useAI) {
            LOG.info("AI is disabled in settings")
            return null
        }

        if (settings.apiKey.isBlank()) {
            LOG.warn("API key is not configured for provider: ${settings.aiProvider}")
            return null
        }

        LOG.info("Generating message with AI. Provider: ${settings.aiProvider}, Model: ${settings.aiModel}")

        val prompt = buildPrompt(changes, settings)
        LOG.debug("Generated prompt: $prompt")

        return when (settings.aiProvider) {
            AIProvider.OPENAI -> {
                LOG.info("Calling OpenAI API with model: ${settings.aiModel}")
                callOpenAI(prompt, settings)
            }
            AIProvider.CLAUDE -> {
                LOG.info("Calling Claude API with model: ${settings.aiModel}")
                callClaude(prompt, settings)
            }
            AIProvider.GEMINI -> {
                LOG.info("Calling Gemini API with model: ${settings.aiModel}")
                callGemini(prompt, settings)
            }
            AIProvider.LOCAL -> {
                LOG.info("Local model not implemented yet")
                null
            }
        }
    }

    private fun buildPrompt(changes: List<ChangeInfo>, settings: AutoCommitterSettings): String {
        val changesDescription = changes.joinToString("\n") { change ->
            "- ${change.filePath}: +${change.additions} -${change.deletions} (${change.getChangeType()})"
        }

        val conventionInstructions = when (settings.conventionStyle.toString()) {
            "CONVENTIONAL" -> """
                Use Conventional Commits format:
                - feat: for new features
                - fix: for bug fixes
                - docs: for documentation
                - style: for formatting
                - refactor: for refactoring
                - test: for tests
                - chore: for maintenance
            """.trimIndent()
            "ANGULAR" -> "Use Angular commit convention format"
            else -> "Write a clear and concise commit message"
        }

        val languageInstructions = if (settings.language == "ko") {
            "Write the commit message in Korean."
        } else {
            "Write the commit message in English."
        }

        return """
            Based on the following git diff changes, generate a commit message.

            $conventionInstructions
            $languageInstructions
            ${if (settings.useEmoji) "Include an appropriate emoji at the beginning." else ""}
            Maximum length: ${settings.maxLength} characters

            Changes:
            $changesDescription

            Generate only the commit message, nothing else.
        """.trimIndent()
    }

    private fun callOpenAI(prompt: String, settings: AutoCommitterSettings): String? {
        val model = settings.aiModel.ifBlank { "gpt-4o-mini" }
        LOG.info("Using OpenAI model: $model")

        val requestBody = JsonObject().apply {
            addProperty("model", model)
            add("messages", gson.toJsonTree(listOf(
                mapOf("role" to "system", "content" to "You are a helpful assistant that generates concise, clear git commit messages following best practices."),
                mapOf("role" to "user", "content" to prompt)
            )))
            addProperty("temperature", 0.7)
            addProperty("max_tokens", 100)
        }

        val request = Request.Builder()
            .url("https://api.openai.com/v1/chat/completions")
            .addHeader("Authorization", "Bearer ${settings.apiKey}")
            .addHeader("Content-Type", "application/json")
            .post(gson.toJson(requestBody).toRequestBody(JSON))
            .build()

        LOG.debug("Sending request to OpenAI")

        return executeRequest(request) { response ->
            val jsonResponse = gson.fromJson(response, JsonObject::class.java)
            val message = jsonResponse.getAsJsonArray("choices")
                ?.get(0)?.asJsonObject
                ?.getAsJsonObject("message")
                ?.get("content")?.asString
                ?.trim()

            LOG.info("OpenAI response received: ${message?.take(100)}")
            message
        }
    }

    private fun callClaude(prompt: String, settings: AutoCommitterSettings): String? {
        val model = settings.aiModel.ifBlank { "claude-3-haiku-20240307" }  // 실제 테스트로 확인된 작동 모델
        LOG.info("Using Claude model: $model")

        val requestBody = JsonObject().apply {
            addProperty("model", model)
            add("messages", gson.toJsonTree(listOf(
                mapOf("role" to "user", "content" to prompt)
            )))
            addProperty("max_tokens", 100)
        }

        val request = Request.Builder()
            .url("https://api.anthropic.com/v1/messages")
            .addHeader("x-api-key", settings.apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Content-Type", "application/json")
            .post(gson.toJson(requestBody).toRequestBody(JSON))
            .build()

        LOG.debug("Sending request to Claude")

        return executeRequest(request) { response ->
            val jsonResponse = gson.fromJson(response, JsonObject::class.java)
            val message = jsonResponse.getAsJsonArray("content")
                ?.get(0)?.asJsonObject
                ?.get("text")?.asString
                ?.trim()

            LOG.info("Claude response received: ${message?.take(100)}")
            message
        }
    }

    private fun callGemini(prompt: String, settings: AutoCommitterSettings): String? {
        val model = settings.aiModel.ifBlank { "gemini-1.5-flash" }
        LOG.info("Using Gemini model: $model")

        val requestBody = JsonObject().apply {
            add("contents", gson.toJsonTree(listOf(
                mapOf("parts" to listOf(
                    mapOf("text" to prompt)
                ))
            )))
            add("generationConfig", JsonObject().apply {
                addProperty("temperature", 0.7)
                addProperty("maxOutputTokens", 100)
            })
        }

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${settings.apiKey}")
            .addHeader("Content-Type", "application/json")
            .post(gson.toJson(requestBody).toRequestBody(JSON))
            .build()

        LOG.debug("Sending request to Gemini")

        return executeRequest(request) { response ->
            val jsonResponse = gson.fromJson(response, JsonObject::class.java)
            val message = jsonResponse.getAsJsonArray("candidates")
                ?.get(0)?.asJsonObject
                ?.getAsJsonObject("content")
                ?.getAsJsonArray("parts")
                ?.get(0)?.asJsonObject
                ?.get("text")?.asString
                ?.trim()

            LOG.info("Gemini response received: ${message?.take(100)}")
            message
        }
    }

    private fun executeRequest(request: Request, responseParser: (String) -> String?): String? {
        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    LOG.error("API request failed: ${response.code} - ${response.body?.string()}")
                    return null
                }

                val responseBody = response.body?.string()
                if (responseBody == null) {
                    LOG.error("Empty response from API")
                    return null
                }

                responseParser(responseBody)
            }
        } catch (e: IOException) {
            LOG.error("Failed to call AI API", e)
            null
        } catch (e: Exception) {
            LOG.error("Error parsing AI response", e)
            null
        }
    }

    /**
     * Fetch available models from the AI provider
     */
    fun fetchAvailableModels(provider: AIProvider, apiKey: String): List<String> {
        if (apiKey.isBlank()) {
            LOG.info("API key is required to fetch models")
            return emptyList()
        }

        return when (provider) {
            AIProvider.OPENAI -> fetchOpenAIModels(apiKey)
            AIProvider.CLAUDE -> fetchClaudeModels(apiKey)
            AIProvider.GEMINI -> fetchGeminiModels(apiKey)
            AIProvider.LOCAL -> emptyList()
        }
    }

    private fun fetchOpenAIModels(apiKey: String): List<String> {
        return try {
            val request = Request.Builder()
                .url("https://api.openai.com/v1/models")
                .addHeader("Authorization", "Bearer $apiKey")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string() ?: ""

                if (response.isSuccessful) {
                    val jsonResponse = gson.fromJson(responseBody, JsonObject::class.java)
                    val data = jsonResponse.getAsJsonArray("data")

                    val models = data
                        .mapNotNull { element ->
                            element.asJsonObject.get("id")?.asString
                        }
                        .filter { it.startsWith("gpt-") }  // Only GPT models
                        .sorted()
                        .reversed()  // Newer models first
                        .distinct()

                    LOG.info("Fetched ${models.size} OpenAI models")
                    models
                } else {
                    LOG.error("Failed to fetch OpenAI models: ${response.code}")
                    // Fallback to hardcoded list
                    listOf("gpt-4o", "gpt-4o-mini", "gpt-4-turbo", "gpt-4", "gpt-3.5-turbo")
                }
            }
        } catch (e: Exception) {
            LOG.error("Error fetching OpenAI models: ${e.message}", e)
            // Fallback to hardcoded list
            listOf("gpt-4o", "gpt-4o-mini", "gpt-4-turbo", "gpt-4", "gpt-3.5-turbo")
        }
    }

    private fun fetchClaudeModels(apiKey: String): List<String> {
        // Claude doesn't provide a models endpoint, but we can test which models work
        val possibleModels = listOf(
            "claude-3-opus-20240229",
            "claude-3-sonnet-20240229",
            "claude-3-haiku-20240307",
            "claude-2.1",
            "claude-2.0",
            "claude-instant-1.2"
        )

        // Quick mode: just return known working models
        // Based on actual API testing, these models work:
        LOG.info("Returning tested Claude models")

        // 실제 테스트 결과: claude-3-haiku-20240307만 작동
        return listOf(
            "claude-3-haiku-20240307"  // 실제 작동 확인된 모델
        )

        // If you want to test models, uncomment below:
        /*
        val workingModels = mutableListOf<String>()
        LOG.info("Testing Claude models with API key...")

        for (model in possibleModels) {
            if (testClaudeModel(model, apiKey)) {
                workingModels.add(model)
                LOG.info("✓ Model $model is available")
            } else {
                LOG.info("✗ Model $model is not available")
            }
        }

        return if (workingModels.isNotEmpty()) {
            workingModels
        } else {
            LOG.warn("No Claude models could be verified")
            listOf("claude-2.1", "claude-2.0", "claude-instant-1.2")
        }
        */
    }

    private fun testClaudeModel(model: String, apiKey: String): Boolean {
        return try {
            val requestBody = JsonObject().apply {
                addProperty("model", model)
                add("messages", gson.toJsonTree(listOf(
                    mapOf("role" to "user", "content" to "Hi")
                )))
                addProperty("max_tokens", 1)
            }

            val request = Request.Builder()
                .url("https://api.anthropic.com/v1/messages")
                .addHeader("x-api-key", apiKey)
                .addHeader("anthropic-version", "2023-06-01")
                .addHeader("Content-Type", "application/json")
                .post(gson.toJson(requestBody).toRequestBody(JSON))
                .build()

            client.newCall(request).execute().use { response ->
                response.isSuccessful
            }
        } catch (e: Exception) {
            LOG.debug("Model $model test failed: ${e.message}")
            false
        }
    }

    private fun fetchGeminiModels(apiKey: String): List<String> {
        return try {
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models?key=$apiKey")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string() ?: ""

                if (response.isSuccessful) {
                    val jsonResponse = gson.fromJson(responseBody, JsonObject::class.java)
                    val modelsArray = jsonResponse.getAsJsonArray("models")

                    val models = modelsArray
                        .mapNotNull { element ->
                            val model = element.asJsonObject
                            val name = model.get("name")?.asString
                            // Extract model ID from name (format: models/gemini-pro)
                            if (name != null && name.startsWith("models/")) {
                                val modelId = name.substring("models/".length)
                                // Filter for generative models only
                                val supportedMethods = model.getAsJsonArray("supportedGenerationMethods")
                                if (modelId.contains("gemini") &&
                                    supportedMethods?.any { it.asString == "generateContent" } == true) {
                                    modelId
                                } else {
                                    null
                                }
                            } else {
                                null
                            }
                        }
                        .sorted()
                        .reversed()  // Newer models first
                        .distinct()

                    LOG.info("Fetched ${models.size} Gemini models")
                    models
                } else {
                    LOG.error("Failed to fetch Gemini models: ${response.code}")
                    // Fallback to hardcoded list
                    listOf("gemini-1.5-flash", "gemini-1.5-pro", "gemini-pro")
                }
            }
        } catch (e: Exception) {
            LOG.error("Error fetching Gemini models: ${e.message}", e)
            // Fallback to hardcoded list
            listOf("gemini-1.5-flash", "gemini-1.5-pro", "gemini-pro")
        }
    }
}