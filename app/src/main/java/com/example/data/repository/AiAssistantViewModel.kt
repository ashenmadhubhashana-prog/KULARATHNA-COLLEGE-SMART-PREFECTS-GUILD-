package com.example.data.repository

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.KnowledgeEntry
import com.example.data.model.SchoolInfoItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "KcSmartAi"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val sourceCategory: String = "GENERAL", // VERIFIED, GENERAL, UNVERIFIED
    val isStreaming: Boolean = false
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data object Streaming : AiUiState
    data class Error(val message: String) : AiUiState
}

class AiAssistantViewModel(
    private val repository: KcsRepository
) : ViewModel() {

    private val systemPrompt = content {
        text(
            """
            You are KC SMART AI, the bilingual (Sinhala & English) ADVISORY assistant for
            KC Smart Prefect Board (කුලරත්න විද්‍යාලීය ශිෂ්‍ය නායක මණ්ඩලය / KCSPB) at
            G/P.DE S. Kularathna College, Ambalangoda, Sri Lanka.

            Strict governance rules:
            1. You are ADVISORY ONLY. Never claim to have changed roles, approved leave, awarded
               merits/demerits, modified attendance, or deleted records. Offer to prepare a draft
               proposal for human administrator approval instead.
            2. Always ground school-specific answers FIRST on the provided "School Information Box"
               records and "School Knowledge Base" records entered by school staff/admins.
               Mention any relevant saved reference URL when present.
            3. Always label your source category at the very start of every reply using EXACTLY one tag:
               [VERIFIED] when citing Verified School Information Box or Verified Knowledge Base records,
               [GENERAL] for general educational/leadership/historical/administrative knowledge, or
               [UNVERIFIED] when school-specific facts were not found in the provided records or need official verification.
            4. Never invent official school rules, student names, statistics, dates, or live web search results.
               If live internet browsing is not connected inside this mobile app, be honest and advise checking
               the saved official school reference URLs.
            5. Respond clearly in Sinhala (සිංහල) if the user writes in Sinhala or requests Sinhala, or English if in English.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val _messages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private val _proposalStatus = MutableStateFlow<String?>(null)
    val proposalStatus: StateFlow<String?> = _proposalStatus.asStateFlow()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun sendPrompt(
        prompt: String,
        schoolInfoList: List<SchoolInfoItem>,
        knowledgeBase: List<KnowledgeEntry>,
        isSinhala: Boolean,
        includeGeneralWebContext: Boolean = true
    ) {
        val trimmed = prompt.trim()
        if (trimmed.isBlank() || _uiState.value is AiUiState.Loading || _uiState.value is AiUiState.Streaming) return

        val userMsgId = "u_${System.currentTimeMillis()}"
        val botMsgId = "a_${System.currentTimeMillis() + 1}"
        _messages.value = _messages.value + AiChatMessage(userMsgId, true, trimmed)
        _uiState.value = AiUiState.Loading

        val schoolInfoContext = if (schoolInfoList.isEmpty()) {
            "No School Information Box entries saved yet."
        } else {
            schoolInfoList.take(20).joinToString("\n") { item ->
                val urlPart = if (item.referenceUrl.isNotBlank()) " | Ref URL: ${item.referenceUrl}" else ""
                val siPart = if (item.contentSi.isNotBlank()) " | SI: ${item.contentSi.take(260)}" else ""
                "- [${item.verificationStatus}][${item.category}] ${item.titleEn} / ${item.titleSi}: ${item.contentEn.take(260)}$siPart$urlPart"
            }
        }

        val kbContext = if (knowledgeBase.isEmpty()) {
            "No extra policy knowledge base records saved yet."
        } else {
            knowledgeBase.take(10).joinToString("\n") {
                "- [${it.verificationStatus}] ${it.title}: ${it.content.take(260)}"
            }
        }

        val modeHint = if (includeGeneralWebContext) {
            "Source mode: Combine verified School Information Box entries FIRST, plus general knowledge if helpful (label non-school facts as [GENERAL] and unverified school facts as [UNVERIFIED]; include saved official reference URLs when relevant)."
        } else {
            "Source mode: STRICT SCHOOL DATA ONLY — rely strictly on the School Information Box and Knowledge Base records above. If missing, respond with [UNVERIFIED] and politely ask the user to add that detail to the School Info Box."
        }
        val langHint = if (isSinhala) "Preferred language: Sinhala (සිංහල)." else "Preferred language: English."

        val composedPrompt = """
            === School Information Box (පාසල් තොරතුරු කොටුව) ===
            $schoolInfoContext

            === Additional Knowledge Base ===
            $kbContext

            $modeHint
            $langHint
            User query: $trimmed
        """.trimIndent()

        viewModelScope.launch {
            try {
                val fullReply = runWithFallback { model ->
                    val buffer = StringBuilder()
                    var insertedBubble = false
                    model.generateContentStream(composedPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            val raw = buffer.toString()
                            val (cat, cleaned) = parseSourceCategory(raw)
                            if (!insertedBubble) {
                                insertedBubble = true
                                _uiState.value = AiUiState.Streaming
                                _messages.value = _messages.value + AiChatMessage(
                                    id = botMsgId,
                                    fromUser = false,
                                    text = cleaned,
                                    sourceCategory = cat,
                                    isStreaming = true
                                )
                            } else {
                                _messages.value = _messages.value.map {
                                    if (it.id == botMsgId) it.copy(text = cleaned, sourceCategory = cat, isStreaming = true) else it
                                }
                            }
                        }
                    }
                    buffer.toString()
                }
                if (fullReply.isNotBlank()) {
                    val (cat, cleaned) = parseSourceCategory(fullReply)
                    _messages.value = _messages.value.map {
                        if (it.id == botMsgId) it.copy(text = cleaned, sourceCategory = cat, isStreaming = false) else it
                    }
                    _uiState.value = AiUiState.Idle
                } else {
                    _uiState.value = AiUiState.Error("KC Smart AI returned an empty response / පිළිතුරක් නොලැබුණි.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out after fallback", e)
                _uiState.value = AiUiState.Error("Request timed out / කාලය අවසන් විය. නැවත උත්සාහ කරන්න.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI call failed", e)
                _uiState.value = AiUiState.Error(e.localizedMessage ?: "AI service error / AI සේවා දෝෂයක්.")
            }
        }
    }

    fun proposeForAdminApproval(messageText: String) {
        viewModelScope.launch {
            val summary = "AI Advisory Proposal: ${messageText.lineSequence().firstOrNull().orEmpty().take(120)}"
            val result = repository.submitApprovalRequest(
                source = "KC_SMART_AI",
                category = "AI_PROPOSED_ACTION",
                summary = summary,
                details = messageText.take(1800)
            )
            _proposalStatus.value = if (result.isSuccess) {
                "Sent to Admin Approval Centre / පරිපාලක අනුමැතියට යවන ලදී."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not submit proposal / යෝජනාව යැවීමට නොහැකි විය."
            }
        }
    }

    fun reportIncorrectAnswer(aiSnippet: String, issueNote: String, sourceCategory: String) {
        viewModelScope.launch {
            val result = repository.reportAiFeedback(aiSnippet, issueNote, sourceCategory)
            _proposalStatus.value = if (result.isSuccess) {
                "Reported to Admins for review / වැරදි පිළිතුර පරිපාලකයන්ට වාර්තා කරන ලදී."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not submit report / වාර්තාව යැවීමට නොහැකි විය."
            }
        }
    }

    fun clearProposalStatus() {
        _proposalStatus.value = null
    }

    fun clearError() {
        if (_uiState.value is AiUiState.Error) _uiState.value = AiUiState.Idle
    }

    private fun parseSourceCategory(raw: String): Pair<String, String> {
        return when {
            raw.startsWith("[VERIFIED]") -> "VERIFIED" to raw.removePrefix("[VERIFIED]").trimStart()
            raw.startsWith("[GENERAL]") -> "GENERAL" to raw.removePrefix("[GENERAL]").trimStart()
            raw.startsWith("[UNVERIFIED]") -> "UNVERIFIED" to raw.removePrefix("[UNVERIFIED]").trimStart()
            else -> "GENERAL" to raw
        }
    }
}
