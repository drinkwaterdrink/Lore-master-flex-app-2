package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.UniverseProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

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

@Database(
    entities = [UniverseProjectEntity::class, DeletedUniverseProjectEntity::class],
    version = 2,
    exportSchema = false
)
abstract class UniverseDatabase : RoomDatabase() {
    abstract fun universeDao(): UniverseDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS deleted_universe_projects (id TEXT NOT NULL PRIMARY KEY)")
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
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
        }
    }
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
