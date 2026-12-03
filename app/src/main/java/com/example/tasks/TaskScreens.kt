package com.example.tasks

import android.app.TimePickerDialog
import android.database.sqlite.SQLiteException
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.tasks.data.Task
import java.io.IOException
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.launch

@Composable
fun TaskEditorScreen(
    task: Task?,
    initialDate: LocalDate,
    onBack: () -> Unit,
    onSave: suspend (Task) -> Unit,
) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val storageError = stringResource(R.string.storage_error)
    val scope = rememberCoroutineScope()
    var title by rememberSaveable { mutableStateOf(task?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(task?.description.orEmpty()) }
    var day by rememberSaveable { mutableLongStateOf(initialDate.toEpochDay()) }
    var minute by rememberSaveable {
        mutableIntStateOf(task?.minuteOfDay ?: LocalTime.now().toSecondOfDay() / 60)
    }
    var saving by remember { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(day)
    val time = LocalTime.of(minute / 60, minute % 60)

    TaskPage(if (task == null) R.string.new_task else R.string.edit_task, onBack, snackbar) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).imePadding()
                .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.title)) },
                singleLine = true,
                enabled = !saving,
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.description)) },
                minLines = 3,
                enabled = !saving,
            )
            OutlinedButton(
                onClick = { showDatePicker(context, date) { day = it.toEpochDay() } },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving,
            ) {
                Text(stringResource(R.string.date_value, date.formatted()))
            }
            OutlinedButton(
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, hour, minutes -> minute = hour * 60 + minutes },
                        time.hour,
                        time.minute,
                        true,
                    ).show()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving,
            ) {
                Text(stringResource(R.string.time_value, time.formatted()))
            }
            Button(
                onClick = {
                    if (!saving) {
                        saving = true
                        val edited = Task(title.trim(), description.trim(), day, minute, task?.id ?: 0L)
                        scope.launch {
                            try {
                                if (writeTask(snackbar, storageError) { onSave(edited) }) onBack()
                            } finally {
                                saving = false
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving && title.isNotBlank() && description.isNotBlank(),
            ) { Text(stringResource(R.string.save)) }
        }
    }
}

@Composable
fun TaskDetailsScreen(
    task: Task?,
    loading: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: suspend (Task) -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    val storageError = stringResource(R.string.storage_error)
    val scope = rememberCoroutineScope()
    var showConfirmation by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    if (task == null) {
        TaskStatusScreen(loading = loading || deleting, onBack = onBack)
        return
    }

    TaskPage(R.string.task_details, onBack, snackbar) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding)
                .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(task.title, style = MaterialTheme.typography.headlineMedium)
            Text(
                text = stringResource(R.string.task_schedule, task.date().formatted(), task.time().formatted()),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = task.description,
                modifier = Modifier.padding(vertical = 8.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(onClick = onEdit, enabled = !deleting, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.edit))
            }
            OutlinedButton(
                onClick = { showConfirmation = true },
                enabled = !deleting,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
        }
    }

    if (showConfirmation) {
        AlertDialog(
            onDismissRequest = { showConfirmation = false },
            title = { Text(stringResource(R.string.confirm_delete)) },
            text = { Text(task.title) },
            dismissButton = {
                TextButton(onClick = { showConfirmation = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmation = false
                    deleting = true
                    scope.launch {
                        try {
                            if (writeTask(snackbar, storageError) { onDelete(task) }) onBack()
                        } finally {
                            deleting = false
                        }
                    }
                }) { Text(stringResource(R.string.delete)) }
            },
        )
    }
}

@Composable
fun TaskStatusScreen(loading: Boolean, onBack: () -> Unit) {
    TaskPage(R.string.task_details, onBack) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            if (loading) {
                CircularProgressIndicator()
            } else {
                Text(stringResource(R.string.missing_task))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskPage(
    title: Int,
    onBack: () -> Unit,
    snackbar: SnackbarHostState? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
                },
            )
        },
        snackbarHost = { if (snackbar != null) SnackbarHost(snackbar) },
        content = content,
    )
}

private suspend fun writeTask(
    snackbar: SnackbarHostState,
    errorMessage: String,
    action: suspend () -> Unit,
): Boolean {
    try {
        action()
        return true
    } catch (error: SQLiteException) {
        snackbar.showSnackbar(errorMessage)
    } catch (error: IOException) {
        snackbar.showSnackbar(errorMessage)
    }
    return false
}
