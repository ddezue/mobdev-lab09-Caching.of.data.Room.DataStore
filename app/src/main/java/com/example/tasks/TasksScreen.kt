package com.example.tasks

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.tasks.data.Task
import com.example.tasks.data.TaskSort
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    state: TasksUiState?,
    onSelectDate: (LocalDate) -> Unit,
    onMoveDate: (Long) -> Unit,
    onSort: (TaskSort) -> Unit,
    onAdd: (LocalDate) -> Unit,
    onOpen: (Long) -> Unit,
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
        floatingActionButton = {
            if (state != null) {
                val newTask = stringResource(R.string.new_task)
                ExtendedFloatingActionButton(
                    onClick = { onAdd(state.preferences.date) },
                    text = { Text(newTask) },
                    icon = { Text("+", style = MaterialTheme.typography.titleLarge) },
                    modifier = Modifier.semantics { contentDescription = newTask },
                )
            }
        },
    ) { padding ->
        if (state == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DateSelector(state.preferences.date, onSelectDate, onMoveDate)
                SortSelector(state.preferences.sort, onSort)
                if (state.tasks.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.empty_day),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.tasks, key = { it.id }) { task ->
                            TaskCard(task) { onOpen(task.id) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DateSelector(
    date: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    onMoveDate: (Long) -> Unit,
) {
    val context = LocalContext.current
    val previousDay = stringResource(R.string.previous_day)
    val nextDay = stringResource(R.string.next_day)
    val pickDate = stringResource(R.string.pick_date)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(
            onClick = { onMoveDate(-1) },
            enabled = date > LocalDate.now(),
            modifier = Modifier.semantics { contentDescription = previousDay },
        ) { Text("‹", style = MaterialTheme.typography.headlineSmall) }
        OutlinedButton(
            onClick = { showDatePicker(context, date, onSelectDate) },
            modifier = Modifier.weight(1f).semantics { contentDescription = pickDate },
        ) { Text(date.formatted(), style = MaterialTheme.typography.titleMedium) }
        IconButton(
            onClick = { onMoveDate(1) },
            modifier = Modifier.semantics { contentDescription = nextDay },
        ) { Text("›", style = MaterialTheme.typography.headlineSmall) }
    }
}

@Composable
private fun SortSelector(sort: TaskSort, onSort: (TaskSort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(stringResource(R.string.current_sort, sort.label()))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            TaskSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label()) },
                    onClick = {
                        expanded = false
                        onSort(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun TaskSort.label(): String = stringResource(
    when (this) {
        TaskSort.DATE_ASCENDING -> R.string.sort_ascending
        TaskSort.DATE_DESCENDING -> R.string.sort_descending
        TaskSort.TITLE -> R.string.sort_title
    }
)

@Composable
private fun TaskCard(task: Task, onOpen: () -> Unit) {
    ElevatedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = task.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = task.time().formatted(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = task.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal fun showDatePicker(context: Context, date: LocalDate, onSelect: (LocalDate) -> Unit) {
    DatePickerDialog(
        context,
        { _, year, month, day -> onSelect(LocalDate.of(year, month + 1, day)) },
        date.year,
        date.monthValue - 1,
        date.dayOfMonth,
    ).show()
}

internal fun LocalDate.formatted(): String = format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))

internal fun LocalTime.formatted(): String = format(DateTimeFormatter.ofPattern("HH:mm"))
