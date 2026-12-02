package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiWritingAssistant"

enum class AiTone(val displayName: String, val guidance: String) {
    EXECUTIVE("Executive", "Authoritative, strategic, senior leadership voice without buzzwords."),
    IMPACT("Impact-Focused", "Quantifiable outcomes, strong action verbs, clear business value."),
    CONCISE("Concise", "Crisp, high-signal phrasing ideal for rapid recruiter scanning.")
}

sealed interface AiPolishState {
    data object Idle : AiPolishState
    data object Loading : AiPolishState
    data class SummarySuggestions(val options: List<String>) : AiPolishState
    data class BulletSuggestions(val bullets: List<String>) : AiPolishState
    data class Error(val message: String) : AiPolishState
}

class AiWritingAssistant {

    private val summarySchema = Schema.obj(
        properties = mapOf(
            "options" to Schema.array(
                items = Schema.string(description = "A polished 2-3 sentence CV professional summary"),
                description = "Three distinct summary variations matching the requested tone"
            )
        )
    )

    private val bulletsSchema = Schema.obj(
        properties = mapOf(
            "bullets" to Schema.array(
                items = Schema.string(description = "A single impactful resume bullet point without leading bullet symbols"),
                description = "3 to 5 polished, action-verb-led resume bullet points"
            )
        )
    )

    private val summaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = summarySchema
                temperature = 0.6f
            }
        )
    }

    private val bulletsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = bulletsSchema
                temperature = 0.55f
            }
        )
    }

    suspend fun draftSummaries(
        fullName: String,
        headline: String,
        skills: List<String>,
        existingSummary: String,
        recentRoles: List<String>,
        tone: AiTone
    ): Result<List<String>> {
        return try {
            val prompt = buildString {
                appendLine("Write 3 tailored CV professional summary options (each 2-3 crisp sentences, first-person implied without using 'I' or pronouns).")
                appendLine("Tone: ${tone.displayName} - ${tone.guidance}")
                if (headline.isNotBlank()) appendLine("Target Role / Headline: $headline")
                if (fullName.isNotBlank()) appendLine("Candidate Name (context only): $fullName")
                if (recentRoles.isNotEmpty()) appendLine("Recent Roles: ${recentRoles.joinToString(", ")}")
                if (skills.isNotEmpty()) appendLine("Core Skills: ${skills.take(10).joinToString(", ")}")
                if (existingSummary.isNotBlank()) appendLine("Existing Draft to Improve: $existingSummary")
                appendLine("Do not invent fake employers, degrees, or fabricated metrics.")
            }
            val response = withTimeout(60_000L) {
                summaryModel.generateContent(prompt)
            }
            val jsonString = response.text
                ?: return Result.failure(IllegalStateException("AI returned an empty response."))
            val json = JSONObject(jsonString)
            val arr = json.getJSONArray("options")
            val options = (0 until arr.length())
                .map { arr.getString(it).trim() }
                .filter { it.isNotBlank() }
            if (options.isEmpty()) {
                Result.failure(IllegalStateException("No summary options were returned."))
            } else {
                Result.success(options)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Summary generation timed out", e)
            Result.failure(IllegalStateException("AI request timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Summary generation failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Unable to polish summary right now."))
        }
    }

    suspend fun polishExperienceBullets(
        role: String,
        company: String,
        rawBullets: List<String>,
        tone: AiTone
    ): Result<List<String>> {
        return try {
            val prompt = buildString {
                appendLine("Transform or polish the following work experience notes into 3 to 5 crisp, high-impact resume bullet points.")
                appendLine("Start each bullet with a strong past-tense (or present-tense if ongoing) action verb.")
                appendLine("Do NOT include leading bullet symbols like '-', '*', or '•'.")
                appendLine("Tone: ${tone.displayName} - ${tone.guidance}")
                if (role.isNotBlank()) appendLine("Role: $role")
                if (company.isNotBlank()) appendLine("Company: $company")
                if (rawBullets.isNotEmpty()) {
                    appendLine("Candidate Notes / Draft Bullets:")
                    rawBullets.forEach { appendLine("- $it") }
                } else {
                    appendLine("No draft bullets provided; craft realistic core responsibility bullets for this role title without fabricating specific revenue numbers.")
                }
            }
            val response = withTimeout(60_000L) {
                bulletsModel.generateContent(prompt)
            }
            val jsonString = response.text
                ?: return Result.failure(IllegalStateException("AI returned an empty response."))
            val json = JSONObject(jsonString)
            val arr = json.getJSONArray("bullets")
            val bullets = (0 until arr.length())
                .map { arr.getString(it).trim().trimStart('-', '•', '*', ' ') }
                .filter { it.isNotBlank() }
            if (bullets.isEmpty()) {
                Result.failure(IllegalStateException("No bullet points were returned."))
            } else {
                Result.success(bullets)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Bullet polishing timed out", e)
            Result.failure(IllegalStateException("AI request timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Bullet polishing failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Unable to polish bullets right now."))
        }
    }
}
