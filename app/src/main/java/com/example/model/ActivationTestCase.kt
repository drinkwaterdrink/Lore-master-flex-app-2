package com.example.model

import com.example.domain.ActivationSimulatorEngine
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class PromptAssemblySection(
    val uid: Int,
    val title: String,
    val origin: String,
    val triggerRule: String,
    val placement: String,
    val estimatedTokens: Int,
    val overBudget: Boolean
)

data class PromptAssemblyExclusion(
    val uid: Int,
    val title: String,
    val reason: String,
    val estimatedTokens: Int
)

data class PromptAssemblyTrace(
    val label: String = "Local Simulation Trace",
    val sampleInput: String,
    val seed: Long,
    val totalEstimatedTokens: Int,
    val tokenBudget: Int,
    val sections: List<PromptAssemblySection>,
    val excluded: List<PromptAssemblyExclusion>
) {
    companion object {
        private fun placementFor(entry: STEntry): String {
            val base = "Pos ${entry.position} · Order ${entry.order}"
            return if (entry.position == 4) "$base · @Depth ${entry.depth}" else base
        }

        fun fromSimulation(
            result: SimulationResult,
            seed: Long = 0L,
            label: String = "Local Simulation Trace"
        ): PromptAssemblyTrace {
            var cumulative = 0
            val sections = mutableListOf<PromptAssemblySection>()
            result.constantEntries.forEach { entry ->
                val tokens = entry.estimateTokens()
                cumulative += tokens
                sections.add(
                    PromptAssemblySection(
                        uid = entry.uid,
                        title = entry.comment.ifBlank { "Entry #${entry.uid}" },
                        origin = "Constant",
                        triggerRule = "Always injected (constant = true)",
                        placement = placementFor(entry),
                        estimatedTokens = tokens,
                        overBudget = cumulative > result.tokenBudget
                    )
                )
            }
            result.activatedSteps.forEach { step ->
                val entry = step.entry
                val tokens = entry.estimateTokens()
                cumulative += tokens
                val origin = if (step.depthLevel == 0) {
                    "Direct (Depth 0)"
                } else {
                    "Recursive (Depth ${step.depthLevel})"
                }
                sections.add(
                    PromptAssemblySection(
                        uid = entry.uid,
                        title = entry.comment.ifBlank { "Entry #${entry.uid}" },
                        origin = origin,
                        triggerRule = "Matched '${step.matchedKeyword}' via ${step.triggeredBySource}",
                        placement = placementFor(entry),
                        estimatedTokens = tokens,
                        overBudget = cumulative > result.tokenBudget
                    )
                )
            }
            val excluded = result.suppressedEntries.map { sup ->
                PromptAssemblyExclusion(
                    uid = sup.entry.uid,
                    title = sup.entry.comment.ifBlank { "Entry #${sup.entry.uid}" },
                    reason = sup.reason,
                    estimatedTokens = sup.entry.estimateTokens()
                )
            }
            return PromptAssemblyTrace(
                label = label,
                sampleInput = result.sampleInput,
                seed = seed,
                totalEstimatedTokens = cumulative,
                tokenBudget = result.tokenBudget,
                sections = sections,
                excluded = excluded
            )
        }
    }
}

data class ActivationTestRunResult(
    val testCase: SavedActivationTestCase,
    val passed: Boolean,
    val missingExpectedUids: List<Int>,
    val unexpectedBlockedUids: List<Int>,
    val missingFromWorldUids: List<Int>,
    val exceededTokenCeiling: Boolean,
    val trace: PromptAssemblyTrace,
    val summary: String
)

