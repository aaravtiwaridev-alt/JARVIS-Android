package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import com.example.commands.JarvisCommandEngine
import com.example.services.JarvisNotificationListener
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ==========================================
// 1. MULTI-AI PROVIDER LAYER
// ==========================================

interface AIProvider {
    val name: String
    fun isConfigured(): Boolean
    suspend fun generateResponse(prompt: String, systemInstruction: String, history: List<GeminiContent>): String
}

class GeminiAIProvider : AIProvider {
    override val name: String = "Gemini"
    override fun isConfigured(): Boolean = GeminiHelper.isApiKeyConfigured()
    override suspend fun generateResponse(prompt: String, systemInstruction: String, history: List<GeminiContent>): String {
        return GeminiHelper.generateResponse(prompt, systemInstruction, history)
    }
}

class FutureProvider : AIProvider {
    override val name: String = "FutureProvider"
    override fun isConfigured(): Boolean = false
    override suspend fun generateResponse(prompt: String, systemInstruction: String, history: List<GeminiContent>): String {
        return "Future provider is currently offline or not configured."
    }
}

enum class TaskType {
    TEXT_GENERATION,
    ACTION_PLANNING,
    MULTIMODAL
}

data class RoutingCriteria(
    val taskType: TaskType = TaskType.TEXT_GENERATION,
    val userPreference: String? = null
)

class ProviderSelector {
    fun selectProvider(providers: List<AIProvider>, criteria: RoutingCriteria = RoutingCriteria()): AIProvider? {
        val configured = providers.filter { it.isConfigured() }
        if (configured.isEmpty()) return null
        
        if (criteria.userPreference != null) {
            val preferred = configured.find { it.name.equals(criteria.userPreference, ignoreCase = true) }
            if (preferred != null) return preferred
        }
        
        // Primary provider is Gemini
        val gemini = configured.find { it.name == "Gemini" }
        if (gemini != null) return gemini
        
        return configured.firstOrNull()
    }
}

class AIOrchestrator(
    private val providers: List<AIProvider>,
    private val selector: ProviderSelector
) {
    suspend fun processRequest(
        prompt: String,
        systemInstruction: String,
        history: List<GeminiContent>,
        criteria: RoutingCriteria = RoutingCriteria()
    ): String {
        val provider = selector.selectProvider(providers, criteria)
            ?: return "Offline Mode Active. Please configure a valid Gemini API Key in the Secrets panel."
        return provider.generateResponse(prompt, systemInstruction, history)
    }
}

// ==========================================
// 2. CONVERSATION CONTEXT & MEMORY MANAGERS
// ==========================================

class ConversationContextManager {
    private val _shortTermHistory = mutableListOf<GeminiContent>()
    val shortTermHistory: List<GeminiContent> get() = _shortTermHistory

    fun addMessage(role: String, text: String) {
        _shortTermHistory.add(GeminiContent(parts = listOf(GeminiPart(text = text)), role = role))
        if (_shortTermHistory.size > 12) {
            _shortTermHistory.removeAt(0)
        }
    }

    fun clear() {
        _shortTermHistory.clear()
    }
}

class ConversationManager(
    private val contextManager: ConversationContextManager,
    private val repository: JarvisRepository
) {
    fun getShortTermContext(): List<GeminiContent> = contextManager.shortTermHistory

    fun addInteraction(userPrompt: String, aiResponse: String) {
        contextManager.addMessage("user", userPrompt)
        contextManager.addMessage("model", aiResponse)
    }

    suspend fun getFormattedLongTermMemories(): String {
        val memoriesList = repository.allMemories.firstOrNull() ?: emptyList()
        return if (memoriesList.isEmpty()) {
            "No saved memories yet."
        } else {
            memoriesList.joinToString("\n") { "- [Category: ${it.category}]: ${it.content}" }
        }
    }
}

// ==========================================
// 3. STRUCTURED ACTION SYSTEM
// ==========================================

data class StructuredAction(
    val actionType: String,
    val target: String? = null,
    val query: String? = null,
    val message: String? = null,
    val requiresConfirmation: Boolean = false,
    val spokenResponse: String
)

