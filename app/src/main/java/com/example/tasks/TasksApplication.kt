package com.example.tasks

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.example.tasks.data.TasksDatabase
import com.example.tasks.data.TasksRepository

private val Context.settingsDataStore by preferencesDataStore(name = "task_settings")

class TasksApplication : Application() {
    private val database by lazy {
        Room.databaseBuilder(this, TasksDatabase::class.java, "tasks.db").build()
    }

    val repository by lazy {
        TasksRepository(database.taskDao(), settingsDataStore)
    }
}