data class SavedActivationTestCase(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val sampleInput: String,
    val maxRecursionDepth: Int = 3,
    val isGreetingTurn: Boolean = false,
    val seed: Long = 0L,
    val expectedActivatedUids: List<Int> = emptyList(),
    val expectedBlockedUids: List<Int> = emptyList(),
    val maxTokenCeiling: Int? = null
) {
    fun evaluate(project: UniverseProject, seedOverride: Long? = null): ActivationTestRunResult {
        val effectiveSeed = seedOverride ?: seed
        val sim = ActivationSimulatorEngine.simulateActivation(
            project = project,
            sampleInput = sampleInput,
            maxRecursionDepth = maxRecursionDepth,
            isGreetingTurn = isGreetingTurn,
            seed = effectiveSeed
        )
        val trace = PromptAssemblyTrace.fromSimulation(
            result = sim,
            seed = effectiveSeed,
            label = "Test Trace · $name"
        )
        val allWorldUids = project.lorebook.entries.map { it.uid }.toSet()
        val activatedUids = (sim.constantEntries.map { it.uid } + sim.activatedSteps.map { it.entry.uid }).toSet()
        val missingFromWorldUids = (expectedActivatedUids + expectedBlockedUids)
            .distinct()
            .filter { it !in allWorldUids }
        val missingExpectedUids = expectedActivatedUids.filter { it in allWorldUids && it !in activatedUids }
        val unexpectedBlockedUids = expectedBlockedUids.filter { it in allWorldUids && it in activatedUids }
        val exceededTokenCeiling = maxTokenCeiling != null && trace.totalEstimatedTokens > maxTokenCeiling
        val passed = missingFromWorldUids.isEmpty() &&
            missingExpectedUids.isEmpty() &&
            unexpectedBlockedUids.isEmpty() &&
            !exceededTokenCeiling

        val summary = if (passed) {
            "PASS · ${activatedUids.size} active · ~${trace.totalEstimatedTokens}t (seed $effectiveSeed)"
        } else {
            val parts = mutableListOf<String>()
            if (missingExpectedUids.isNotEmpty()) parts.add("missed ${missingExpectedUids.joinToString { "#$it" }}")
            if (unexpectedBlockedUids.isNotEmpty()) parts.add("unexpectedly fired ${unexpectedBlockedUids.joinToString { "#$it" }}")
            if (missingFromWorldUids.isNotEmpty()) parts.add("missing entries ${missingFromWorldUids.joinToString { "#$it" }}")
            if (exceededTokenCeiling) parts.add("exceeded ${maxTokenCeiling}t ceiling (~${trace.totalEstimatedTokens}t)")
            "FAIL · ${parts.joinToString(" · ")} (tap for trace)"
        }

        return ActivationTestRunResult(
            testCase = this,
            passed = passed,
            missingExpectedUids = missingExpectedUids,
            unexpectedBlockedUids = unexpectedBlockedUids,
            missingFromWorldUids = missingFromWorldUids,
            exceededTokenCeiling = exceededTokenCeiling,
            trace = trace,
            summary = summary
        )
    }

    companion object {
        fun serializeListToJson(cases: List<SavedActivationTestCase>): String {
            val arr = JSONArray()
            cases.forEach { tc ->
                val obj = JSONObject()
                    .put("id", tc.id)
                    .put("name", tc.name)
                    .put("sampleInput", tc.sampleInput)
                    .put("maxRecursionDepth", tc.maxRecursionDepth)
                    .put("isGreetingTurn", tc.isGreetingTurn)
                    .put("seed", tc.seed)
                    .put("expectedActivatedUids", JSONArray(tc.expectedActivatedUids))
                    .put("expectedBlockedUids", JSONArray(tc.expectedBlockedUids))
                if (tc.maxTokenCeiling != null) {
                    obj.put("maxTokenCeiling", tc.maxTokenCeiling)
                }
                arr.put(obj)
            }
            return arr.toString()
        }

        fun deserializeListFromJson(raw: String): List<SavedActivationTestCase> = runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val name = obj.optString("name").trim()
                if (name.isEmpty()) return@mapNotNull null
                val activated = obj.optJSONArray("expectedActivatedUids")?.let { list ->
                    (0 until list.length()).mapNotNull { i -> list.optInt(i, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE } }
                }.orEmpty()
                val blocked = obj.optJSONArray("expectedBlockedUids")?.let { list ->
                    (0 until list.length()).mapNotNull { i -> list.optInt(i, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE } }
                }.orEmpty()
                val ceiling = if (obj.has("maxTokenCeiling") && !obj.isNull("maxTokenCeiling")) {
                    obj.optInt("maxTokenCeiling")
                } else null
                SavedActivationTestCase(
                    id = obj.optString("id").takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
                    name = name,
                    sampleInput = obj.optString("sampleInput"),
                    maxRecursionDepth = obj.optInt("maxRecursionDepth", 3).coerceIn(0, 5),
                    isGreetingTurn = obj.optBoolean("isGreetingTurn", false),
                    seed = obj.optLong("seed", 0L),
                    expectedActivatedUids = activated,
                    expectedBlockedUids = blocked,
                    maxTokenCeiling = ceiling
                )
            }
        }.getOrDefault(emptyList())
    }
}