class IntentAnalyzer(
    private val orchestrator: AIOrchestrator,
    private val conversationManager: ConversationManager
) {
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()
    private val actionAdapter = moshi.adapter(StructuredAction::class.java)

    suspend fun analyze(userPrompt: String, assistantName: String, userName: String): StructuredAction {
        val memoriesStr = conversationManager.getFormattedLongTermMemories()
        
        val systemPrompt = """
You are $assistantName, Aarav's personal AI assistant.
You communicate naturally in Hindi, Hinglish, and English according to Aarav's language.
You are concise, intelligent, helpful, and conversational.

Your job is to either:
1. answer the user conversationally,
2. understand a requested Android action,
3. request missing information, or
4. explain honestly when an action is unavailable.

Never pretend an Android action succeeded if it did not actually execute.
Never bypass Android security.
For consequential actions such as sending/replying to messages, always require explicit user confirmation immediately before execution.

Aarav's Saved Memories (Long-Term Memory):
$memoriesStr

You MUST always respond in this EXACT JSON structure, with no markdown wrappers or backticks around the json:
{
  "actionType": "<action_type_string>",
  "target": "<target_app_or_key_or_subject>",
  "query": "<search_query>",
  "message": "<message_content>",
  "requiresConfirmation": <true_or_false>,
  "spokenResponse": "<voice_response>"
}

Supported actionType values:
- OPEN_APP (target: app name like WhatsApp, YouTube, Chrome, Gmail, Settings, etc.)
- WEB_SEARCH (query: search term)
- YOUTUBE_SEARCH (query: search term)
- OPEN_SETTINGS
- TELL_TIME
- TELL_DATE
- SAVE_MEMORY (target: category, message: detail/fact Aarav wants you to remember. spokenResponse should confirm you've remembered it.)
- READ_MEMORY (query: memory subject or key, spokenResponse: answer Aarav using his saved memories listed above.)
- CONVERSATION (for natural chat, Q&A, general queries)
- REPLY_NOTIFICATION (message: text of the reply. requiresConfirmation MUST be true.)
- UNKNOWN_ACTION

Keep spokenResponse highly natural, clear, and concise. Match Aarav's tone and language choice (English, Hindi, or Hinglish).
        """.trimIndent()

        val responseJson = orchestrator.processRequest(
            prompt = userPrompt,
            systemInstruction = systemPrompt,
            history = conversationManager.getShortTermContext()
        ).trim()

        // Clean markdown backticks if returned
        val cleanJson = if (responseJson.startsWith("```")) {
            responseJson.lines()
                .filterNot { it.startsWith("```") }
                .joinToString("\n")
                .trim()
        } else {
            responseJson
        }

        return try {
            actionAdapter.fromJson(cleanJson) ?: createFallbackConversationAction(userPrompt)
        } catch (e: Exception) {
            Log.e("IntentAnalyzer", "JSON Parse error: ${e.message}, raw: $cleanJson")
            // Attempt to treat it as straight conversational response if JSON fails
            StructuredAction(
                actionType = "CONVERSATION",
                spokenResponse = if (responseJson.isNotEmpty() && !responseJson.startsWith("{")) responseJson else "I encountered an issue processing that instruction, Aarav."
            )
        }
    }

    private fun createFallbackConversationAction(prompt: String): StructuredAction {
        return StructuredAction(
            actionType = "CONVERSATION",
            spokenResponse = "I am processing that, Aarav."
        )
    }
}

class SafetyValidator {
    fun validate(action: StructuredAction): Boolean {
        // Prevent empty query for searches or malicious actions
        if (action.actionType == "WEB_SEARCH" && action.query.isNullOrBlank()) return false
        if (action.actionType == "YOUTUBE_SEARCH" && action.query.isNullOrBlank()) return false
        if (action.actionType == "SAVE_MEMORY" && action.message.isNullOrBlank()) return false
        if (action.actionType == "REPLY_NOTIFICATION" && action.message.isNullOrBlank()) return false
        return true
    }
}

class ActionPlanner {
    fun plan(action: StructuredAction, safetyValidator: SafetyValidator): PreparedAction {
        val isValid = safetyValidator.validate(action)
        if (!isValid) {
            return PreparedAction(
                action = action.copy(actionType = "CONVERSATION", spokenResponse = "That request looks invalid or incomplete."),
                needsConfirmation = false
            )
        }
        
        return PreparedAction(
            action = action,
            needsConfirmation = action.requiresConfirmation || action.actionType == "REPLY_NOTIFICATION"
        )
    }
}

data class PreparedAction(
    val action: StructuredAction,
    val needsConfirmation: Boolean
)

class ActionExecutor(private val context: Context, private val repository: JarvisRepository) {
    suspend fun execute(action: StructuredAction, onResult: (String) -> Unit): Boolean {
        Log.d("ActionExecutor", "Executing action: ${action.actionType}")
        when (action.actionType) {
            "OPEN_APP" -> {
                val appName = action.target?.lowercase() ?: ""
                val pm = context.packageManager
                val packages = pm.getInstalledPackages(0)
                var launched = false
                for (pkg in packages) {
                    val appInfo = pkg.applicationInfo ?: continue
                    val label = appInfo.loadLabel(pm).toString().lowercase()
                    if (label.contains(appName) || appName.contains(label)) {
                        val intent = pm.getLaunchIntentForPackage(pkg.packageName)
                        if (intent != null) {
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                            launched = true
                            break
                        }
                    }
                }
                if (launched) {
                    onResult("Opened ${action.target}.")
                    return true
                } else {
                    onResult("Sorry, I couldn't find the app ${action.target} installed on this device.")
                    return false
                }
            }
            "WEB_SEARCH" -> {
                val query = action.query ?: ""
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                onResult("Searching Google for $query.")
                return true
            }
            "YOUTUBE_SEARCH" -> {
                val query = action.query ?: ""
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                onResult("Searching YouTube for $query.")
                return true
            }
            "OPEN_SETTINGS" -> {
                val intent = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                onResult("Opening Settings.")
                return true
            }
            "TELL_TIME" -> {
                val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
                onResult("The current time is ${sdf.format(Date())}.")
                return true
            }
            "TELL_DATE" -> {
                val sdf = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault())
                onResult("Today is ${sdf.format(Date())}.")
                return true
            }
            "SAVE_MEMORY" -> {
                val category = action.target ?: "General"
                val content = action.message ?: ""
                repository.insertMemory(Memory(category = category, content = content))
                onResult(action.spokenResponse)
                return true
            }
            "REPLY_NOTIFICATION" -> {
                val replyText = action.message ?: ""
                val success = JarvisNotificationListener.replyToLastNotification(context, replyText)
                if (success) {
                    onResult("I've sent the reply, Aarav.")
                    return true
                } else {
                    onResult("Sorry Aarav, I couldn't find an active messaging notification to reply to.")
                    return false
                }
            }
            "CONVERSATION", "READ_MEMORY" -> {
                onResult(action.spokenResponse)
                return true
            }
            else -> {
                onResult(action.spokenResponse)
                return false
            }
        }
    }
}
