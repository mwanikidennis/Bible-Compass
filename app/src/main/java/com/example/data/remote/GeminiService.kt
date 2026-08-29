package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Base64
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

object GeminiService {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val apiKey: String
        get() = BuildConfig.GEMINI_API_KEY.ifBlank { "" }

    /**
     * General / Grounded Text Generation using gemini-3.5-flash
     */
    suspend fun generateWithGoogleSearch(
        prompt: String,
        systemInstruction: String = "You are an expert academic research assistant with up-to-date knowledge. Provide factual citations and clear explanations."
    ): GroundedResponse = withContext(Dispatchers.IO) {
        val model = "gemini-3.5-flash"
        val url = "$BASE_URL/models/$model:generateContent?key=$apiKey"

        val bodyJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().apply {
                        put(JSONObject().put("text", prompt))
                    })
                })
            })
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().put("text", systemInstruction))
                })
            })
            // Enable Google Search Tool
            put("tools", JSONArray().apply {
                put(JSONObject().put("googleSearch", JSONObject()))
            })
        }

        try {
            val request = Request.Builder()
                .url(url)
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseString = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                return@withContext GroundedResponse(
                    text = "Request failed: ${response.code} - ${response.message}",
                    sources = emptyList()
                )
            }

            val json = JSONObject(responseString)
            val candidates = json.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val content = firstCandidate?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            val textBuilder = StringBuilder()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val p = parts.optJSONObject(i)
                    if (p != null && p.has("text")) {
                        textBuilder.append(p.getString("text"))
                    }
                }
            }

            // Extract Grounding Metadata / Search Sources
            val sources = mutableListOf<SearchSource>()
            val groundingMetadata = firstCandidate?.optJSONObject("groundingMetadata")
            if (groundingMetadata != null) {
                val chunks = groundingMetadata.optJSONArray("groundingChunks")
                if (chunks != null) {
                    for (i in 0 until chunks.length()) {
                        val chunk = chunks.optJSONObject(i)
                        val web = chunk?.optJSONObject("web")
                        if (web != null) {
                            val title = web.optString("title", "Web Source")
                            val uri = web.optString("uri", "")
                            sources.add(SearchSource(title = title, uri = uri))
                        }
                    }
                }
            }

            GroundedResponse(
                text = textBuilder.toString().ifEmpty { "No response generated." },
                sources = sources
            )
        } catch (e: Exception) {
            GroundedResponse(text = "Error: ${e.localizedMessage}", sources = emptyList())
        }
    }

    /**
     * Deep Reasoning with High Thinking Mode using gemini-3.1-pro-preview
     * Thinking level HIGH, no maxOutputTokens
     */
    suspend fun generateDeepReasoning(
        prompt: String,
        systemInstruction: String = "You are a master scientific and cognitive tutor. Break down problems step-by-step with deep analytical rigor."
    ): ReasoningResponse = withContext(Dispatchers.IO) {
        val model = "gemini-3.1-pro-preview"
        val url = "$BASE_URL/models/$model:generateContent?key=$apiKey"

        val bodyJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().apply {
                        put(JSONObject().put("text", prompt))
                    })
                })
            })
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().put("text", systemInstruction))
                })
            })
            put("generationConfig", JSONObject().apply {
                put("thinkingConfig", JSONObject().apply {
                    put("thinkingLevel", "high")
                })
            })
        }

        try {
            val request = Request.Builder()
                .url(url)
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseString = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                return@withContext ReasoningResponse(
                    text = "Request failed: ${response.code} - ${response.message}"
                )
            }

            val json = JSONObject(responseString)
            val candidate = json.optJSONArray("candidates")?.optJSONObject(0)
            val parts = candidate?.optJSONObject("content")?.optJSONArray("parts")
            val textBuilder = StringBuilder()
            var thinkingTrace = ""

            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val p = parts.optJSONObject(i) ?: continue
                    if (p.optBoolean("thought", false)) {
                        thinkingTrace += p.optString("text", "") + "\n"
                    } else if (p.has("text")) {
                        textBuilder.append(p.getString("text"))
                    }
                }
            }

            ReasoningResponse(
                text = textBuilder.toString().ifEmpty { "Reasoning completed without summary." },
                thinkingTrace = thinkingTrace.trim()
            )
        } catch (e: Exception) {
            ReasoningResponse(text = "Error: ${e.localizedMessage}")
        }
    }

    /**
     * Low Latency Fast Query using gemini-3.1-flash-lite
     */
    suspend fun generateFastResponse(prompt: String): String = withContext(Dispatchers.IO) {
        val model = "gemini-3.1-flash-lite"
        val url = "$BASE_URL/models/$model:generateContent?key=$apiKey"

        val bodyJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().apply {
                        put(JSONObject().put("text", prompt))
                    })
                })
            })
        }

        try {
            val request = Request.Builder()
                .url(url)
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseString = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                return@withContext "Error: ${response.code} - ${response.message}"
            }

            val json = JSONObject(responseString)
            val text = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")

            text ?: "Quick answer ready."
        } catch (e: Exception) {
            "Error: ${e.localizedMessage}"
        }
    }

    /**
     * Text to Speech using gemini-3.1-flash-tts-preview
     * Returns audio base64 or raw PCM/WAV byte array
     */
    suspend fun generateSpeech(
        text: String,
        voiceName: String = "Kore" // Options: Kore, Fenrir, Aoede, Puck, Charon
    ): ByteArray? = withContext(Dispatchers.IO) {
        val model = "gemini-3.1-flash-tts-preview"
        val url = "$BASE_URL/models/$model:generateContent?key=$apiKey"

        val bodyJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().put("text", text))
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseModalities", JSONArray().apply {
                    put("AUDIO")
                })
                put("speechConfig", JSONObject().apply {
                    put("voiceConfig", JSONObject().apply {
                        put("prebuiltVoiceConfig", JSONObject().apply {
                            put("voiceName", voiceName)
                        })
                    })
                })
            })
        }

        try {
            val request = Request.Builder()
                .url(url)
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseString = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                return@withContext null
            }

            val json = JSONObject(responseString)
            val parts = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")

            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val p = parts.optJSONObject(i)
                    val inlineData = p?.optJSONObject("inlineData")
                    if (inlineData != null) {
                        val base64Data = inlineData.optString("data", "")
                        if (base64Data.isNotEmpty()) {
                            return@withContext Base64.decode(base64Data, Base64.DEFAULT)
                        }
                    }
                }
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    /**
     * High-Quality Image & Diagram Generation using gemini-3-pro-image-preview
     * Supports size (1K, 2K, 4K) and aspect ratios (1:1, 2:3, 3:2, 3:4, 4:3, 9:16, 16:9, 21:9)
     */
    suspend fun generateProImage(
        prompt: String,
        aspectRatio: String = "1:1",
        imageSize: String = "1K", // 1K, 2K, 4K
        inputBitmap: Bitmap? = null
    ): ImageResult = withContext(Dispatchers.IO) {
        val model = "gemini-3-pro-image-preview"
        val url = "$BASE_URL/models/$model:generateContent?key=$apiKey"

        val bodyJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    val parts = JSONArray()
                    parts.put(JSONObject().put("text", prompt))
                    if (inputBitmap != null) {
                        parts.put(JSONObject().apply {
                            put("inlineData", JSONObject().apply {
                                put("mimeType", "image/jpeg")
                                put("data", inputBitmap.toBase64())
                            })
                        })
                    }
                    put("parts", parts)
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseModalities", JSONArray().apply {
                    put("TEXT")
                    put("IMAGE")
                })
                put("imageConfig", JSONObject().apply {
                    put("aspectRatio", aspectRatio)
                    put("imageSize", imageSize)
                })
            })
        }

        try {
            val request = Request.Builder()
                .url(url)
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseString = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                return@withContext ImageResult.Error("API error: ${response.code} ${response.message}")
            }

            val json = JSONObject(responseString)
            val parts = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")

            var imageBase64: String? = null
            var textDescription: String? = null

            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val p = parts.optJSONObject(i) ?: continue
                    if (p.has("inlineData")) {
                        imageBase64 = p.getJSONObject("inlineData").optString("data")
                    } else if (p.has("text")) {
                        textDescription = p.optString("text")
                    }
                }
            }

            if (imageBase64 != null) {
                ImageResult.Success(imageBase64, textDescription ?: "Image generated successfully.")
            } else {
                ImageResult.Error(textDescription ?: "No image returned by the model.")
            }
        } catch (e: Exception) {
            ImageResult.Error("Failed to generate image: ${e.localizedMessage}")
        }
    }

    /**
     * Create & Edit Images using gemini-3.1-flash-image-preview
     */
    suspend fun createOrEditImage(
        prompt: String,
        aspectRatio: String = "1:1",
        inputBitmap: Bitmap? = null
    ): ImageResult = withContext(Dispatchers.IO) {
        val model = "gemini-3.1-flash-image-preview"
        val url = "$BASE_URL/models/$model:generateContent?key=$apiKey"

        val bodyJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    val parts = JSONArray()
                    parts.put(JSONObject().put("text", prompt))
                    if (inputBitmap != null) {
                        parts.put(JSONObject().apply {
                            put("inlineData", JSONObject().apply {
                                put("mimeType", "image/jpeg")
                                put("data", inputBitmap.toBase64())
                            })
                        })
                    }
                    put("parts", parts)
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseModalities", JSONArray().apply {
                    put("TEXT")
                    put("IMAGE")
                })
                put("imageConfig", JSONObject().apply {
                    put("aspectRatio", aspectRatio)
                })
            })
        }

        try {
            val request = Request.Builder()
                .url(url)
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseString = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                return@withContext ImageResult.Error("API error: ${response.code} ${response.message}")
            }

            val json = JSONObject(responseString)
            val parts = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")

            var imageBase64: String? = null
            var textDescription: String? = null

            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val p = parts.optJSONObject(i) ?: continue
                    if (p.has("inlineData")) {
                        imageBase64 = p.getJSONObject("inlineData").optString("data")
                    } else if (p.has("text")) {
                        textDescription = p.optString("text")
                    }
                }
            }

            if (imageBase64 != null) {
                ImageResult.Success(imageBase64, textDescription ?: "Image generated successfully.")
            } else {
                ImageResult.Error(textDescription ?: "No image returned by the model.")
            }
        } catch (e: Exception) {
            ImageResult.Error("Failed to edit image: ${e.localizedMessage}")
        }
    }

    /**
     * Animate image or generate video using veo-3.1-fast-generate-preview
     * Aspect Ratio: 16:9 or 9:16
     */
    suspend fun generateVeoVideo(
        prompt: String,
        aspectRatio: String = "16:9", // 16:9 or 9:16
        inputBitmap: Bitmap? = null
    ): VideoResult = withContext(Dispatchers.IO) {
        val model = "veo-3.1-fast-generate-preview"
        val url = "$BASE_URL/models/$model:generateVideos?key=$apiKey"

        val bodyJson = JSONObject().apply {
            put("prompt", prompt)
            put("config", JSONObject().apply {
                put("numberOfVideos", 1)
                put("resolution", "720p")
                put("aspectRatio", aspectRatio)
            })
            if (inputBitmap != null) {
                put("image", JSONObject().apply {
                    put("imageBytes", inputBitmap.toBase64())
                    put("mimeType", "image/jpeg")
                })
            }
        }

        try {
            val request = Request.Builder()
                .url(url)
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseString = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                return@withContext VideoResult.Error("Veo error: ${response.code} ${response.message}")
            }

            val json = JSONObject(responseString)
            val operationName = json.optString("name", "")
            VideoResult.Success(operationName, "Video generation initialized with Veo ($aspectRatio).")
        } catch (e: Exception) {
            VideoResult.Error("Video generation error: ${e.localizedMessage}")
        }
    }

    /**
     * Live Voice Assistant interaction using gemini-3.1-flash-live-preview
     */
    suspend fun liveVoiceConversation(
        userMessage: String,
        conversationHistory: List<Pair<String, String>> = emptyList()
    ): LiveVoiceResponse = withContext(Dispatchers.IO) {
        val model = "gemini-3.1-flash-live-preview"
        val url = "$BASE_URL/models/$model:generateContent?key=$apiKey"

        val contentsArray = JSONArray()
        conversationHistory.forEach { (role, msg) ->
            contentsArray.put(JSONObject().apply {
                put("role", if (role == "user") "user" else "model")
                put("parts", JSONArray().apply { put(JSONObject().put("text", msg)) })
            })
        }
        contentsArray.put(JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().apply { put(JSONObject().put("text", userMessage)) })
        })

        val bodyJson = JSONObject().apply {
            put("contents", contentsArray)
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().put("text", "You are an articulate, engaging Live AI Study Tutor. Respond conversationally, concisely, and encouragingly."))
                })
            })
        }

        try {
            val request = Request.Builder()
                .url(url)
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseString = response.body?.string() ?: ""
            val json = JSONObject(responseString)
            val replyText = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text") ?: "I heard you! Let's explore this topic together."

            // Also fetch speech for real-time audio playback
            val audioBytes = generateSpeech(replyText, voiceName = "Aoede")

            LiveVoiceResponse(replyText = replyText, audioBytes = audioBytes)
        } catch (e: Exception) {
            LiveVoiceResponse(replyText = "Audio connection error: ${e.localizedMessage}", audioBytes = null)
        }
    }
}

// Data models
data class SearchSource(val title: String, val uri: String)
data class GroundedResponse(val text: String, val sources: List<SearchSource>)
data class ReasoningResponse(val text: String, val thinkingTrace: String = "")
data class LiveVoiceResponse(val replyText: String, val audioBytes: ByteArray?)

sealed class ImageResult {
    data class Success(val base64Image: String, val description: String) : ImageResult()
    data class Error(val message: String) : ImageResult()
}

sealed class VideoResult {
    data class Success(val operationName: String, val status: String) : VideoResult()
    data class Error(val message: String) : VideoResult()
}

fun Bitmap.toBase64(): String {
    val outputStream = ByteArrayOutputStream()
    compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
    return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
}

object AudioPlayerHelper {
    private var currentTrack: AudioTrack? = null

    fun playPcmAudio(audioBytes: ByteArray, sampleRate: Int = 24000) {
        try {
            stopAudio()
            val minBufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSize = maxOf(minBufferSize, audioBytes.size)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(audioBytes, 0, audioBytes.size)
            track.play()
            currentTrack = track
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stopAudio() {
        try {
            currentTrack?.stop()
            currentTrack?.release()
            currentTrack = null
        } catch (e: Exception) {
            // ignore
        }
    }
}
