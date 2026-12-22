package app.quanta.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** One finished calculation on the history tape. */
@Entity(tableName = "history")
data class HistoryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Expression as shown, e.g. "sin⁻¹(0.5)+2²". */
    val display: String,
    /** Editable tokens (see [Tokens.encode]). */
    val tokens: String,
    /** Exact result literal for reuse ({n/d} or {r:…}). */
    val resultLiteral: String,
    /** Result as shown when it was calculated. */
    val resultText: String,
    val time: Long,
    val pinned: Boolean = false,
    val note: String = "",
)

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY pinned DESC, time DESC LIMIT 5000")
    fun all(): Flow<List<HistoryItem>>

    @Upsert
    suspend fun upsert(item: HistoryItem): Long

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM history WHERE pinned = 0")
    suspend fun clearUnpinned()

    @Query("SELECT * FROM history ORDER BY time DESC LIMIT 1")
    suspend fun latest(): HistoryItem?
}

@Database(entities = [HistoryItem::class], version = 1, exportSchema = false)
abstract class QuantaDatabase : RoomDatabase() {
    abstract fun history(): HistoryDao

    companion object {
        fun build(context: Context): QuantaDatabase =
            Room.databaseBuilder(context, QuantaDatabase::class.java, "quanta.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
