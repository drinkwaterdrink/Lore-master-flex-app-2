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

enum class TableReadExpansionGoal(val label: String) {
    FILL_GAPS("Fill gaps"),
    EXPAND_DEPTH("Deepen details"),
    CHECK_CONSISTENCY("Check consistency")
}

data class TableReadDraft(
    val id: String = UUID.randomUUID().toString(),
    val answers: Map<TableReadQuestion, String> = emptyMap(),
    val mode: TableReadMode = TableReadMode.QUICK,
    val lockedFields: Set<TableReadQuestion> = emptySet(),
    val aiSuggestions: Map<TableReadQuestion, String> = emptyMap(),
    val lastFollowUpQuestion: String = "",
    val targetCardId: String? = null,
    val expansionGoal: TableReadExpansionGoal = TableReadExpansionGoal.FILL_GAPS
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

    fun changedFieldsAgainst(existing: CharacterCardV2): Map<TableReadQuestion, Pair<String, String>> {
        val result = linkedMapOf<TableReadQuestion, Pair<String, String>>()
        for (field in TableReadQuestion.entries) {
            val before = fieldValueOn(existing, field)
            val rawAfter = answers[field] ?: continue
            val after = if (field == TableReadQuestion.NAME) rawAfter.trim() else rawAfter
            if (field == TableReadQuestion.NAME && after.isEmpty()) continue
            if (after != before) {
                result[field] = before to after
            }
        }
        return result
    }

    fun applyToExistingCard(
        existing: CharacterCardV2,
        approvedFields: Set<TableReadQuestion> = TableReadQuestion.entries.toSet()
    ): CharacterCardV2? {
        val changes = changedFieldsAgainst(existing).filterKeys { it in approvedFields }
        if (changes.isEmpty()) return null
        var updated = existing
        changes.forEach { (field, pair) ->
            val after = pair.second
            updated = when (field) {
                TableReadQuestion.NAME -> updated.copy(name = after)
                TableReadQuestion.ROLE -> updated.copy(roleTitle = after)
                TableReadQuestion.DESCRIPTION -> updated.copy(description = after)
                TableReadQuestion.PERSONALITY -> updated.copy(personality = after)
                TableReadQuestion.SCENARIO -> updated.copy(scenario = after)
                TableReadQuestion.GREETING -> updated.copy(firstMes = after)
                TableReadQuestion.VOICE -> updated.copy(voiceCadence = after)
                TableReadQuestion.AGENDA -> updated.copy(hiddenAgenda = after)
            }
        }
        return updated.copy(modificationDate = System.currentTimeMillis() / 1000L)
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
            .put("expansionGoal", expansionGoal.name)
        if (!targetCardId.isNullOrBlank()) {
            obj.put("targetCardId", targetCardId)
        }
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
        fun fieldValueOn(card: CharacterCardV2, field: TableReadQuestion): String = when (field) {
            TableReadQuestion.NAME -> card.name
            TableReadQuestion.ROLE -> card.roleTitle
            TableReadQuestion.DESCRIPTION -> card.description
            TableReadQuestion.PERSONALITY -> card.personality
            TableReadQuestion.SCENARIO -> card.scenario
            TableReadQuestion.GREETING -> card.firstMes
            TableReadQuestion.VOICE -> card.voiceCadence
            TableReadQuestion.AGENDA -> card.hiddenAgenda
        }

        fun fromExistingCard(
            card: CharacterCardV2,
            goal: TableReadExpansionGoal = TableReadExpansionGoal.FILL_GAPS
        ): TableReadDraft = TableReadDraft(
            id = card.id,
            answers = TableReadQuestion.entries.associateWith { fieldValueOn(card, it) },
            targetCardId = card.id,
            expansionGoal = goal
        )

        fun deserializeFromJson(raw: String): TableReadDraft? = runCatching {
            val obj = JSONObject(raw)
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val mode = obj.optString("mode")
                .takeIf { it.isNotBlank() }
                ?.let { rawMode -> runCatching { TableReadMode.valueOf(rawMode) }.getOrNull() }
                ?: TableReadMode.QUICK
            val targetCardId = obj.optString("targetCardId").takeIf { it.isNotBlank() }
            val expansionGoal = obj.optString("expansionGoal")
                .takeIf { it.isNotBlank() }
                ?.let { rawGoal -> runCatching { TableReadExpansionGoal.valueOf(rawGoal) }.getOrNull() }
                ?: TableReadExpansionGoal.FILL_GAPS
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
                lastFollowUpQuestion = followUp,
                targetCardId = targetCardId,
                expansionGoal = expansionGoal
            )
        }.getOrNull()
    }
}

