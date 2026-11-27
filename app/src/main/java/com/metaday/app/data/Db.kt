package com.metaday.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "Disciplina",
    val type: String = "QTY", // CHECK, QTY, DURATION, DISTANCE, LITERS
    val target: Double = 1.0,
    val unit: String = "",
    val active: Boolean = true,
    val position: Int = 0,
    val reminderTime: String? = null, // "HH:mm"
    val reminderDays: Int = 127       // bitmask seg=1 ... dom=64
)

@Entity(tableName = "progress", primaryKeys = ["goalId", "date"])
data class Progress(val goalId: Long, val date: String, val value: Double)

@Entity(tableName = "focus")
data class Focus(@PrimaryKey val date: String, val text: String)

@Dao
interface MetaDao {
    @Query("SELECT * FROM goals ORDER BY position, id") fun goals(): Flow<List<Goal>>
    @Query("SELECT * FROM goals ORDER BY position, id") suspend fun goalsOnce(): List<Goal>
    @Query("SELECT * FROM goals WHERE id=:id") suspend fun goal(id: Long): Goal?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(g: Goal): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAll(g: List<Goal>)
    @Delete suspend fun delete(g: Goal)
    @Query("DELETE FROM progress WHERE goalId=:id") suspend fun deleteProgress(id: Long)
    @Query("SELECT * FROM progress WHERE date=:d") fun progress(d: String): Flow<List<Progress>>
    @Query("SELECT * FROM progress WHERE date=:d") suspend fun progressOnce(d: String): List<Progress>
    @Query("SELECT value FROM progress WHERE goalId=:id AND date=:d") suspend fun value(id: Long, d: String): Double?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun setProgress(p: Progress)
    @Query("SELECT * FROM progress") fun allProgress(): Flow<List<Progress>>
    @Query("SELECT * FROM focus WHERE date=:d") fun focus(d: String): Flow<Focus?>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun setFocus(f: Focus)
}

@Database(entities = [Goal::class, Progress::class, Focus::class], version = 1, exportSchema = false)
abstract class Db : RoomDatabase() {
    abstract fun dao(): MetaDao
    companion object {
        @Volatile private var inst: Db? = null
        fun get(c: Context): Db = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, Db::class.java, "metaday.db").build().also { inst = it }
        }
    }
}

fun pct(goals: List<Goal>, prog: List<Progress>): Int {
    val act = goals.filter { it.active }
    if (act.isEmpty()) return 0
    val m = prog.associate { it.goalId to it.value }
    return (act.sumOf { minOf((m[it.id] ?: 0.0) / it.target.coerceAtLeast(0.0001), 1.0) } / act.size * 100).toInt()
}

fun fmt(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else String.format(java.util.Locale("pt", "BR"), "%.2f", v).trimEnd('0').trimEnd(',')
