package com.example.model

data class OverviewSourceCitation(
    val entryUid: Int,
    val entryTitle: String,
    val quote: String
)

data class OverviewPillarProposal(
    val id: String,
    val title: String,
    val content: String,
    val targetModule: ForgeModule,
    val citations: List<OverviewSourceCitation> = emptyList()
)

data class WorldOverviewApproval(
    val includePremise: Boolean = true,
    val includeTone: Boolean = true,
    val includeHardRules: Boolean = true,
    val approvedPillarIds: Set<String> = emptySet()
)

data class WorldOverviewDraft(
    val worldId: String,
    val baseRevision: Long,
    val sourceLabel: String = "Local Book Analysis",
    val reviewedEntryCount: Int,
    val totalEntryCount: Int,
    val premise: String,
    val tone: String,
    val hardRules: String,
    val pillars: List<OverviewPillarProposal>,
    val unresolvedQuestions: List<String> = emptyList(),
    val citations: List<OverviewSourceCitation> = emptyList()
) {
    fun defaultApproval(): WorldOverviewApproval = WorldOverviewApproval(
        includePremise = premise.isNotBlank(),
        includeTone = tone.isNotBlank(),
        includeHardRules = hardRules.isNotBlank(),
        approvedPillarIds = pillars.map { it.id }.toSet()
    )

    /**
     * Applies only approved fields to [world.wizardState] and [world.forgeConfig].
     * Never modifies locked canon entities, lorebook entries, or character cards.
     * Returns null when no field would change (idempotent on retry).
     */
    fun applyApprovedTo(world: UniverseProject, approval: WorldOverviewApproval): UniverseProject? {
        val nextPremise = if (approval.includePremise && premise.isNotBlank()) premise.trim() else world.wizardState.freeformScenario
        val nextTone = if (approval.includeTone && tone.isNotBlank()) tone.trim() else world.wizardState.vibes
        val nextRules = if (approval.includeHardRules && hardRules.isNotBlank()) hardRules.trim() else world.wizardState.hardRules

        val existingById = world.wizardState.storyPillars.map { it.id }.toSet()
        val existingByTitle = world.wizardState.storyPillars.map { it.title.lowercase() }.toSet()
        val addedPillars = pillars
            .filter { it.id in approval.approvedPillarIds }
            .filter { it.id !in existingById && it.title.lowercase() !in existingByTitle }
            .map { p ->
                StoryPillar(
                    id = p.id,
                    title = p.title,
                    categoryHint = p.targetModule.name,
                    content = p.content,
                    targetModule = p.targetModule
                )
            }
        val mergedPillars = world.wizardState.storyPillars + addedPillars
        val nextModules = (world.forgeConfig.enabledModules + mergedPillars.map { it.targetModule }).toSet()

        val updated = world.copy(
            wizardState = world.wizardState.copy(
                freeformScenario = nextPremise,
                vibes = nextTone,
                hardRules = nextRules,
                storyPillars = mergedPillars
            ),
            forgeConfig = world.forgeConfig.copy(enabledModules = nextModules)
        )
        return updated.takeUnless { it == world }
    }
}