enum class LorebookTableReadQuestion(val prompt: String, val label: String) {
    PREMISE("What is the core premise and central tension of this world?", "Premise"),
    WORLD_RULES("What hard rules, magic/tech limits, or physics govern this setting?", "World rules"),
    LOCATIONS("What key locations or landmarks anchor scenes?", "Locations"),
    FACTIONS("Who holds power, and what factions or groups collide?", "Factions"),
    SCENE_HOOKS("What opening hooks or dilemmas draw characters into action?", "Scene hooks"),
    PILLARS("List 2–5 story pillars (one per line) that define this lorebook.", "Story pillars"),
    STARTER_ENTRIES("List starter entry ideas (one per line) to seed into Forge.", "Starter entries"),
    TONE_AND_AVOID("What tone/atmosphere fits best, and what clichés should be avoided?", "Tone & avoid")
}

data class LorebookTableReadApproval(
    val includePremise: Boolean = true,
    val includeWorldRules: Boolean = true,
    val includeToneAndAvoid: Boolean = true,
    val approvedPillarIds: Set<String> = emptySet(),
    val approvedStarterIdeas: Set<String> = emptySet()
)

data class LorebookTableReadHandoff(
    val premiseSummary: String,
    val hardRules: String,
    val mustInclude: String,
    val vibes: String,
    val pillars: List<StoryPillar>,
    val starterIdeas: List<String>
) {
    fun defaultApproval(): LorebookTableReadApproval = LorebookTableReadApproval(
        includePremise = premiseSummary.isNotBlank(),
        includeWorldRules = hardRules.isNotBlank(),
        includeToneAndAvoid = vibes.isNotBlank(),
        approvedPillarIds = pillars.map { it.id }.toSet(),
        approvedStarterIdeas = starterIdeas.toSet()
    )

    fun filterApproved(approval: LorebookTableReadApproval): LorebookTableReadHandoff? {
        val keptPremise = if (approval.includePremise) premiseSummary else ""
        val keptRules = if (approval.includeWorldRules) hardRules else ""
        val keptVibes = if (approval.includeToneAndAvoid) vibes else ""
        val keptPillars = pillars.filter { it.id in approval.approvedPillarIds }
        val keptIdeas = starterIdeas.filter { it in approval.approvedStarterIdeas }
        if (keptPremise.isBlank() && keptRules.isBlank() && keptVibes.isBlank() &&
            keptPillars.isEmpty() && keptIdeas.isEmpty()
        ) {
            return null
        }
        return LorebookTableReadHandoff(
            premiseSummary = keptPremise,
            hardRules = keptRules,
            mustInclude = keptIdeas.joinToString(", "),
            vibes = keptVibes,
            pillars = keptPillars,
            starterIdeas = keptIdeas
        )
    }

    fun applyTo(world: UniverseProject): UniverseProject {
        val existingById = world.wizardState.storyPillars.map { it.id }.toSet()
        val existingByTitle = world.wizardState.storyPillars.map { it.title.lowercase() }.toSet()
        val mergedPillars = world.wizardState.storyPillars + pillars.filter {
            it.id !in existingById && it.title.lowercase() !in existingByTitle
        }
        val enabledModules = (world.forgeConfig.enabledModules + mergedPillars.map { it.targetModule }).toSet()
        return world.copy(
            wizardState = world.wizardState.copy(
                freeformScenario = premiseSummary.ifBlank { world.wizardState.freeformScenario },
                hardRules = hardRules.ifBlank { world.wizardState.hardRules },
                mustInclude = mustInclude.ifBlank { world.wizardState.mustInclude },
                vibes = vibes.ifBlank { world.wizardState.vibes },
                storyPillars = mergedPillars
            ),
            forgeConfig = world.forgeConfig.copy(enabledModules = enabledModules)
        )
    }
}

