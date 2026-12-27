package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.DeletedUniverseProjectEntity
import com.example.data.LorebookAndCardCodec
import com.example.data.ProjectSaveCoordinator
import com.example.data.ReviewReceiptRepository
import com.example.data.SaveStatus
import com.example.data.UniverseDao
import com.example.data.UniverseDatabase
import com.example.data.UniverseProjectEntity
import com.example.data.UniverseRepository
import com.example.model.ProjectReviewReceipt
import com.example.model.ReviewOrigin
import com.example.model.ReviewOutcome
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
            override suspend fun isDeleted(id: String) = false
            override suspend fun recordDeletion(entity: DeletedUniverseProjectEntity) = Unit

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

    @Test
    fun deletedWorldCannotReturnFromQueuedSaveOrCheckpointAfterRestart() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, UniverseDatabase::class.java).build()
        val repository = UniverseRepository(database.universeDao())
        val world = UniverseProject(id = "delete-order-fixture")
        val pending = world.copy(revision = 2)
        val checkpoint = File(context.cacheDir, "emergency_universe_${world.id}.json")
        try {
            repository.saveProject(world)
            val coordinator = ProjectSaveCoordinator(context, repository, this)
            coordinator.scheduleSave(pending, revision = pending.revision)
            assertTrue(coordinator.deleteProject(world.id))
            assertNull(coordinator.scheduleSave(pending, revision = pending.revision))
            assertTrue(repository.isDeleted(world.id))
            assertTrue(repository.allProjectsFlow.first().isEmpty())

            // Simulate a checkpoint left on disk by interruption after the Room commit.
            checkpoint.writeText(LorebookAndCardCodec.serializeProject(pending))
            val restarted = ProjectSaveCoordinator(context, repository, this)
            assertFalse(restarted.loadPendingEmergencySnapshots().any { it.id == world.id })
            restarted.scheduleSave(pending, revision = pending.revision, immediate = true)?.join()
            assertTrue(repository.allProjectsFlow.first().isEmpty())
        } finally {
            checkpoint.delete()
            database.close()
        }
    }

    @Test
    fun failedRecoveryRetainsItsCheckpointAndSuccessfulRecoveryLeavesOtherWorldsAlone() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val failed = UniverseProject(id = "failed-recovery-fixture")
        val recovered = UniverseProject(id = "successful-recovery-fixture")
        val failedCheckpoint = File(context.cacheDir, "emergency_universe_${failed.id}.json")
        val recoveredCheckpoint = File(context.cacheDir, "emergency_universe_${recovered.id}.json")
        val dao = object : UniverseDao {
            override fun observeAllProjects() = emptyFlow<List<UniverseProjectEntity>>()
            override suspend fun getProjectCount() = 0
            override suspend fun upsertProjects(entities: List<UniverseProjectEntity>) = Unit
            override suspend fun deleteProjectById(id: String) = Unit
            override suspend fun isDeleted(id: String) = false
            override suspend fun recordDeletion(entity: DeletedUniverseProjectEntity) = Unit
            override suspend fun upsertProject(entity: UniverseProjectEntity) {
                check(entity.id != failed.id) { "Forced database write failure" }
            }
        }
        try {
            failedCheckpoint.writeText(LorebookAndCardCodec.serializeProject(failed))
            recoveredCheckpoint.writeText(LorebookAndCardCodec.serializeProject(recovered))
            val coordinator = ProjectSaveCoordinator(context, UniverseRepository(dao), this)
            coordinator.scheduleSave(failed.copy(revision = 2), revision = 2, immediate = true)?.join()
            coordinator.scheduleSave(recovered.copy(revision = 2), revision = 2, immediate = true)?.join()

            assertEquals(SaveStatus.FAILED, coordinator.getProjectStatus(failed.id))
            assertEquals(2L, coordinator.saveStates.value.getValue(recovered.id).durableRevision)
            coordinator.retireRecoveredSnapshot(recovered)
            assertTrue(coordinator.loadPendingEmergencySnapshots().any { it.id == failed.id })
            assertFalse(recoveredCheckpoint.exists())
        } finally {
            failedCheckpoint.delete()
            recoveredCheckpoint.delete()
        }
    }

    @Test
    fun migrationFromVersionOnePreservesExistingWorlds() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "recovery-migration-fixture.db"
        val path = context.getDatabasePath(databaseName)
        path.parentFile?.mkdirs()
        context.deleteDatabase(databaseName)
        val world = UniverseProject(id = "migration-fixture", name = "Original World")
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(path, null).use { legacy ->
            legacy.execSQL(
                "CREATE TABLE universe_projects (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, " +
                    "genre TEXT NOT NULL, updatedAt INTEGER NOT NULL, serializedPayload TEXT NOT NULL)"
            )
            legacy.execSQL(
                "INSERT INTO universe_projects VALUES (?, ?, ?, ?, ?)",
                arrayOf(world.id, world.name, world.genre, world.updatedAt, LorebookAndCardCodec.serializeProject(world))
            )
            legacy.version = 1
        }
        val database = Room.databaseBuilder(context, UniverseDatabase::class.java, databaseName)
            .addMigrations(UniverseDatabase.MIGRATION_1_2, UniverseDatabase.MIGRATION_2_3)
            .build()
        try {
            val restored = UniverseRepository(database.universeDao()).allProjectsFlow.first().single()
            assertEquals(world.id, restored.id)
            assertEquals(world.name, restored.name)
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
        Unit
    }

    @Test
    fun migrationFromVersionTwoPreservesWorldsAndPersistsReviewReceipts() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "review-receipt-migration-fixture.db"
        val path = context.getDatabasePath(databaseName)
        path.parentFile?.mkdirs()
        context.deleteDatabase(databaseName)
        val world = UniverseProject(id = "world-v2", name = "V2 World", revision = 5L)
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(path, null).use { legacy ->
            legacy.execSQL(
                "CREATE TABLE universe_projects (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, " +
                    "genre TEXT NOT NULL, updatedAt INTEGER NOT NULL, serializedPayload TEXT NOT NULL)"
            )
            legacy.execSQL(
                "CREATE TABLE deleted_universe_projects (id TEXT NOT NULL PRIMARY KEY)"
            )
            legacy.execSQL(
                "INSERT INTO universe_projects VALUES (?, ?, ?, ?, ?)",
                arrayOf(world.id, world.name, world.genre, world.updatedAt, LorebookAndCardCodec.serializeProject(world))
            )
            legacy.version = 2
        }

        val db1 = Room.databaseBuilder(context, UniverseDatabase::class.java, databaseName)
            .addMigrations(UniverseDatabase.MIGRATION_1_2, UniverseDatabase.MIGRATION_2_3)
            .build()
        try {
            val restoredWorld = UniverseRepository(db1.universeDao()).allProjectsFlow.first().single()
            assertEquals(world.id, restoredWorld.id)

            val receiptRepo = ReviewReceiptRepository(db1.reviewReceiptDao())
            receiptRepo.recordReceipt(
                ProjectReviewReceipt(
                    id = "r1",
                    worldId = world.id,
                    origin = ReviewOrigin.ARCHITECT,
                    outcome = ReviewOutcome.APPLIED,
                    summary = "Applied batch",
                    targetIds = listOf("101", "102"),
                    baseRevision = 5L,
                    resultRevision = 6L,
                    itemCount = 2,
                    createdAt = 1000L
                )
            )
            receiptRepo.recordReceipt(
                ProjectReviewReceipt(
                    id = "r2",
                    worldId = world.id,
                    origin = ReviewOrigin.TABLE_READ,
                    outcome = ReviewOutcome.CONFLICT,
                    summary = "Blocked stale card",
                    targetIds = listOf("card-1"),
                    baseRevision = 5L,
                    itemCount = 1,
                    errorDetail = "World moved to revision 6",
                    createdAt = 2000L
                )
            )
        } finally {
            db1.close()
        }

        val db2 = Room.databaseBuilder(context, UniverseDatabase::class.java, databaseName)
            .addMigrations(UniverseDatabase.MIGRATION_1_2, UniverseDatabase.MIGRATION_2_3)
            .build()
        try {
            val receiptRepo2 = ReviewReceiptRepository(db2.reviewReceiptDao())
            val restored = receiptRepo2.getReceipts(world.id)
            assertEquals(listOf("r2", "r1"), restored.map { it.id })
            assertEquals(ReviewOutcome.CONFLICT, restored[0].outcome)
            assertEquals(listOf("101", "102"), restored[1].targetIds)
            assertEquals(6L, restored[1].resultRevision)
            assertTrue(receiptRepo2.getReceipts("other-world").isEmpty())

            receiptRepo2.deleteForWorld(world.id)
            assertTrue(receiptRepo2.getReceipts(world.id).isEmpty())
        } finally {
            db2.close()
            context.deleteDatabase(databaseName)
        }
        Unit
    }
}
