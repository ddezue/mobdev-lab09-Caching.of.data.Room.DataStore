package com.example.tasks.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.time.LocalDate
import kotlinx.coroutines.flow.map

enum class TaskSort {
    DATE_ASCENDING,
    DATE_DESCENDING,
    TITLE,
}

data class TaskPreferences(val date: LocalDate, val sort: TaskSort)

class TasksRepository(
    private val taskDao: TaskDao,
    private val dataStore: DataStore<Preferences>,
) {
    private val selectedDay = longPreferencesKey("selected_day")
    private val sortOrder = stringPreferencesKey("sort_order")

    val preferences = dataStore.data.map { preferences ->
        TaskPreferences(
            date = preferences[selectedDay]?.let(LocalDate::ofEpochDay) ?: LocalDate.now(),
            sort = TaskSort.entries.firstOrNull { it.name == preferences[sortOrder] }
                ?: TaskSort.DATE_ASCENDING,
        )
    }

    suspend fun selectDate(date: LocalDate) {
        dataStore.edit { it[selectedDay] = date.toEpochDay() }
    }

    suspend fun moveDate(days: Long) {
        dataStore.edit {
            val today = LocalDate.now()
            val current = it[selectedDay]?.let(LocalDate::ofEpochDay) ?: today
            if (days > 0 || current > today) {
                it[selectedDay] = current.plusDays(days).toEpochDay()
            }
        }
    }

    suspend fun setSort(sort: TaskSort) {
        dataStore.edit { it[sortOrder] = sort.name }
    }

    fun observeTasks(date: LocalDate) = taskDao.observeTasks(date.toEpochDay())

    fun observeTask(id: Long) = taskDao.observeTask(id)

    suspend fun insert(task: Task) = taskDao.insert(task)

    suspend fun update(task: Task) = taskDao.update(task)

    suspend fun delete(task: Task) = taskDao.delete(task)
}