data class LorebookTableReadDraft(
    val id: String = UUID.randomUUID().toString(),
    val answers: Map<LorebookTableReadQuestion, String> = emptyMap(),
    val mode: TableReadMode = TableReadMode.QUICK,
    val lockedFields: Set<LorebookTableReadQuestion> = emptySet(),
    val aiSuggestions: Map<LorebookTableReadQuestion, String> = emptyMap(),
    val lastFollowUpQuestion: String = ""
) {
    fun toggleLock(field: LorebookTableReadQuestion): LorebookTableReadDraft {
        val nowLocked = field !in lockedFields
        return copy(
            lockedFields = if (nowLocked) lockedFields + field else lockedFields - field,
            aiSuggestions = if (nowLocked) aiSuggestions - field else aiSuggestions
        )
    }

    fun mergeAiSuggestions(proposed: Map<LorebookTableReadQuestion, String>, followUp: String = ""): LorebookTableReadDraft {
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

    fun acceptSuggestion(field: LorebookTableReadQuestion): LorebookTableReadDraft {
        if (field in lockedFields) return this
        val suggestion = aiSuggestions[field]?.takeIf { it.isNotBlank() } ?: return this
        return copy(
            answers = answers + (field to suggestion),
            aiSuggestions = aiSuggestions - field
        )
    }

    fun dismissSuggestion(field: LorebookTableReadQuestion): LorebookTableReadDraft =
        copy(aiSuggestions = aiSuggestions - field)

    fun toForgeHandoff(): LorebookTableReadHandoff? {
        val premise = answers[LorebookTableReadQuestion.PREMISE]?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        fun cleanLines(raw: String?): List<String> =
            raw.orEmpty()
                .lines()
                .map { it.trim().replaceFirst(Regex("^([-*•]|\\d+[.)])\\s*"), "").trim() }
                .filter { it.isNotBlank() }

        val explicitPillars = cleanLines(answers[LorebookTableReadQuestion.PILLARS]).mapIndexed { idx, line ->
            StoryPillar(
                id = "${id}_pillar_$idx",
                title = line.take(64),
                categoryHint = "PILLAR",
                content = line,
                targetModule = ForgeModule.FOUNDATION
            )
        }
        val pillars = explicitPillars.ifEmpty {
            listOfNotNull(
                answers[LorebookTableReadQuestion.WORLD_RULES]?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    StoryPillar(id = "${id}_rules", title = "World Rules", categoryHint = "RULES", content = it, targetModule = ForgeModule.FOUNDATION)
                },
                answers[LorebookTableReadQuestion.LOCATIONS]?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    StoryPillar(id = "${id}_locations", title = "Key Locations", categoryHint = "LOCATIONS", content = it, targetModule = ForgeModule.LOCATIONS)
                },
                answers[LorebookTableReadQuestion.FACTIONS]?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    StoryPillar(id = "${id}_factions", title = "Factions & Power", categoryHint = "FACTIONS", content = it, targetModule = ForgeModule.FACTIONS)
                },
                answers[LorebookTableReadQuestion.SCENE_HOOKS]?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    StoryPillar(id = "${id}_hooks", title = "Scene Hooks", categoryHint = "HOOKS", content = it, targetModule = ForgeModule.DYNAMICS)
                }
            )
        }
        val starterIdeas = cleanLines(answers[LorebookTableReadQuestion.STARTER_ENTRIES])
        val premiseSummary = buildString {
            appendLine(premise)
            answers[LorebookTableReadQuestion.LOCATIONS]?.trim()?.takeIf { it.isNotEmpty() }?.let {
                appendLine("\nLocations: $it")
            }
            answers[LorebookTableReadQuestion.FACTIONS]?.trim()?.takeIf { it.isNotEmpty() }?.let {
                appendLine("\nFactions: $it")
            }
            answers[LorebookTableReadQuestion.SCENE_HOOKS]?.trim()?.takeIf { it.isNotEmpty() }?.let {
                appendLine("\nScene hooks: $it")
            }
        }.trim()

        return LorebookTableReadHandoff(
            premiseSummary = premiseSummary,
            hardRules = answers[LorebookTableReadQuestion.WORLD_RULES]?.trim().orEmpty(),
            mustInclude = starterIdeas.joinToString(", "),
            vibes = answers[LorebookTableReadQuestion.TONE_AND_AVOID]?.trim().orEmpty(),
            pillars = pillars,
            starterIdeas = starterIdeas
        )
    }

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
        fun deserializeFromJson(raw: String): LorebookTableReadDraft? = runCatching {
            val obj = JSONObject(raw)
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val mode = obj.optString("mode")
                .takeIf { it.isNotBlank() }
                ?.let { rawMode -> runCatching { TableReadMode.valueOf(rawMode) }.getOrNull() }
                ?: TableReadMode.QUICK
            val answers = LorebookTableReadQuestion.entries
                .filter { obj.has(it.name) && !obj.isNull(it.name) }
                .associateWith { obj.optString(it.name) }
            val lockedFields = obj.optJSONArray("lockedFields")?.let { arr ->
                (0 until arr.length()).mapNotNull { idx ->
                    val name = arr.optString(idx)
                    LorebookTableReadQuestion.entries.find { it.name == name }
                }.toSet()
            } ?: emptySet()
            val aiSuggestions = obj.optJSONObject("aiSuggestions")?.let { sugObj ->
                LorebookTableReadQuestion.entries.mapNotNull { q ->
                    val v = sugObj.optString(q.name).trim()
                    if (v.isNotBlank()) q to v else null
                }.toMap()
            } ?: emptyMap()
            val followUp = obj.optString("lastFollowUpQuestion", "").trim()
            LorebookTableReadDraft(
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
