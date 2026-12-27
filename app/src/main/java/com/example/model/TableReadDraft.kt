package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class TableReadMode(val label: String) {
    QUICK("Quick"),
    DEEP("Deep")
}

enum class TableReadQuestion(val prompt: String, val label: String) {
    NAME("What should this character be called?", "Name"),
    ROLE("What role do they play in this world?", "Role"),
    DESCRIPTION("What should someone notice when they meet this character?", "Description"),
    PERSONALITY("What do they want, and how do they act under pressure?", "Personality"),
    SCENARIO("Where and under what circumstances does the scene begin?", "Scenario"),
    GREETING("How does the character open the conversation?", "First message"),
    VOICE("What does their voice sound like? You can include an example line.", "Voice"),
    AGENDA("What do they want to keep private?", "Hidden agenda")
}

data class TableReadDraft(
    val id: String = UUID.randomUUID().toString(),
    val answers: Map<TableReadQuestion, String> = emptyMap(),
    val mode: TableReadMode = TableReadMode.QUICK,
    val lockedFields: Set<TableReadQuestion> = emptySet(),
    val aiSuggestions: Map<TableReadQuestion, String> = emptyMap(),
    val lastFollowUpQuestion: String = ""
) {
    fun toCard(): CharacterCardV2? {
        val name = answers[TableReadQuestion.NAME]?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return CharacterCardV2(
            id = id,
            name = name,
            roleTitle = answers[TableReadQuestion.ROLE].orEmpty(),
            description = answers[TableReadQuestion.DESCRIPTION].orEmpty(),
            personality = answers[TableReadQuestion.PERSONALITY].orEmpty(),
            scenario = answers[TableReadQuestion.SCENARIO].orEmpty(),
            firstMes = answers[TableReadQuestion.GREETING].orEmpty(),
            voiceCadence = answers[TableReadQuestion.VOICE].orEmpty(),
            hiddenAgenda = answers[TableReadQuestion.AGENDA].orEmpty()
        )
    }

    fun toggleLock(field: TableReadQuestion): TableReadDraft {
        val nowLocked = field !in lockedFields
        return copy(
            lockedFields = if (nowLocked) lockedFields + field else lockedFields - field,
            aiSuggestions = if (nowLocked) aiSuggestions - field else aiSuggestions
        )
    }

    fun mergeAiSuggestions(proposed: Map<TableReadQuestion, String>, followUp: String = ""): TableReadDraft {
        val filtered = proposed.entries
            .filter { (field, value) ->
                field !in lockedFields && answers[field].isNullOrBlank() && value.isNotBlank()
            }
            .associate { (field, value) -> field to value.trim() }
        return copy(
            aiSuggestions = aiSuggestions + filtered,
            lastFollowUpQuestion = followUp.trim().ifBlank { lastFollowUpQuestion }
        )
    }

    fun acceptSuggestion(field: TableReadQuestion): TableReadDraft {
        if (field in lockedFields) return this
        val suggestion = aiSuggestions[field]?.takeIf { it.isNotBlank() } ?: return this
        return copy(
            answers = answers + (field to suggestion),
            aiSuggestions = aiSuggestions - field
        )
    }

    fun dismissSuggestion(field: TableReadQuestion): TableReadDraft =
        copy(aiSuggestions = aiSuggestions - field)

    fun serializeToJson(): String {
        val obj = JSONObject()
            .put("id", id)
            .put("mode", mode.name)
        answers.forEach { (question, answer) -> obj.put(question.name, answer) }
        if (lockedFields.isNotEmpty()) {
            obj.put("lockedFields", JSONArray(lockedFields.map { it.name }))
        }
        if (aiSuggestions.isNotEmpty()) {
            val suggestionsObj = JSONObject()
            aiSuggestions.forEach { (question, value) -> suggestionsObj.put(question.name, value) }
            obj.put("aiSuggestions", suggestionsObj)
        }
        if (lastFollowUpQuestion.isNotBlank()) {
            obj.put("lastFollowUpQuestion", lastFollowUpQuestion)
        }
        return obj.toString()
    }

    companion object {
        fun deserializeFromJson(raw: String): TableReadDraft? = runCatching {
            val obj = JSONObject(raw)
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val mode = obj.optString("mode")
                .takeIf { it.isNotBlank() }
                ?.let { rawMode -> runCatching { TableReadMode.valueOf(rawMode) }.getOrNull() }
                ?: TableReadMode.QUICK
            val answers = TableReadQuestion.entries
                .filter { obj.has(it.name) && !obj.isNull(it.name) }
                .associateWith { obj.optString(it.name) }
            val lockedFields = obj.optJSONArray("lockedFields")?.let { arr ->
                (0 until arr.length()).mapNotNull { idx ->
                    val name = arr.optString(idx)
                    TableReadQuestion.entries.find { it.name == name }
                }.toSet()
            } ?: emptySet()
            val aiSuggestions = obj.optJSONObject("aiSuggestions")?.let { sugObj ->
                TableReadQuestion.entries.mapNotNull { q ->
                    val v = sugObj.optString(q.name).trim()
                    if (v.isNotBlank()) q to v else null
                }.toMap()
            } ?: emptyMap()
            val followUp = obj.optString("lastFollowUpQuestion", "").trim()
            TableReadDraft(
                id = id,
                answers = answers,
                mode = mode,
                lockedFields = lockedFields,
                aiSuggestions = aiSuggestions,
                lastFollowUpQuestion = followUp
            )
        }.getOrNull()
    }
}
