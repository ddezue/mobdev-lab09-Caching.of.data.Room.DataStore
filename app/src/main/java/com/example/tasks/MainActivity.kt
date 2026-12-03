package com.example.tasks

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.tasks.data.Task
import java.time.LocalDate
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as TasksApplication).repository
        val factory = viewModelFactory { initializer { TasksViewModel(repository) } }
        setContent {
            val tasksViewModel: TasksViewModel = viewModel(factory = factory)
            val colors = if (isSystemInDarkTheme()) {
                darkColorScheme(primary = Color(0xFFA6D6CA))
            } else {
                lightColorScheme(
                    primary = Color(0xFF245F54),
                    secondaryContainer = Color(0xFFD9EBE4),
                    background = Color(0xFFF7F9F6),
                    surface = Color(0xFFF7F9F6),
                )
            }
            MaterialTheme(colorScheme = colors) {
                Surface { TasksApp(tasksViewModel) }
            }
        }
    }
}

@Composable
private fun TasksApp(model: TasksViewModel) {
    val navigation = rememberNavController()
    val goBack: () -> Unit = { navigation.popBackStack() }

    NavHost(navController = navigation, startDestination = "tasks") {
        composable("tasks") {
            val state by model.uiState.collectAsStateWithLifecycle()
            TasksScreen(
                state = state,
                onSelectDate = model::selectDate,
                onMoveDate = model::moveDate,
                onSort = model::setSort,
                onAdd = { navigation.navigate("new/${it.toEpochDay()}") { launchSingleTop = true } },
                onOpen = { navigation.navigate("details/$it") { launchSingleTop = true } },
            )
        }
        composable("new/{day}", arguments = listOf(navArgument("day") { type = NavType.LongType })) {
            val date = LocalDate.ofEpochDay(requireNotNull(it.arguments).getLong("day"))
            TaskEditorScreen(null, date, goBack, model::save)
        }
        composable("details/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) {
            val id = requireNotNull(it.arguments).getLong("id")
            val loaded = loadedTask(model, id)
            TaskDetailsScreen(
                task = loaded?.task,
                loading = loaded == null,
                onBack = goBack,
                onEdit = { navigation.navigate("edit/$id") { launchSingleTop = true } },
                onDelete = model::delete,
            )
        }
        composable("edit/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) {
            val id = requireNotNull(it.arguments).getLong("id")
            val loaded = loadedTask(model, id)
            val task = loaded?.task
            if (task == null) {
                TaskStatusScreen(loading = loaded == null, onBack = goBack)
            } else {
                TaskEditorScreen(task, task.date(), goBack, model::save)
            }
        }
    }
}

private data class LoadedTask(val task: Task?)

@Composable
private fun loadedTask(model: TasksViewModel, id: Long): LoadedTask? {
    val taskFlow = remember(model, id) { model.observeTask(id).map(::LoadedTask) }
    val loaded by taskFlow.collectAsStateWithLifecycle(initialValue = null)
    return loaded
}
