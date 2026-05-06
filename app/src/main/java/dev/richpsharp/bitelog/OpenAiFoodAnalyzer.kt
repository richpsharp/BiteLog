package dev.richpsharp.bitelog

import android.content.ContentResolver
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val OPENAI_RESPONSES_URL = "https://api.openai.com/v1/responses"
private const val OPENAI_FOOD_MODEL = "gpt-5-mini"

object OpenAiFoodAnalyzer {
    suspend fun analyzeFoodPhoto(
        contentResolver: ContentResolver,
        imageUri: Uri,
        apiKey: String,
    ): String = withContext(Dispatchers.IO) {
        val imageBytes = contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
            ?: error("Could not read the selected image.")
        val mimeType = contentResolver.getType(imageUri) ?: "image/jpeg"
        val encodedImage = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
        val requestBody = buildFoodAnalysisRequestBody(
            imageDataUrl = "data:$mimeType;base64,$encodedImage",
        )

        val connection = (URL(OPENAI_RESPONSES_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 30_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "application/json")
        }

        connection.outputStream.use { outputStream ->
            outputStream.write(requestBody.toString().toByteArray(Charsets.UTF_8))
        }

        val responseBody = if (connection.responseCode in 200..299) {
            connection.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
        } else {
            val errorBody = connection.errorStream?.use { it.readBytes().toString(Charsets.UTF_8) }
                ?: "No error body returned."
            error("OpenAI request failed (${connection.responseCode}): $errorBody")
        }

        extractFoodAnalysisText(responseBody)
    }
}

private fun buildFoodAnalysisRequestBody(imageDataUrl: String): JSONObject {
    val foodItemSchema = JSONObject()
        .put("type", "object")
        .put(
            "properties",
            JSONObject()
                .put("name", JSONObject().put("type", "string"))
                .put("category", JSONObject().put("type", "string"))
                .put("quantity_guess", JSONObject().put("type", "string"))
                .put("confidence", JSONObject().put("type", "number"))
                .put("needs_user_review", JSONObject().put("type", "boolean"))
                .put("notes", JSONObject().put("type", "string")),
        )
        .put(
            "required",
            JSONArray()
                .put("name")
                .put("category")
                .put("quantity_guess")
                .put("confidence")
                .put("needs_user_review")
                .put("notes"),
        )
        .put("additionalProperties", false)

    val responseSchema = JSONObject()
        .put("type", "object")
        .put(
            "properties",
            JSONObject()
                .put("summary", JSONObject().put("type", "string"))
                .put("items", JSONObject().put("type", "array").put("items", foodItemSchema))
                .put("overall_confidence", JSONObject().put("type", "number")),
        )
        .put(
            "required",
            JSONArray()
                .put("summary")
                .put("items")
                .put("overall_confidence"),
        )
        .put("additionalProperties", false)

    return JSONObject()
        .put("model", OPENAI_FOOD_MODEL)
        .put(
            "input",
            JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put(
                        "content",
                        JSONArray()
                            .put(
                                JSONObject()
                                    .put("type", "input_text")
                                    .put(
                                        "text",
                                        "Identify visible foods and drinks in this image. " +
                                            "Include brands if readable, estimate rough portions, " +
                                            "and flag uncertain items for user review.",
                                    ),
                            )
                            .put(
                                JSONObject()
                                    .put("type", "input_image")
                                    .put("image_url", imageDataUrl)
                                    .put("detail", "high"),
                            ),
                    ),
            ),
        )
        .put(
            "text",
            JSONObject().put(
                "format",
                JSONObject()
                    .put("type", "json_schema")
                    .put("name", "food_photo_analysis")
                    .put("strict", true)
                    .put("schema", responseSchema),
            ),
        )
}

private fun extractFoodAnalysisText(responseBody: String): String {
    val output = JSONObject(responseBody).getJSONArray("output")
    val textParts = mutableListOf<String>()

    for (outputIndex in 0 until output.length()) {
        val outputItem = output.getJSONObject(outputIndex)
        if (outputItem.optString("type") == "message" && outputItem.has("content")) {
            val content = outputItem.getJSONArray("content")
            for (contentIndex in 0 until content.length()) {
                val contentItem = content.getJSONObject(contentIndex)
                if (contentItem.optString("type") == "output_text") {
                    textParts.add(contentItem.getString("text"))
                }
            }
        }
    }

    val outputText = textParts.joinToString(separator = "\n").ifBlank {
        error("OpenAI response did not include output text.")
    }

    return try {
        JSONObject(outputText).toString(2)
    } catch (_: Exception) {
        outputText
    }
}
