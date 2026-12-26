package com.example.data

import android.content.Context
import com.example.model.UniverseProject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap

enum class SaveStatus {
    IDLE,
    SAVING,
    SAVED,
    FAILED
}

data class ProjectSaveState(
    val projectId: String,
    val localRevision: Long,
    val durableRevision: Long,
    val status: SaveStatus,
    val lastError: String? = null
)

/**
 * Coordinates persistent saves across multiple universes independently (F-15).
 * - Cancelling or modifying Project B never cancels pending saves for Project A.
 * - Older pending revisions of the same project coalesce into the latest revision.
 * - Performs all JSON serialization, disk checkpoints, and Room writes strictly on Dispatchers.IO
 *   so large 200+ entry lorebooks never block the UI thread.
 */
class ProjectSaveCoordinator(
    private val context: Context,
    private val repository: UniverseRepository,
    private val scope: CoroutineScope
) {
    private val projectJobs = ConcurrentHashMap<String, Job>()
    private val pendingRevisions = ConcurrentHashMap<String, Long>()

    private val _saveStates = MutableStateFlow<Map<String, ProjectSaveState>>(emptyMap())
    val saveStates: StateFlow<Map<String, ProjectSaveState>> = _saveStates.asStateFlow()

    fun scheduleSave(
        project: UniverseProject,
        revision: Long,
        immediate: Boolean = false,
        onDurableAcknowledged: ((Long) -> Unit)? = null
    ) {
        val projectId = project.id
        pendingRevisions[projectId] = revision

        _saveStates.update { current ->
            val existing = current[projectId]
            val updated = ProjectSaveState(
                projectId = projectId,
                localRevision = revision,
                durableRevision = existing?.durableRevision ?: 0L,
                status = SaveStatus.SAVING,
                lastError = null
            )
            current + (projectId to updated)
        }

        // Cancel previous pending save for THIS specific project only!
        projectJobs[projectId]?.cancel()

        val job = scope.launch(Dispatchers.IO) {
            try {
                if (!immediate) {
                    delay(260L)
                }

                // Serialize once on Dispatchers.IO for both emergency checkpoint and Room write
                val updatedProject = project.copy(
                    updatedAt = System.currentTimeMillis(),
                    lorebook = project.lorebook.copy(name = project.name, description = project.description)
                )
                val serialized = LorebookAndCardCodec.serializeProject(updatedProject)

                val cacheDir = context.cacheDir
                val perProjectFile = File(cacheDir, "emergency_universe_${projectId}.json")
                runCatching {
                    perProjectFile.writeText(serialized)
                }

                // Check if a newer revision was enqueued while serializing
                val targetRevision = pendingRevisions[projectId] ?: revision
                repository.saveProject(updatedProject, preSerializedPayload = serialized)

                // Once durably acknowledged in Room for the latest revision, remove the transient crash checkpoint
                if (pendingRevisions[projectId] == targetRevision) {
                    runCatching {
                        if (perProjectFile.exists()) perProjectFile.delete()
                        val legacyActiveFile = File(cacheDir, "emergency_active_universe.json")
                        if (legacyActiveFile.exists()) legacyActiveFile.delete()
                    }
                }

                _saveStates.update { current ->
                    val existing = current[projectId] ?: ProjectSaveState(
                        projectId = projectId,
                        localRevision = revision,
                        durableRevision = targetRevision,
                        status = SaveStatus.SAVED
                    )
                    current + (projectId to existing.copy(
                        durableRevision = targetRevision,
                        status = SaveStatus.SAVED,
                        lastError = null
                    ))
                }
                onDurableAcknowledged?.invoke(targetRevision)
            } catch (ce: CancellationException) {
                // Coalesced by newer revision of same project; do not mark failed
                throw ce
            } catch (t: Throwable) {
                _saveStates.update { current ->
                    val existing = current[projectId] ?: ProjectSaveState(
                        projectId = projectId,
                        localRevision = revision,
                        durableRevision = 0L,
                        status = SaveStatus.FAILED
                    )
                    current + (projectId to existing.copy(
                        status = SaveStatus.FAILED,
                        lastError = t.localizedMessage ?: "Unknown persistence error"
                    ))
                }
            } finally {
                projectJobs.remove(projectId)
            }
        }

        projectJobs[projectId] = job
    }

    fun getProjectStatus(projectId: String): SaveStatus {
        return _saveStates.value[projectId]?.status ?: SaveStatus.IDLE
    }

    /**
     * Loads any unacknowledged emergency snapshots left in cacheDir after an unexpected process death.
     */
    fun loadPendingEmergencySnapshots(): List<UniverseProject> {
        val cacheDir = context.cacheDir
        val files = cacheDir.listFiles { file ->
            file.isFile &&
                (file.name.startsWith("emergency_universe_") || file.name == "emergency_active_universe.json") &&
                file.name.endsWith(".json") &&
                file.length() > 32L
        }?.toList().orEmpty()

        val recoveredById = linkedMapOf<String, UniverseProject>()
        files.sortedByDescending { it.lastModified() }.forEach { file ->
            runCatching {
                val proj = LorebookAndCardCodec.deserializeProject(file.readText())
                val existing = recoveredById[proj.id]
                if (existing == null || proj.revision > existing.revision || proj.updatedAt > existing.updatedAt) {
                    recoveredById[proj.id] = proj
                }
            }
        }
        return recoveredById.values.toList()
    }

    fun clearAllEmergencySnapshots() {
        val cacheDir = context.cacheDir
        cacheDir.listFiles { file ->
            file.isFile &&
                (file.name.startsWith("emergency_universe_") || file.name == "emergency_active_universe.json") &&
                file.name.endsWith(".json")
        }?.forEach { file ->
            runCatching { file.delete() }
        }
    }
}

