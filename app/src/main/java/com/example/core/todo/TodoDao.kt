package com.example.core.todo

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {
    @Query("SELECT * FROM todo_items ORDER BY isCompleted ASC, isTopThree DESC, dueDateEpochDay ASC, createdAtMs ASC")
    fun observeAllTodos(): Flow<List<TodoItemEntity>>

    @Query("SELECT * FROM todo_items")
    suspend fun getAllTodos(): List<TodoItemEntity>

    @Query("SELECT * FROM todo_items WHERE id = :id LIMIT 1")
    suspend fun getTodoById(id: String): TodoItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTodo(item: TodoItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTodos(items: List<TodoItemEntity>)

    @Query("DELETE FROM todo_items WHERE id = :id")
    suspend fun deleteTodo(id: String)

    @Query("SELECT * FROM todo_items WHERE dirty = 1")
    suspend fun getDirtyTodos(): List<TodoItemEntity>

    @Query("UPDATE todo_items SET dirty = 0 WHERE id = :id")
    suspend fun markTodoSynced(id: String)

    @Query("SELECT * FROM daily_reflections ORDER BY epochDay DESC")
    fun observeReflections(): Flow<List<DailyReflectionEntity>>

    @Query("SELECT * FROM daily_reflections WHERE dirty = 1")
    suspend fun getDirtyReflections(): List<DailyReflectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReflection(reflection: DailyReflectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReflections(reflections: List<DailyReflectionEntity>)

    @Query("UPDATE daily_reflections SET dirty = 0 WHERE epochDay = :epochDay")
    suspend fun markReflectionSynced(epochDay: Long)
}
