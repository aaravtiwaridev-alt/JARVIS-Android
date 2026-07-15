package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.commands.CommandResult
import com.example.commands.JarvisCommandEngine
import com.example.data.CommandHistory
import com.example.data.GeminiHelper
import com.example.data.JarvisDatabase
import com.example.data.JarvisPreferences
import com.example.data.JarvisRepository
import com.example.data.Memory
import com.example.data.GeminiAIProvider
import com.example.data.FutureProvider
import com.example.data.AIOrchestrator
import com.example.data.ProviderSelector
import com.example.data.AIProviderConfig
import com.example.data.AIProviderStatus
import com.example.data.ConversationContextManager
import com.example.data.ConversationManager
import com.example.data.StructuredAction
import com.example.data.IntentAnalyzer
import com.example.data.SafetyValidator
import com.example.data.ActionPlanner
import com.example.data.ActionExecutor
import com.example.voice.JarvisTtsManager
import com.example.voice.JarvisVoiceEngine
import com.example.voice.VoiceRecognizerListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AssistantState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    ERROR,
    OFFLINE
}

class JarvisViewModel(application: Application) : AndroidViewModel(application) {
    private val database = JarvisDatabase.getDatabase(application)
    private val repository = JarvisRepository(database.memoryDao(), database.commandHistoryDao())
    private val preferences = JarvisPreferences(application)
    private val commandEngine = JarvisCommandEngine(application)

    // Modular AI Brain components
    private val geminiProvider = GeminiAIProvider()
    private val futureProvider = FutureProvider()
    private val orchestrator = AIOrchestrator(listOf(geminiProvider, futureProvider), ProviderSelector())
    private val contextManager = ConversationContextManager()
    private val conversationManager = ConversationManager(contextManager, repository)
    private val intentAnalyzer = IntentAnalyzer(orchestrator, conversationManager)
    private val safetyValidator = SafetyValidator()
    private val actionPlanner = ActionPlanner()
    private val actionExecutor = ActionExecutor(application, repository)

    // Storing pending action awaiting user confirmation
    private val _pendingAction = MutableStateFlow<StructuredAction?>(null)
    val pendingAction: StateFlow<StructuredAction?> = _pendingAction.asStateFlow()