object WorldOverviewExtractor {
    fun firstQuote(entry: STEntry, maxChars: Int = 140): String {
        val line = entry.content
            .lines()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() && !it.startsWith("----") && !it.startsWith("---") }
            .orEmpty()
        return if (line.length > maxChars) line.take(maxChars).trimEnd() + "…" else line
    }

    fun buildLocalOverview(project: UniverseProject, maxEntries: Int = 80): WorldOverviewDraft {
        val allEntries = project.lorebook.entries
        val eligible = allEntries.filter { !it.disable && !it.isSectionDivider() && it.content.isNotBlank() }
        val sampled = eligible.take(maxEntries)

        fun toCitation(entry: STEntry): OverviewSourceCitation = OverviewSourceCitation(
            entryUid = entry.uid,
            entryTitle = entry.comment.ifBlank { "Entry #${entry.uid}" },
            quote = firstQuote(entry)
        )

        val grouped = sampled.groupBy { it.classifyType() }
        val pillars = mutableListOf<OverviewPillarProposal>()
        fun addPillar(
            idSuffix: String,
            title: String,
            module: ForgeModule,
            bucket: List<STEntry>
        ) {
            if (bucket.isEmpty() || pillars.size >= 5) return
            val cited = bucket.take(3).map(::toCitation)
            val summary = cited.joinToString("; ") { "${it.entryTitle}: ${it.quote.take(90)}" }
            pillars.add(
                OverviewPillarProposal(
                    id = "overview_${project.id}_$idSuffix",
                    title = title,
                    content = summary,
                    targetModule = module,
                    citations = cited
                )
            )
        }

        addPillar("rules", "World Rules & Constraints", ForgeModule.FOUNDATION, grouped[EntryTemplateType.WORLD_RULE].orEmpty())
        addPillar("factions", "Factions & Power Blocs", ForgeModule.FACTIONS, grouped[EntryTemplateType.FACTION].orEmpty())
        addPillar("locations", "Key Locations & Landmarks", ForgeModule.LOCATIONS, grouped[EntryTemplateType.LOCATION].orEmpty())
        addPillar("cast", "Notable Figures & Cast", ForgeModule.CHARACTERS, grouped[EntryTemplateType.CHARACTER].orEmpty())
        val dynamicsBucket = (grouped[EntryTemplateType.SCENE_EVENT].orEmpty() +
            grouped[EntryTemplateType.DYNAMIC_TRIGGER].orEmpty() +
            grouped[EntryTemplateType.CONCEPT].orEmpty())
        addPillar("dynamics", "Concepts & Active Dynamics", ForgeModule.DYNAMICS, dynamicsBucket)

        val topCitations = sampled.take(5).map(::toCitation)
        val premise = buildString {
            if (project.description.isNotBlank()) {
                append(project.description.trim())
            } else {
                append("${project.name} (${project.genre}) with ${eligible.size} active lorebook entries.")
            }
            if (topCitations.isNotEmpty() && project.description.isBlank()) {
                append(" Core topics include: ")
                append(topCitations.joinToString(", ") { it.entryTitle })
                append(".")
            }
        }
        val tone = listOf(project.genre, project.wizardState.vibes)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(" · ")
        val rulesEntries = grouped[EntryTemplateType.WORLD_RULE].orEmpty().take(4)
        val hardRules = if (rulesEntries.isNotEmpty()) {
            rulesEntries.joinToString("\n") { "- ${it.comment.ifBlank { "Entry #${it.uid}" }}: ${firstQuote(it, 120)}" }
        } else {
            project.wizardState.hardRules
        }

        val questions = mutableListOf<String>()
        val unkeyed = eligible.filter { !it.constant && it.key.isEmpty() }
        if (unkeyed.isNotEmpty()) {
            questions.add("${unkeyed.size} active non-constant entry(s) have no trigger keys (e.g., ${unkeyed.take(2).joinToString { "#${it.uid}" }}).")
        }
        val thin = eligible.filter { it.content.trim().length < 40 }
        if (thin.isNotEmpty()) {
            questions.add("${thin.size} entry(s) are very short (<40 chars) and may need expansion or confirmation.")
        }
        if (eligible.size > sampled.size) {
            questions.add("Coverage capped at ${sampled.size}/${eligible.size} eligible entries in this pass.")
        }

        return WorldOverviewDraft(
            worldId = project.id,
            baseRevision = project.revision,
            sourceLabel = "Local Book Analysis",
            reviewedEntryCount = sampled.size,
            totalEntryCount = eligible.size,
            premise = premise,
            tone = tone,
            hardRules = hardRules,
            pillars = pillars,
            unresolvedQuestions = questions,
            citations = topCitations
        )
    }
}
