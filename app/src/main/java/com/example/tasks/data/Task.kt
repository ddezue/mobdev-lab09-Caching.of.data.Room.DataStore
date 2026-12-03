package com.example.tasks.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalTime

@Entity(tableName = "tasks", indices = [Index("epochDay")])
data class Task(
    val title: String,
    val description: String,
    val epochDay: Long,
    val minuteOfDay: Int,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
) {
    fun date(): LocalDate = LocalDate.ofEpochDay(epochDay)

    fun time(): LocalTime = LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)
}
