package com.example.model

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
