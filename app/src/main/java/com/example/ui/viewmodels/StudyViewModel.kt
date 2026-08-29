package com.example.ui.viewmodels

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.remote.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: String, // "user" or "ai"
    val text: String,
    val modelUsed: String = "",
    val thinkingTrace: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isAudioLoading: Boolean = false
)

enum class ModelMode(val displayName: String, val modelName: String, val description: String) {
    FAST_LITE("⚡ Fast Lite", "gemini-3.1-flash-lite", "Ultra low-latency swift responses"),
    DEEP_THINKING("🧠 Deep Thinking", "gemini-3.1-pro-preview", "High reasoning mode for STEM & proofs"),
    BALANCED_FLASH("🌐 Balanced Flash", "gemini-3.5-flash", "General comprehensive synthesis")
}

class StudyViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val dao = db.studyDao()
    private val authRepo = AuthRepository()
    private val firestoreRepo = FirestoreRepository()

    // Notes & Flashcards Flow
    val allNotes = dao.getAllNotes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allFlashcards = dao.getAllFlashcards().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allMedia = dao.getAllGeneratedMedia().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Auth State
    val currentUser = authRepo.currentUser
    val authState = authRepo.authState.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Chat / Ask Screen State
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                sender = "ai",
                text = "Hello! I am OmniStudy AI. Ask me to break down concepts, solve complex problems with deep thinking, or generate flashcards.",
                modelUsed = "gemini-3.5-flash"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _selectedModelMode = MutableStateFlow(ModelMode.BALANCED_FLASH)
    val selectedModelMode: StateFlow<ModelMode> = _selectedModelMode.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    // Grounded Research State
    private val _researchQuery = MutableStateFlow("")
    val researchQuery: StateFlow<String> = _researchQuery.asStateFlow()

    private val _groundedResult = MutableStateFlow<GroundedResponse?>(null)
    val groundedResult: StateFlow<GroundedResponse?> = _groundedResult.asStateFlow()

    private val _isResearchLoading = MutableStateFlow(false)
    val isResearchLoading: StateFlow<Boolean> = _isResearchLoading.asStateFlow()

    // Visual Studio State
    private val _aspectRatio = MutableStateFlow("1:1")
    val aspectRatio: StateFlow<String> = _aspectRatio.asStateFlow()

    private val _imageResolution = MutableStateFlow("1K") // 1K, 2K, 4K
    val imageResolution: StateFlow<String> = _imageResolution.asStateFlow()

    private val _isVisualLoading = MutableStateFlow(false)
    val isVisualLoading: StateFlow<Boolean> = _isVisualLoading.asStateFlow()

    private val _visualStatusMessage = MutableStateFlow<String?>(null)
    val visualStatusMessage: StateFlow<String?> = _visualStatusMessage.asStateFlow()

    private val _lastGeneratedImage = MutableStateFlow<String?>(null)
    val lastGeneratedImage: StateFlow<String?> = _lastGeneratedImage.asStateFlow()

    // Live Voice State
    private val _isVoiceActive = MutableStateFlow(false)
    val isVoiceActive: StateFlow<Boolean> = _isVoiceActive.asStateFlow()

    private val _voiceTranscript = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val voiceTranscript: StateFlow<List<Pair<String, String>>> = _voiceTranscript.asStateFlow()

    private val _isVoiceResponding = MutableStateFlow(false)
    val isVoiceResponding: StateFlow<Boolean> = _isVoiceResponding.asStateFlow()

    // Audio TTS playback state
    private val _isPlayingAudio = MutableStateFlow(false)
    val isPlayingAudio: StateFlow<Boolean> = _isPlayingAudio.asStateFlow()

    fun setModelMode(mode: ModelMode) {
        _selectedModelMode.value = mode
    }

    fun setAspectRatio(ratio: String) {
        _aspectRatio.value = ratio
    }

    fun setImageResolution(res: String) {
        _imageResolution.value = res
    }

    fun setResearchQuery(query: String) {
        _researchQuery.value = query
    }

    fun sendMessage(userText: String, attachedBitmap: Bitmap? = null) {
        if (userText.isBlank()) return
        val userMsg = ChatMessage(sender = "user", text = userText)
        _chatMessages.value = _chatMessages.value + userMsg
        _isChatLoading.value = true

        viewModelScope.launch {
            try {
                val mode = _selectedModelMode.value
                val aiMsg = when (mode) {
                    ModelMode.FAST_LITE -> {
                        val reply = GeminiService.generateFastResponse(userText)
                        ChatMessage(
                            sender = "ai",
                            text = reply,
                            modelUsed = "gemini-3.1-flash-lite"
                        )
                    }
                    ModelMode.DEEP_THINKING -> {
                        val result = GeminiService.generateDeepReasoning(userText)
                        ChatMessage(
                            sender = "ai",
                            text = result.text,
                            modelUsed = "gemini-3.1-pro-preview",
                            thinkingTrace = result.thinkingTrace
                        )
                    }
                    ModelMode.BALANCED_FLASH -> {
                        val result = GeminiService.generateWithGoogleSearch(userText)
                        var fullText = result.text
                        if (result.sources.isNotEmpty()) {
                            fullText += "\n\n**Sources:**\n" + result.sources.joinToString("\n") { "• [${it.title}](${it.uri})" }
                        }
                        ChatMessage(
                            sender = "ai",
                            text = fullText,
                            modelUsed = "gemini-3.5-flash"
                        )
                    }
                }
                _chatMessages.value = _chatMessages.value + aiMsg
            } catch (e: Exception) {
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    sender = "ai",
                    text = "Sorry, encountered an issue: ${e.localizedMessage}",
                    modelUsed = "error"
                )
            } finally {
                _isChatLoading.value = false
            }
        }
    }

    fun conductGroundedResearch(query: String) {
        if (query.isBlank()) return
        _isResearchLoading.value = true
        _researchQuery.value = query

        viewModelScope.launch {
            val response = GeminiService.generateWithGoogleSearch(
                prompt = "Provide an in-depth academic synthesis with verified references for: $query"
            )
            _groundedResult.value = response
            _isResearchLoading.value = false
        }
    }

    fun playTts(text: String, voiceName: String = "Kore") {
        viewModelScope.launch {
            _isPlayingAudio.value = true
            val audioBytes = GeminiService.generateSpeech(text, voiceName)
            if (audioBytes != null) {
                AudioPlayerHelper.playPcmAudio(audioBytes)
            }
            _isPlayingAudio.value = false
        }
    }

    fun stopAudio() {
        AudioPlayerHelper.stopAudio()
        _isPlayingAudio.value = false
    }

    fun generateDiagramOrImage(prompt: String, isStudioPro: Boolean = true, inputBitmap: Bitmap? = null) {
        if (prompt.isBlank()) return
        _isVisualLoading.value = true
        _visualStatusMessage.value = "Generating with ${if (isStudioPro) "gemini-3-pro-image-preview (${_imageResolution.value})" else "gemini-3.1-flash-image-preview"}..."

        viewModelScope.launch {
            val result = if (isStudioPro) {
                GeminiService.generateProImage(
                    prompt = prompt,
                    aspectRatio = _aspectRatio.value,
                    imageSize = _imageResolution.value,
                    inputBitmap = inputBitmap
                )
            } else {
                GeminiService.createOrEditImage(
                    prompt = prompt,
                    aspectRatio = _aspectRatio.value,
                    inputBitmap = inputBitmap
                )
            }

            when (result) {
                is ImageResult.Success -> {
                    _lastGeneratedImage.value = result.base64Image
                    _visualStatusMessage.value = result.description
                    // Save to local database
                    dao.insertMedia(
                        GeneratedMedia(
                            prompt = prompt,
                            mediaType = "IMAGE",
                            modelName = if (isStudioPro) "gemini-3-pro-image-preview" else "gemini-3.1-flash-image-preview",
                            base64Data = result.base64Image,
                            aspectRatio = _aspectRatio.value,
                            resolution = _imageResolution.value
                        )
                    )
                }
                is ImageResult.Error -> {
                    _visualStatusMessage.value = "Error: ${result.message}"
                }
            }
            _isVisualLoading.value = false
        }
    }

    fun generateVeoAnimation(prompt: String, inputBitmap: Bitmap? = null) {
        if (prompt.isBlank()) return
        _isVisualLoading.value = true
        _visualStatusMessage.value = "Animating with Veo (veo-3.1-fast-generate-preview)..."

        viewModelScope.launch {
            val validRatio = if (_aspectRatio.value == "9:16") "9:16" else "16:9"
            val result = GeminiService.generateVeoVideo(
                prompt = prompt,
                aspectRatio = validRatio,
                inputBitmap = inputBitmap
            )
            when (result) {
                is VideoResult.Success -> {
                    _visualStatusMessage.value = "Veo Video Generation Job created: ${result.operationName}"
                    dao.insertMedia(
                        GeneratedMedia(
                            prompt = prompt,
                            mediaType = "VIDEO",
                            modelName = "veo-3.1-fast-generate-preview",
                            aspectRatio = validRatio
                        )
                    )
                }
                is VideoResult.Error -> {
                    _visualStatusMessage.value = "Veo Error: ${result.message}"
                }
            }
            _isVisualLoading.value = false
        }
    }

    fun sendLiveVoiceMessage(userSpeech: String) {
        if (userSpeech.isBlank()) return
        _voiceTranscript.value = _voiceTranscript.value + ("user" to userSpeech)
        _isVoiceResponding.value = true

        viewModelScope.launch {
            val response = GeminiService.liveVoiceConversation(
                userMessage = userSpeech,
                conversationHistory = _voiceTranscript.value
            )
            _voiceTranscript.value = _voiceTranscript.value + ("model" to response.replyText)
            if (response.audioBytes != null) {
                AudioPlayerHelper.playPcmAudio(response.audioBytes)
            }
            _isVoiceResponding.value = false
        }
    }

    fun startVoiceSession() {
        _isVoiceActive.value = true
        if (_voiceTranscript.value.isEmpty()) {
            _voiceTranscript.value = listOf("model" to "Live Voice Session connected. What topic are we mastering today?")
        }
    }

    fun endVoiceSession() {
        _isVoiceActive.value = false
        stopAudio()
    }

    // Quick AI Actions for Study Dashboard
    fun synthesizeTopic(topic: String) {
        viewModelScope.launch {
            _isChatLoading.value = true
            val prompt = "Create a structured study guide for '$topic' with: 1. Core Principles, 2. Key Terminology, 3. Real-world Analogies, 4. Practice Questions."
            val response = GeminiService.generateWithGoogleSearch(prompt)

            val newNote = StudyNote(
                title = topic,
                content = response.text,
                summary = "AI Synthesized Study Pack on $topic",
                category = "Synthesized",
                aiGenerated = true
            )
            val noteId = dao.insertNote(newNote)
            currentUser?.let { firestoreRepo.syncNote(it.uid, newNote.copy(id = noteId)) }
            _isChatLoading.value = false
        }
    }

    fun generateFlashcardsForTopic(topic: String) {
        viewModelScope.launch {
            _isChatLoading.value = true
            val prompt = """
                Generate 4 high-yield flashcards for the topic: '$topic'.
                Format each flashcard strictly as:
                Q: [Question]
                A: [Concise Answer]
                ---
            """.trimIndent()
            val reply = GeminiService.generateFastResponse(prompt)

            val cards = mutableListOf<Flashcard>()
            val chunks = reply.split("---")
            for (chunk in chunks) {
                val lines = chunk.trim().lines()
                var q = ""
                var a = ""
                for (line in lines) {
                    if (line.startsWith("Q:", ignoreCase = true)) {
                        q = line.substringAfter(":").trim()
                    } else if (line.startsWith("A:", ignoreCase = true)) {
                        a = line.substringAfter(":").trim()
                    }
                }
                if (q.isNotEmpty() && a.isNotEmpty()) {
                    cards.add(Flashcard(deckName = topic, question = q, answer = a))
                }
            }
            if (cards.isNotEmpty()) {
                dao.insertFlashcards(cards)
                currentUser?.let { firestoreRepo.syncFlashcards(it.uid, topic, cards) }
            }
            _isChatLoading.value = false
        }
    }

    fun saveNote(note: StudyNote) {
        viewModelScope.launch {
            val id = dao.insertNote(note)
            currentUser?.let { firestoreRepo.syncNote(it.uid, note.copy(id = id)) }
        }
    }

    fun deleteNote(note: StudyNote) {
        viewModelScope.launch {
            dao.deleteNote(note)
        }
    }

    fun deleteFlashcard(card: Flashcard) {
        viewModelScope.launch {
            dao.deleteFlashcard(card)
        }
    }

    fun deleteMedia(media: GeneratedMedia) {
        viewModelScope.launch {
            dao.deleteMedia(media)
        }
    }
}
