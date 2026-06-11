package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "presets")
data class PresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val primaryWeapon: String,
    val secondaryWeapon: String,
    val vehicleModel: String,
    val vehicleColorHex: Long,
    val wheelType: String,
    val engineTuningLevel: String,
    val timestamp: Long = System.currentTimeMillis()
)
