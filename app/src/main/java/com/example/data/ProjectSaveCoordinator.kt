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
    private val projectWriteLocks = ConcurrentHashMap<String, Mutex>()

    private val _saveStates = MutableStateFlow<Map<String, ProjectSaveState>>(emptyMap())
    val saveStates: StateFlow<Map<String, ProjectSaveState>> = _saveStates.asStateFlow()

    fun scheduleSave(
        project: UniverseProject,
        revision: Long,
        immediate: Boolean = false
    ) {
        val projectId = project.id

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
                    if (_saveStates.value[projectId]?.localRevision != revision) return@withLock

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