    // DataStore states
    val userName: StateFlow<String> = preferences.userNameFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "Aarav"
    )
    val assistantName: StateFlow<String> = preferences.assistantNameFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "JARVIS"
    )
    val language: StateFlow<String> = preferences.languageFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "en"
    )
    val voiceSpeed: StateFlow<Float> = preferences.voiceSpeedFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 1.0f
    )
    val voicePitch: StateFlow<Float> = preferences.voicePitchFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 1.0f
    )
    val speechEnabled: StateFlow<Boolean> = preferences.speechEnabledFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), true
    )
    val notificationsAnnouncement: StateFlow<Boolean> = preferences.notificationsAnnouncementFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), false
    )
    val backgroundServiceEnabled: StateFlow<Boolean> = preferences.backgroundServiceEnabledFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), false
    )
    val aiProvider: StateFlow<String> = preferences.aiProviderFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "gemini"
    )
    val aiApiKey: StateFlow<String> = preferences.aiApiKeyFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ""
    )
    val aiModel: StateFlow<String> = preferences.aiModelFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ""
    )
    val aiBaseUrl: StateFlow<String> = preferences.aiBaseUrlFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ""
    )

    // Room Database items
    val memories: StateFlow<List<Memory>> = repository.allMemories.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val history: StateFlow<List<CommandHistory>> = repository.allHistory.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    // Dynamic UI states
    private val _assistantState = MutableStateFlow(AssistantState.IDLE)
    val assistantState: StateFlow<AssistantState> = _assistantState.asStateFlow()

    val geminiStatus: StateFlow<String> = com.example.data.GeminiHelper.geminiStatus

    private val _visualRms = MutableStateFlow(0f)
    val visualRms: StateFlow<Float> = _visualRms.asStateFlow()

    private val _lastResponseText = MutableStateFlow("Welcome, Aarav. I am JARVIS, your personal mobile assistant.")
    val lastResponseText: StateFlow<String> = _lastResponseText.asStateFlow()

    private val _partialSpeechResult = MutableStateFlow("")
    val partialSpeechResult: StateFlow<String> = _partialSpeechResult.asStateFlow()

    // Engine bindings
    private var ttsManager: JarvisTtsManager? = null
    private var voiceEngine: JarvisVoiceEngine? = null

    init {
        viewModelScope.launch {
            combine(
                preferences.aiProviderFlow,
                preferences.aiApiKeyFlow,
                preferences.aiModelFlow,
                preferences.aiBaseUrlFlow
            ) { provider, apiKey, model, baseUrl ->
                AIProviderConfig(provider = provider, apiKey = apiKey, model = model, baseUrl = baseUrl)
            }.collect { cfg ->
                AIProviderStatus.updateConfig(cfg)
                _assistantState.value = if (GeminiHelper.isApiKeyConfigured()) AssistantState.IDLE else AssistantState.OFFLINE
            }
        }
    }

    fun updateAiProvider(provider: String) {
        viewModelScope.launch { preferences.saveAiProvider(provider) }
    }

    fun updateAiApiKey(key: String) {
        viewModelScope.launch { preferences.saveAiApiKey(key) }
    }

    fun updateAiModel(model: String) {
        viewModelScope.launch { preferences.saveAiModel(model) }
    }

    fun updateAiBaseUrl(url: String) {
        viewModelScope.launch { preferences.saveAiBaseUrl(url) }
    }

    fun deleteAiApiKey() {
        viewModelScope.launch { preferences.deleteAiApiKey() }
    }

    fun setTtsManager(manager: JarvisTtsManager) {
        this.ttsManager = manager
        configureTts()
    }

    fun setVoiceEngine(engine: JarvisVoiceEngine) {
        this.voiceEngine = engine
        initializeVoiceEngine()
    }

    private fun configureTts() {
        ttsManager?.configure(voiceSpeed.value, voicePitch.value, language.value)
    }

    private fun initializeVoiceEngine() {
        voiceEngine?.initialize(object : VoiceRecognizerListener {
            override fun onReadyForSpeech() {
                _assistantState.value = AssistantState.LISTENING
                _partialSpeechResult.value = "Listening..."
            }

            override fun onBeginningOfSpeech() {
                _assistantState.value = AssistantState.LISTENING
            }

            override fun onRmsChanged(rmsdB: Float) {
                _visualRms.value = rmsdB
            }

            override fun onPartialResults(text: String) {
                _partialSpeechResult.value = text
            }

            override fun onResults(text: String) {
                _partialSpeechResult.value = text
                executeCommand(text, isVoice = true)
            }

            override fun onError(errorDescription: String) {
                _assistantState.value = AssistantState.ERROR
                _partialSpeechResult.value = "Error: $errorDescription"
                viewModelScope.launch {
                    kotlinx.coroutines.delay(3000)
                    if (_assistantState.value == AssistantState.ERROR) {
                        _assistantState.value = if (GeminiHelper.isApiKeyConfigured()) AssistantState.IDLE else AssistantState.OFFLINE
                    }
                }
            }
        })
    }

    // Voice control methods
    fun startListening() {
        configureTts() // Update speed/pitch/language before listening
        ttsManager?.stop() // Stop any speaking before listening
        voiceEngine?.startListening(language.value)
    }

    fun stopListening() {
        voiceEngine?.stopListening()
    }

    private fun isConfirmationYes(input: String): Boolean {
        val clean = input.lowercase().trim()
        return clean == "yes" || clean == "confirm" || clean == "send" || clean == "send it" ||
                clean.contains("haan") || clean.contains("kardo") || clean.contains("kar do") ||
                clean.contains("sure") || clean == "y" || clean == "ok" || clean == "okay"
    }

    private fun isConfirmationNo(input: String): Boolean {
        val clean = input.lowercase().trim()
        return clean == "no" || clean == "cancel" || clean == "don't send" || clean == "dont send" ||
                clean.contains("nah") || clean.contains("nahi") || clean.contains("mat karo") ||
                clean == "n"
    }

    // Command executor
    fun executeCommand(command: String, isVoice: Boolean = false) {
        if (command.isBlank()) return
        viewModelScope.launch {
            _assistantState.value = AssistantState.PROCESSING
            _partialSpeechResult.value = ""

            val responseText: String
            var postAction: (suspend () -> Unit)? = null

            val isOnline = GeminiHelper.isApiKeyConfigured()

            if (isOnline) {
                val currentPending = _pendingAction.value
                if (currentPending != null) {
                    if (isConfirmationYes(command)) {
                        _pendingAction.value = null
                        responseText = "Confirming action. Executing now..."
                        postAction = {
                            actionExecutor.execute(currentPending) { executorMsg ->
                                _lastResponseText.value = executorMsg
                                if (speechEnabled.value) {
                                    _assistantState.value = AssistantState.SPEAKING
                                    ttsManager?.speak(executorMsg) {
                                        _assistantState.value = AssistantState.IDLE
                                    }
                                } else {
                                    _assistantState.value = AssistantState.IDLE
                                }
                            }
                        }
                    } else if (isConfirmationNo(command)) {
                        _pendingAction.value = null
                        responseText = "Action cancelled, Aarav."
                    } else {
                        // Not a clear yes/no, analyze fresh
                        val analyzed = intentAnalyzer.analyze(command, assistantName.value, userName.value)
                        val prepared = actionPlanner.plan(analyzed, safetyValidator)
                        if (prepared.needsConfirmation) {
                            _pendingAction.value = prepared.action
                            responseText = prepared.action.spokenResponse
                        } else {
                            responseText = prepared.action.spokenResponse
                            postAction = {
                                actionExecutor.execute(prepared.action) { executorMsg ->
                                    _lastResponseText.value = executorMsg
                                }
                            }
                            conversationManager.addInteraction(command, prepared.action.spokenResponse)
                        }
                    }
                } else {
                    // Normal interaction
                    val analyzed = intentAnalyzer.analyze(command, assistantName.value, userName.value)
                    val prepared = actionPlanner.plan(analyzed, safetyValidator)
                    if (prepared.needsConfirmation) {
                        _pendingAction.value = prepared.action
                        responseText = prepared.action.spokenResponse
                    } else {
                        responseText = prepared.action.spokenResponse
                        postAction = {
                            actionExecutor.execute(prepared.action) { executorMsg ->
                                _lastResponseText.value = executorMsg
                            }
                        }
                        conversationManager.addInteraction(command, prepared.action.spokenResponse)
                    }
                }
            } else {
                // Offline fallback mode
                val result = commandEngine.parseCommand(command)
                when (result) {
                    is CommandResult.Success -> {
                        responseText = result.responseText
                        postAction = { result.action?.invoke() }
                    }
                    is CommandResult.OpenApp -> {
                        responseText = result.responseText
                        postAction = { commandEngine.openAppByPackageName(result.packageName) }
                    }
                    is CommandResult.WebSearch -> {
                        responseText = result.responseText
                        postAction = { commandEngine.performWebSearch(result.query) }
                    }
                    is CommandResult.Conversational -> {
                        val clean = command.lowercase().trim()
                        responseText = when {
                            clean.contains("bore") -> "Chalo kuch baat karte hain, Aarav. Aaj ka din aapka kaisa raha?"
                            clean.contains("hello") || clean.contains("hi") -> "Hello Aarav! Main JARVIS hoon. Main aapki kya madad kar sakta hoon?"
                            clean.contains("kaise ho") || clean.contains("how are you") -> "Main bilkul theek hoon, Aarav. Aap bataiye, aap kaise hain?"
                            clean.contains("shukriya") || clean.contains("thank") -> "You're welcome, Aarav. I'm always here to serve."
                            else -> "Local offline system is active. To enable advanced generative conversational replies, please configure a Gemini API Key via the Secrets panel."
                        }
                    }
                }
            }

            _lastResponseText.value = responseText
            repository.insertHistory(
                CommandHistory(command = command, response = responseText, isVoice = isVoice)
            )

            if (speechEnabled.value) {
                _assistantState.value = AssistantState.SPEAKING
                ttsManager?.speak(responseText) {
                    _assistantState.value = if (GeminiHelper.isApiKeyConfigured()) AssistantState.IDLE else AssistantState.OFFLINE
                    viewModelScope.launch {
                        postAction?.invoke()
                    }
                }
            } else {
                _assistantState.value = if (GeminiHelper.isApiKeyConfigured()) AssistantState.IDLE else AssistantState.OFFLINE
                postAction?.invoke()
            }
        }
    }

    // Settings adjustments
    fun updateUserName(name: String) = viewModelScope.launch { preferences.saveUserName(name) }
    fun updateAssistantName(name: String) = viewModelScope.launch { preferences.saveAssistantName(name) }
    fun updateLanguage(lang: String) = viewModelScope.launch { preferences.saveLanguage(lang) }
    fun updateVoiceSpeed(speed: Float) = viewModelScope.launch { preferences.saveVoiceSpeed(speed) }
    fun updateVoicePitch(pitch: Float) = viewModelScope.launch { preferences.saveVoicePitch(pitch) }
    fun updateSpeechEnabled(enabled: Boolean) = viewModelScope.launch { preferences.saveSpeechEnabled(enabled) }
    fun updateNotificationsAnnouncement(enabled: Boolean) = viewModelScope.launch { preferences.saveNotificationsAnnouncement(enabled) }
    fun updateBackgroundServiceEnabled(enabled: Boolean) = viewModelScope.launch { preferences.saveBackgroundServiceEnabled(enabled) }

    // Memories manipulation
    fun addMemory(category: String, content: String) = viewModelScope.launch {
        repository.insertMemory(Memory(category = category, content = content))
    }
    fun deleteMemory(id: Int) = viewModelScope.launch { repository.deleteMemory(id) }
    fun clearAllMemories() = viewModelScope.launch { repository.deleteAllMemories() }

    // History logs
    fun deleteHistoryItem(id: Int) = viewModelScope.launch { repository.deleteHistory(id) }
    fun clearAllHistory() = viewModelScope.launch { repository.deleteAllHistory() }
}
