package com.example.campusplanner.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "modules")
internal data class StudyModule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

@Entity(
    tableName = "assignments",
    foreignKeys = [ForeignKey(
        entity = StudyModule::class,
        parentColumns = ["id"],
        childColumns = ["moduleId"],
        onDelete = ForeignKey.RESTRICT
    )],
    indices = [Index("moduleId")]
)
internal data class Assignment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val moduleId: Long,
    val title: String,
    val description: String?,
    val dueEpochDay: Long,
    val completed: Boolean,
    val photoPath: String? = null
)

@Dao
internal interface PlannerDao {
    @Query("SELECT * FROM modules ORDER BY name COLLATE NOCASE, id")
    fun observeModules(): Flow<List<StudyModule>>

    @Query("SELECT * FROM assignments ORDER BY dueEpochDay, id")
    fun observeAssignments(): Flow<List<Assignment>>

    @Query("SELECT * FROM assignments WHERE id = :id")
    suspend fun findAssignment(id: Long): Assignment?

    @Insert
    suspend fun insertModule(module: StudyModule): Long

    @Query("UPDATE modules SET name = :name WHERE id = :id")
    suspend fun renameModule(id: Long, name: String): Int

    // The dependency check and delete are one statement, so a separate write cannot race them.
    @Query("DELETE FROM modules WHERE id = :id AND NOT EXISTS (SELECT 1 FROM assignments WHERE moduleId = :id)")
    suspend fun deleteUnusedModule(id: Long): Int

    @Insert
    suspend fun insertAssignment(assignment: Assignment): Long

    @Query(
        """UPDATE assignments SET moduleId = :moduleId, title = :title,
            description = :description, dueEpochDay = :dueEpochDay, completed = :completed
            WHERE id = :id"""
    )
    suspend fun editAssignment(
        id: Long,
        moduleId: Long,
        title: String,
        description: String?,
        dueEpochDay: Long,
        completed: Boolean
    ): Int

    @Query("UPDATE assignments SET completed = :completed WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean): Int

    @Query("DELETE FROM assignments WHERE id = :id")
    suspend fun deleteAssignmentRow(id: Long): Int

    @Query("UPDATE assignments SET photoPath = :name WHERE id = :id")
    suspend fun updatePhotoName(id: Long, name: String?): Int

    // Return the previous reference from the same transaction that changes it.
    @Transaction
    suspend fun replaceAssignmentPhoto(id: Long, name: String?): Assignment? {
        val previous = findAssignment(id) ?: return null
        return previous.takeIf { updatePhotoName(id, name) == 1 }
    }

    @Transaction
    suspend fun removeAssignment(id: Long): Assignment? {
        val previous = findAssignment(id) ?: return null
        return previous.takeIf { deleteAssignmentRow(id) == 1 }
    }
}

@Database(entities = [StudyModule::class, Assignment::class], version = 1)
internal abstract class PlannerDatabase : RoomDatabase() {
    abstract fun plannerDao(): PlannerDao

    companion object {
        @Volatile
        private var instance: PlannerDatabase? = null

        fun get(context: Context): PlannerDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                PlannerDatabase::class.java,
                "campus-planner.db"
            ).build().also { instance = it }
        }
    }
}
