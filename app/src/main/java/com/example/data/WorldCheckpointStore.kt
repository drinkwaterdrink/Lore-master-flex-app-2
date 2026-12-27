package com.example.data

import com.example.model.WorldCheckpoint
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Atomic per-world JSON store for durable World History checkpoints.
 * Keeps each world isolated in its own file with configurable retention.
 */
class WorldCheckpointStore(private val rootDir: File) {

    @Synchronized
    fun listForWorld(worldId: String): List<WorldCheckpoint> {
        val file = fileForWorld(worldId)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val json = obj.optString("snapshotJson", "")
                    if (json.isBlank()) continue
                    add(
                        WorldCheckpoint(
                            id = obj.optString("id").ifBlank { continue },
                            worldId = obj.optString("worldId", worldId),
                            label = obj.optString("label", "Checkpoint"),
                            origin = obj.optString("origin", "MANUAL"),
                            revision = obj.optLong("revision", 1L),
                            entryCount = obj.optInt("entryCount", 0),
                            cardCount = obj.optInt("cardCount", 0),
                            timelineCount = obj.optInt("timelineCount", 0),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                            snapshotJson = json
                        )
                    )
                }
            }.sortedByDescending { it.createdAt }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun saveCheckpoint(checkpoint: WorldCheckpoint, maxRetention: Int = DEFAULT_RETENTION): List<WorldCheckpoint> {
        val current = listForWorld(checkpoint.worldId)
            .filterNot { it.id == checkpoint.id }
        val updated = (listOf(checkpoint) + current)
            .sortedByDescending { it.createdAt }
            .take(maxRetention.coerceAtLeast(1))
        writeAtomically(fileForWorld(checkpoint.worldId), updated)
        return updated
    }

    @Synchronized
    fun deleteCheckpoint(worldId: String, checkpointId: String): List<WorldCheckpoint> {
        val updated = listForWorld(worldId).filterNot { it.id == checkpointId }
        val file = fileForWorld(worldId)
        if (updated.isEmpty()) {
            if (file.exists()) file.delete()
        } else {
            writeAtomically(file, updated)
        }
        return updated
    }

    @Synchronized
    fun deleteAllForWorld(worldId: String) {
        val file = fileForWorld(worldId)
        if (file.exists()) file.delete()
    }

    private fun fileForWorld(worldId: String): File {
        val sanitized = worldId.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "default" }
        return File(rootDir, "$sanitized.json")
    }

    private fun writeAtomically(target: File, checkpoints: List<WorldCheckpoint>) {
        if (!rootDir.exists()) rootDir.mkdirs()
        val arr = JSONArray()
        checkpoints.forEach { cp ->
            arr.put(
                JSONObject()
                    .put("id", cp.id)
                    .put("worldId", cp.worldId)
                    .put("label", cp.label)
                    .put("origin", cp.origin)
                    .put("revision", cp.revision)
                    .put("entryCount", cp.entryCount)
                    .put("cardCount", cp.cardCount)
                    .put("timelineCount", cp.timelineCount)
                    .put("createdAt", cp.createdAt)
                    .put("snapshotJson", cp.snapshotJson)
            )
        }
        val tmp = File(rootDir, "${target.name}.tmp")
        tmp.writeText(arr.toString(), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(arr.toString(), Charsets.UTF_8)
            tmp.delete()
        }
    }

    companion object {
        const val DEFAULT_RETENTION = 15
    }
}
