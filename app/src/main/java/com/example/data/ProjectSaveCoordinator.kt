package com.example.data

import android.content.Context
import android.util.AtomicFile
import com.example.model.UniverseProject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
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
    private val blockedProjects = ConcurrentHashMap.newKeySet<String>()
    private val projectJobs = ConcurrentHashMap<String, Job>()
    private val projectWriteLocks = ConcurrentHashMap<String, Mutex>()

    private val _saveStates = MutableStateFlow<Map<String, ProjectSaveState>>(emptyMap())
    val saveStates: StateFlow<Map<String, ProjectSaveState>> = _saveStates.asStateFlow()

    fun scheduleSave(
        project: UniverseProject,
        revision: Long,
        immediate: Boolean = false
    ): Job? {
        val projectId = project.id
        if (isBlocked(projectId)) return null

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

        val writeLock = projectWriteLocks.getOrPut(projectId) { Mutex() }
        val job = scope.launch(Dispatchers.IO, start = CoroutineStart.LAZY) {
            try {
                if (!immediate) delay(260L)
                val updatedProject = project.copy(
                    updatedAt = System.currentTimeMillis(),
                    lorebook = project.lorebook.copy(name = project.name, description = project.description)
                )
                val serialized = LorebookAndCardCodec.serializeProject(updatedProject)

                writeLock.withLock {
                    ensureActive()
                    if (isBlocked(projectId) || _saveStates.value[projectId]?.localRevision != revision) return@withLock

                    val checkpoint = AtomicFile(File(context.cacheDir, "emergency_universe_${projectId}.json"))
                    // A failed checkpoint must not prevent Room from saving the world.
                    // AtomicFile retains the previous checkpoint if replacement fails.
                    val checkpointError = runCatching {
                        val output = checkpoint.startWrite()
                        try {
                            output.write(serialized.toByteArray(Charsets.UTF_8))
                            checkpoint.finishWrite(output)
                        } catch (error: Exception) {
                            checkpoint.failWrite(output)
                            throw error
                        }
                    }.exceptionOrNull()

                    try {
                        repository.saveProject(updatedProject, preSerializedPayload = serialized)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        checkpointError?.let(error::addSuppressed)
                        throw error
                    }

                    if (_saveStates.value[projectId]?.localRevision == revision) checkpoint.delete()
                    _saveStates.update { current ->
                        val state = current[projectId] ?: return@update current
                        if (state.localRevision == revision) {
                            current + (projectId to state.copy(
                                durableRevision = revision,
                                status = SaveStatus.SAVED,
                                lastError = null
                            ))
                        } else {
                            current + (projectId to state.copy(
                                durableRevision = maxOf(state.durableRevision, revision)
                            ))
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _saveStates.update { current ->
                    val state = current[projectId] ?: return@update current
                    if (state.localRevision != revision) return@update current
                    current + (projectId to state.copy(
                        status = SaveStatus.FAILED,
                        lastError = error.localizedMessage ?: "Unknown persistence error"
                    ))
                }
            }
        }

        projectJobs[projectId] = job
        job.invokeOnCompletion { projectJobs.remove(projectId, job) }
        job.start()
        return job
    }

    fun isBlocked(projectId: String): Boolean = projectId in blockedProjects

    suspend fun deleteProject(projectId: String): Boolean {
        if (!blockedProjects.add(projectId)) return false
        var deleted = false
        try {
            projectJobs[projectId]?.cancel()
            withContext(Dispatchers.IO) {
                projectWriteLocks.getOrPut(projectId) { Mutex() }.withLock {
                    // Room records deletion in the same transaction as removing the world.
                    // If cleanup is interrupted, startup will still ignore its checkpoints.
                    repository.deleteProject(projectId)
                    deleted = true
                    checkpointFiles().filter { readCheckpoint(it)?.id == projectId }.forEach { it.delete() }
                }
            }
            return true
        } finally {
            if (deleted) {
                _saveStates.update { it - projectId }
            } else {
                blockedProjects.remove(projectId)
            }
        }
    }

    fun getProjectStatus(projectId: String): SaveStatus {
        return _saveStates.value[projectId]?.status ?: SaveStatus.IDLE
    }

    /**
     * Loads any unacknowledged emergency snapshots left in cacheDir after an unexpected process death.
     */
    suspend fun loadPendingEmergencySnapshots(): List<UniverseProject> = withContext(Dispatchers.IO) {
        val recoveredById = linkedMapOf<String, UniverseProject>()
        checkpointFiles().sortedByDescending { it.lastModified() }.forEach { file ->
            val project = readCheckpoint(file) ?: return@forEach
            if (isBlocked(project.id) || repository.isDeleted(project.id)) return@forEach
            val existing = recoveredById[project.id]
            if (existing == null || compareValuesBy(project, existing, { it.revision }, { it.updatedAt }) > 0) {
                recoveredById[project.id] = project
            }
        }
        recoveredById.values.toList()
    }

    suspend fun retireRecoveredSnapshot(snapshot: UniverseProject) = withContext(Dispatchers.IO) {
        projectWriteLocks.getOrPut(snapshot.id) { Mutex() }.withLock {
            // A legacy checkpoint can coexist with a per-world checkpoint. Retire only
            // files covered by the committed restore, leaving newer snapshots intact.
            checkpointFiles().forEach { file ->
                val stored = readCheckpoint(file) ?: return@forEach
                if (stored.id == snapshot.id &&
                    compareValuesBy(stored, snapshot, { it.revision }, { it.updatedAt }) <= 0
                ) {
                    file.delete()
                }
            }
        }
    }

    private fun checkpointFiles(): List<File> =
        context.cacheDir.listFiles { file ->
            file.isFile &&
                (file.name.startsWith("emergency_universe_") || file.name == "emergency_active_universe.json") &&
                file.name.endsWith(".json")
        }?.toList().orEmpty()

    private fun readCheckpoint(file: File): UniverseProject? =
        runCatching { LorebookAndCardCodec.deserializeProject(file.readText()) }.getOrNull()
}
