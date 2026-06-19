package com.example.data.local

import androidx.room.*
import com.example.data.model.Obra
import kotlinx.coroutines.flow.Flow

@Dao
interface ObraDao {
    @Query("SELECT * FROM obras ORDER BY timestamp DESC")
    fun getAllObras(): Flow<List<Obra>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertObra(obra: Obra)

    @Update
    suspend fun updateObra(obra: Obra)

    @Delete
    suspend fun deleteObra(obra: Obra)

    @Query("DELETE FROM obras WHERE id = :id")
    suspend fun deleteObraById(id: Int)

    @Query("SELECT * FROM obras WHERE id = :id LIMIT 1")
    suspend fun getObraById(id: Int): Obra?
}
