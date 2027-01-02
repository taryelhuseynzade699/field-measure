package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "measurements")
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val note: String,
    val method: String,
    val shapeType: String?,
    val areaSqMeters: Double,
    val perimeterMeters: Double,
    val isClosedPolygon: Boolean,
    val planPointsJson: String,
    val gpsPointsJson: String,
    val sideLengthsJson: String,
    val groupId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)
