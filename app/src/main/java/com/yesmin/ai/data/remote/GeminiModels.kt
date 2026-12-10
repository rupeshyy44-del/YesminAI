package com.yesmin.ai.data.remote

data class GeminiRequest(
    val systemInstruction: GeminiContent? = null,
    val contents: List<GeminiContent>,
    val tools: List<Map<String, Any>>? = null,
    val generationConfig: GenerationConfig = GenerationConfig()
)

data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart>
)

data class GeminiPart(
    val text: String? = null,
    val inlineData: InlineData? = null
)

data class InlineData(
    val mimeType: String,
    val data: String
)

data class GenerationConfig(
    val temperature: Double = 0.85,
    val maxOutputTokens: Int = 2048
)

data class GeminiApiResponse(
    val candidates: List<Candidate>?,
    val error: GeminiError?
)

data class Candidate(
    val content: GeminiContent?
)

data class GeminiError(
    val code: Int?,
    val message: String?
)
