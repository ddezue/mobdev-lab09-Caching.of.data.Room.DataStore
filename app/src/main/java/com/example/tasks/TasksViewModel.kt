package com.example.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tasks.data.Task
import com.example.tasks.data.TaskPreferences
import com.example.tasks.data.TaskSort
import com.example.tasks.data.TasksRepository
import java.text.Collator
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TasksUiState(val preferences: TaskPreferences, val tasks: List<Task>)

class TasksViewModel(private val repository: TasksRepository) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState = repository.preferences
        .flatMapLatest { preferences ->
            repository.observeTasks(preferences.date).map { tasks ->
                TasksUiState(preferences, tasks.sortedWith(taskComparator(preferences.sort)))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectDate(date: LocalDate) {
        viewModelScope.launch { repository.selectDate(date) }
    }

    fun moveDate(days: Long) {
        viewModelScope.launch { repository.moveDate(days) }
    }

    fun setSort(sort: TaskSort) {
        viewModelScope.launch { repository.setSort(sort) }
    }

    fun observeTask(id: Long) = repository.observeTask(id)

    suspend fun save(task: Task) {
        if (task.id == 0L) repository.insert(task) else repository.update(task)
    }

    suspend fun delete(task: Task) = repository.delete(task)
}

private fun taskComparator(sort: TaskSort): Comparator<Task> {
    val byDate = compareBy<Task>({ it.epochDay }, { it.minuteOfDay })
    val collator = Collator.getInstance().apply { strength = Collator.SECONDARY }
    val byTitle = Comparator<Task> { first, second ->
        collator.compare(first.title, second.title)
    }
    return when (sort) {
        TaskSort.DATE_ASCENDING -> byDate.then(byTitle)
        TaskSort.DATE_DESCENDING -> byDate.reversed().then(byTitle)
        TaskSort.TITLE -> byTitle.then(byDate)
    }.thenBy { it.id }
}
