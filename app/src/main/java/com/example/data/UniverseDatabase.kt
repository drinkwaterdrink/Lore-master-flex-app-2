package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.ProjectReviewReceipt
import com.example.model.ReviewOrigin
import com.example.model.ReviewOutcome
import com.example.model.UniverseProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray

@Entity(tableName = "universe_projects")
data class UniverseProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val genre: String,
    val updatedAt: Long,
    val serializedPayload: String
)

@Entity(tableName = "deleted_universe_projects")
data class DeletedUniverseProjectEntity(@PrimaryKey val id: String)

@Entity(
    tableName = "review_receipts",
    indices = [Index(value = ["worldId", "createdAt"])]
)
data class ReviewReceiptEntity(
    @PrimaryKey val id: String,
    val worldId: String,
    val origin: String,
    val outcome: String,
    val summary: String,
    val targetIdsJson: String,
    val baseRevision: Long,
    val resultRevision: Long?,
    val itemCount: Int,
    val errorDetail: String?,
    val createdAt: Long
)

@Dao
interface UniverseDao {
    @Query("SELECT * FROM universe_projects ORDER BY updatedAt DESC")
    fun observeAllProjects(): Flow<List<UniverseProjectEntity>>

    @Query("SELECT COUNT(*) FROM universe_projects")
    suspend fun getProjectCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(entity: UniverseProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProjects(entities: List<UniverseProjectEntity>)

    @Query("DELETE FROM universe_projects WHERE id = :id")
    suspend fun deleteProjectById(id: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun recordDeletion(entity: DeletedUniverseProjectEntity)

    @Query("SELECT EXISTS(SELECT 1 FROM deleted_universe_projects WHERE id = :id)")
    suspend fun isDeleted(id: String): Boolean

    @Transaction
    suspend fun deleteAndRecord(id: String) {
        recordDeletion(DeletedUniverseProjectEntity(id))
        deleteProjectById(id)
    }

    @Transaction
    suspend fun saveUnlessDeleted(entity: UniverseProjectEntity): Boolean {
        if (isDeleted(entity.id)) return false
        upsertProject(entity)
        return true
    }
}

@Dao
interface ReviewReceiptDao {
    @Query("SELECT * FROM review_receipts WHERE worldId = :worldId ORDER BY createdAt DESC LIMIT :limit")
    fun observeReceiptsForWorld(worldId: String, limit: Int = 50): Flow<List<ReviewReceiptEntity>>

    @Query("SELECT * FROM review_receipts WHERE worldId = :worldId ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getReceiptsForWorld(worldId: String, limit: Int = 50): List<ReviewReceiptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceipt(entity: ReviewReceiptEntity)

    @Query("DELETE FROM review_receipts WHERE worldId = :worldId")
    suspend fun deleteReceiptsForWorld(worldId: String)
}

@Database(
    entities = [UniverseProjectEntity::class, DeletedUniverseProjectEntity::class, ReviewReceiptEntity::class],
    version = 3,
    exportSchema = false
)
abstract class UniverseDatabase : RoomDatabase() {
    abstract fun universeDao(): UniverseDao
    abstract fun reviewReceiptDao(): ReviewReceiptDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS deleted_universe_projects (id TEXT NOT NULL PRIMARY KEY)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `review_receipts` (" +
                        "`id` TEXT NOT NULL, " +
                        "`worldId` TEXT NOT NULL, " +
                        "`origin` TEXT NOT NULL, " +
                        "`outcome` TEXT NOT NULL, " +
                        "`summary` TEXT NOT NULL, " +
                        "`targetIdsJson` TEXT NOT NULL, " +
                        "`baseRevision` INTEGER NOT NULL, " +
                        "`resultRevision` INTEGER, " +
                        "`itemCount` INTEGER NOT NULL, " +
                        "`errorDetail` TEXT, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`)" +
                        ")"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_review_receipts_worldId_createdAt` " +
                        "ON `review_receipts` (`worldId`, `createdAt`)"
                )
            }
        }

        @Volatile
        private var INSTANCE: UniverseDatabase? = null

        fun getInstance(context: Context): UniverseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    UniverseDatabase::class.java,
                    "loremaster_flex_universe.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { INSTANCE = it }
            }
        }
    }
}

class ReviewReceiptRepository(private val dao: ReviewReceiptDao) {
    fun observeReceipts(worldId: String, limit: Int = 50): Flow<List<ProjectReviewReceipt>> =
        dao.observeReceiptsForWorld(worldId, limit)
            .map { list -> list.map { it.toModel() } }
            .flowOn(Dispatchers.Default)

    suspend fun getReceipts(worldId: String, limit: Int = 50): List<ProjectReviewReceipt> =
        withContext(Dispatchers.IO) {
            dao.getReceiptsForWorld(worldId, limit).map { it.toModel() }
        }

    suspend fun recordReceipt(receipt: ProjectReviewReceipt) = withContext(Dispatchers.IO) {
        dao.insertReceipt(receipt.toEntity())
    }

    suspend fun deleteForWorld(worldId: String) = withContext(Dispatchers.IO) {
        dao.deleteReceiptsForWorld(worldId)
    }

    private fun ReviewReceiptEntity.toModel(): ProjectReviewReceipt {
        val parsedIds = runCatching {
            val arr = JSONArray(targetIdsJson)
            (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).takeIf { it.isNotBlank() } }
        }.getOrDefault(emptyList())
        return ProjectReviewReceipt(
            id = id,
            worldId = worldId,
            origin = runCatching { ReviewOrigin.valueOf(origin) }.getOrDefault(ReviewOrigin.ARCHITECT),
            outcome = runCatching { ReviewOutcome.valueOf(outcome) }.getOrDefault(ReviewOutcome.APPLIED),
            summary = summary,
            targetIds = parsedIds,
            baseRevision = baseRevision,
            resultRevision = resultRevision,
            itemCount = itemCount,
            errorDetail = errorDetail,
            createdAt = createdAt
        )
    }

    private fun ProjectReviewReceipt.toEntity(): ReviewReceiptEntity = ReviewReceiptEntity(
        id = id,
        worldId = worldId,
        origin = origin.name,
        outcome = outcome.name,
        summary = summary,
        targetIdsJson = JSONArray(targetIds).toString(),
        baseRevision = baseRevision,
        resultRevision = resultRevision,
        itemCount = itemCount,
        errorDetail = errorDetail,
        createdAt = createdAt
    )
}

class UniverseRepository(private val dao: UniverseDao) {
    val allProjectsFlow: Flow<List<UniverseProject>> = dao.observeAllProjects()
        .map { entities ->
            entities.mapNotNull { entity ->
                runCatching { LorebookAndCardCodec.deserializeProject(entity.serializedPayload) }.getOrNull()
            }
        }
        .flowOn(Dispatchers.Default)

    suspend fun ensureSeededIfEmpty() = withContext(Dispatchers.IO) {
        if (dao.getProjectCount() == 0) {
            val seeds = StarterUniverseSeeds.createDefaultUniverses().map { it.toEntity() }
            dao.upsertProjects(seeds)
        }
    }

    suspend fun saveProject(
        project: UniverseProject,
        preSerializedPayload: String? = null
    ) = withContext(Dispatchers.IO) {
        val updated = project.copy(
            updatedAt = System.currentTimeMillis(),
            lorebook = project.lorebook.copy(name = project.name, description = project.description)
        )
        val entity = if (preSerializedPayload != null) {
            UniverseProjectEntity(
                id = updated.id,
                name = updated.name,
                genre = updated.genre,
                updatedAt = updated.updatedAt,
                serializedPayload = preSerializedPayload
            )
        } else {
            updated.toEntity()
        }
        check(dao.saveUnlessDeleted(entity)) { "This world has been deleted." }
    }

    suspend fun deleteProject(id: String) = withContext(Dispatchers.IO) {
        dao.deleteAndRecord(id)
    }

    suspend fun isDeleted(id: String): Boolean = dao.isDeleted(id)

    private fun UniverseProject.toEntity(): UniverseProjectEntity = UniverseProjectEntity(
        id = id,
        name = name,
        genre = genre,
        updatedAt = updatedAt,
        serializedPayload = LorebookAndCardCodec.serializeProject(this)
    )
}
