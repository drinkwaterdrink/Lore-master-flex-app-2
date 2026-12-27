package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.LorebookAndCardCodec
import com.example.data.ProjectSaveCoordinator
import com.example.data.SaveStatus
import com.example.data.UniverseDao
import com.example.data.UniverseProjectEntity
import com.example.data.UniverseRepository
import com.example.model.UniverseProject
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProjectSaveCoordinatorTest {
    @Test
    fun olderWriteCannotAcknowledgeOrOvertakeTheLatestRevision() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val world = UniverseProject(id = "save-order-fixture", revision = 1)
        val firstWriteStarted = CompletableDeferred<Unit>()
        val releaseFirstWrite = CompletableDeferred<Unit>()
        val latestWriteStarted = CompletableDeferred<Unit>()
        val releaseLatestWrite = CompletableDeferred<Unit>()
        val dao = object : UniverseDao {
            override fun observeAllProjects() = emptyFlow<List<UniverseProjectEntity>>()
            override suspend fun getProjectCount() = 0
            override suspend fun upsertProjects(entities: List<UniverseProjectEntity>) = Unit
            override suspend fun deleteProjectById(id: String) = Unit

            override suspend fun upsertProject(entity: UniverseProjectEntity) {
                val revision = LorebookAndCardCodec.deserializeProject(entity.serializedPayload).revision
                if (revision == 1L) {
                    withContext(NonCancellable) {
                        firstWriteStarted.complete(Unit)
                        releaseFirstWrite.await()
                    }
                } else {
                    latestWriteStarted.complete(Unit)
                    releaseLatestWrite.await()
                }
            }
        }
        val coordinator = ProjectSaveCoordinator(context, UniverseRepository(dao), this)
        try {
            withTimeout(10_000) {
                coordinator.scheduleSave(world, revision = 1, immediate = true)
                firstWriteStarted.await()
                coordinator.scheduleSave(world.copy(revision = 2), revision = 2, immediate = true)
                assertFalse(latestWriteStarted.isCompleted)
                releaseFirstWrite.complete(Unit)

                latestWriteStarted.await()
                val saving = coordinator.saveStates.value.getValue(world.id)
                assertEquals(SaveStatus.SAVING, saving.status)
                assertEquals(2L, saving.localRevision)
                assertEquals(1L, coordinator.loadPendingEmergencySnapshots().count {
                    it.id == world.id && it.revision == 2L
                }.toLong())
                releaseLatestWrite.complete(Unit)

                val saved = coordinator.saveStates.first { it[world.id]?.status == SaveStatus.SAVED }
                assertEquals(2L, saved.getValue(world.id).durableRevision)
                assertFalse(File(context.cacheDir, "emergency_universe_${world.id}.json").exists())
            }
        } finally {
            releaseFirstWrite.complete(Unit)
            releaseLatestWrite.complete(Unit)
        }
    }
}
