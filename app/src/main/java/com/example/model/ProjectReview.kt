package com.example.model

import java.util.UUID

enum class ReviewOrigin(val label: String) {
    ARCHITECT("World Architect"),
    TABLE_READ("Table Read"),
    AUDIT("Audit"),
    ORGANIZATION("Organization"),
    OVERVIEW("World Overview"),
    WRITING_STUDIO("Writing Studio"),
    TIMELINE("Canon Timeline"),
    FORGE("AI Forge"),
    CHECKPOINT("World History"),
    IMPORT("Smart Import"),
    EXPORT("Export")
}

enum class ReviewOutcome(val label: String) {
    APPLIED("Applied"),
    FAILED("Failed"),
    CONFLICT("Conflict")
}

/** Durable record of a review decision or blocked mutation for a world. */
data class ProjectReviewReceipt(
    val id: String = UUID.randomUUID().toString(),
    val worldId: String,
    val origin: ReviewOrigin,
    val outcome: ReviewOutcome,
    val summary: String,
    val targetIds: List<String> = emptyList(),
    val baseRevision: Long,
    val resultRevision: Long? = null,
    val itemCount: Int = 1,
    val errorDetail: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/** The world state shown when the author reviewed a change. */
data class ProjectReviewBase(val worldId: String, val revision: Long) {
    constructor(project: UniverseProject) : this(project.id, project.revision)

    fun matches(project: UniverseProject): Boolean =
        worldId == project.id && revision == project.revision

    /** Prepare the full selection before any edit reaches storage or undo history. */
    fun <T> prepare(
        project: UniverseProject,
        changes: List<T>,
        transform: (UniverseProject, T) -> UniverseProject?
    ): UniverseProject? {
        if (!matches(project) || changes.isEmpty()) return null
        var candidate = project
        for (change in changes) {
            val next = transform(candidate, change) ?: return null
            if (!matches(next) || next == candidate) return null
            candidate = next
        }
        return candidate.takeUnless { it == project }
    }
}
