package com.example.data.repository

import com.example.data.local.ObraDao
import com.example.data.model.Obra
import kotlinx.coroutines.flow.Flow

class ObraRepository(private val obraDao: ObraDao) {
    val allObras: Flow<List<Obra>> = obraDao.getAllObras()

    suspend fun insert(obra: Obra) = obraDao.insertObra(obra)

    suspend fun update(obra: Obra) = obraDao.updateObra(obra)

    suspend fun delete(obra: Obra) = obraDao.deleteObra(obra)

    suspend fun deleteById(id: Int) = obraDao.deleteObraById(id)

    suspend fun getById(id: Int): Obra? = obraDao.getObraById(id)
}
