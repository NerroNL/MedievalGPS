package com.medievalgps.api

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class MedievalResult(
    val medievalName: String,
    val context: String
)

private data class ClaudeRequest(
    val model: String,
    @SerializedName("max_tokens") val maxTokens: Int,
    val messages: List<Message>
)

private data class Message(
    val role: String,
    val content: String
)

private data class ClaudeResponse(
    val content: List<ContentBlock>
)

private data class ContentBlock(
    val type: String,
    val text: String?
)

object ClaudeService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    suspend fun getMedievalName(
        apiKey: String,
        neighbourhood: String,
        suburb: String,
        city: String,
        county: String,
        country: String,
        latitude: Double,
        longitude: Double
    ): MedievalResult? = withContext(Dispatchers.IO) {
        try {
            val locationDescription = buildList {
                if (neighbourhood.isNotBlank()) add("Neighbourhood: $neighbourhood")
                if (suburb.isNotBlank() && suburb != neighbourhood) add("Suburb/District: $suburb")
                if (city.isNotBlank()) add("City/Town: $city")
                if (county.isNotBlank()) add("County/Region: $county")
                if (country.isNotBlank()) add("Country: $country")
            }.joinToString("\n")

            val prompt = """You are a medieval historian and geographer specialising in historical place names.

I will give you a modern location and you must identify its medieval or historical name.

Location details:
$locationDescription
Coordinates: $latitude, $longitude

Respond with ONLY a valid JSON object in this exact format, no other text:
{
  "medieval_name": "The historical or medieval name of this neighbourhood/area",
  "context": "One or two sentences explaining the historical name, the time period it was used, and its significance."
}

Rules:
- Focus on the neighbourhood or district level if it has a known historical name.
- If the neighbourhood has no specific medieval name, use the medieval name of the broader town or region.
- If the area was founded after the medieval period (post-1500), note the earliest known name and its era.
- Be historically accurate; do not invent names."""

            val requestBody = gson.toJson(
                ClaudeRequest(
                    model = "claude-sonnet-4-6",
                    maxTokens = 300,
                    messages = listOf(Message("user", prompt))
                )
            ).toRequestBody(JSON_MEDIA_TYPE)

            val httpRequest = Request.Builder()
                .url("https://api.anthropic.com/v1/messages")
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .post(requestBody)
                .build()

            val response = client.newCall(httpRequest).execute()
            val body = response.body?.string() ?: return@withContext null

            if (!response.isSuccessful) return@withContext null

            val claudeResponse = gson.fromJson(body, ClaudeResponse::class.java)
            val text = claudeResponse.content.firstOrNull { it.type == "text" }?.text
                ?: return@withContext null

            // Extract JSON from Claude's response
            val jsonStart = text.indexOf('{')
            val jsonEnd = text.lastIndexOf('}')
            if (jsonStart == -1 || jsonEnd == -1) return@withContext null

            val jsonText = text.substring(jsonStart, jsonEnd + 1)

            @Suppress("UNCHECKED_CAST")
            val resultMap = gson.fromJson(jsonText, Map::class.java) as Map<String, String>

            MedievalResult(
                medievalName = resultMap["medieval_name"] ?: "Unknown",
                context = resultMap["context"] ?: ""
            )
        } catch (e: Exception) {
            null
        }
    }
}
