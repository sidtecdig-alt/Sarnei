package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "obras")
data class Obra(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val clientName: String,
    val clientAddress: String,
    val serviceType: String, // "Impermeabilização", "Reparo" or "Análise"
    val startDate: String,
    val endDate: String,
    val status: String, // "Em andamento", "Iniciada", "Cancelada", "Aguardando", "Pausada"
    val description: String, // types of areas
    val executedBy: String, // workers in text format (e.g. "Nilton, Valdecir")
    val hasWaterTightnessTest: Boolean,
    val testStartDate: String,
    val testEndDate: String,
    val testInitialVolume: Double,
    val testFinalVolume: Double,
    val isTestFinished: Boolean,
    val productsJson: String = "[]", // List of JSON products
    val hasPostConstruction: Boolean,
    val postConstructionNotes: String,
    val photosJson: String = "[]", // List of JSON photo names or paths
    val observations: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false
)
