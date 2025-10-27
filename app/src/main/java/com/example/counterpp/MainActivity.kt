package com.example.counterpp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.counterpp.ui.theme.CounterPPTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ------------------ VIEWMODEL ------------------
class CounterViewModel : ViewModel() {
    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> = _count.asStateFlow()

    private val _autoMode = MutableStateFlow(false)
    val autoMode: StateFlow<Boolean> = _autoMode.asStateFlow()

    private val _interval = MutableStateFlow(3_000L) // default 3 seconds
    val interval: StateFlow<Long> = _interval.asStateFlow()

    private var autoJobActive = false

    fun increment() {
        _count.value++
    }

    fun decrement() {
        _count.value--
    }

    fun reset() {
        _count.value = 0
    }

    fun toggleAutoMode() {
        _autoMode.value = !_autoMode.value
        if (_autoMode.value && !autoJobActive) startAutoIncrement()
    }

    fun setInterval(seconds: Int) {
        _interval.value = (seconds * 1000L).coerceAtLeast(1000L)
    }

    private fun startAutoIncrement() {
        viewModelScope.launch {
            autoJobActive = true
            while (_autoMode.value) {
                delay(_interval.value)
                _count.value++
            }
            autoJobActive = false
        }
    }
}

// ------------------ MAIN ACTIVITY ------------------
class MainActivity : ComponentActivity() {

    private val viewModel: CounterViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CounterPPTheme {
                CounterApp(viewModel)
            }
        }
    }
}

// ------------------ APP ------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CounterApp(viewModel: CounterViewModel) {
    val count by viewModel.count.collectAsState()
    val autoMode by viewModel.autoMode.collectAsState()
    val interval by viewModel.interval.collectAsState()

    var showSettings by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (showSettings) "Settings" else "Counter++") },
                actions = {
                    IconButton(onClick = { showSettings = !showSettings }) {
                        Icon(
                            imageVector = if (showSettings)
                                Icons.Filled.ArrowBack
                            else Icons.Filled.Settings,
                            contentDescription = null
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (showSettings) {
            SettingsScreen(
                modifier = Modifier.padding(innerPadding),
                currentInterval = (interval / 1000).toInt(),
                onIntervalChange = { viewModel.setInterval(it) }
            )
        } else {
            CounterScreen(
                modifier = Modifier.padding(innerPadding),
                count = count,
                autoMode = autoMode,
                onIncrement = { viewModel.increment() },
                onDecrement = { viewModel.decrement() },
                onReset = { viewModel.reset() },
                onToggleAuto = { viewModel.toggleAutoMode() }
            )
        }
    }
}

// ------------------ COUNTER SCREEN ------------------
@Composable
fun CounterScreen(
    modifier: Modifier = Modifier,
    count: Int,
    autoMode: Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onReset: () -> Unit,
    onToggleAuto: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Count: $count",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Auto mode: ${if (autoMode) "ON" else "OFF"}",
            style = MaterialTheme.typography.titleMedium,
            color = if (autoMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(onClick = onDecrement) { Text("-1") }
            Button(onClick = onReset, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)) {
                Text("Reset")
            }
            Button(onClick = onIncrement) { Text("+1") }
        }

        Button(
            onClick = onToggleAuto,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (autoMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        ) {
            Text(if (autoMode) "Stop Auto" else "Start Auto")
        }
    }
}

// ------------------ SETTINGS SCREEN ------------------
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    currentInterval: Int,
    onIntervalChange: (Int) -> Unit
) {
    var intervalText by remember { mutableStateOf(currentInterval.toString()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.titleLarge)

        OutlinedTextField(
            value = intervalText,
            onValueChange = {
                intervalText = it.filter { c -> c.isDigit() }
                val value = intervalText.toIntOrNull()
                if (value != null) onIntervalChange(value)
            },
            label = { Text("Auto increment interval (seconds)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            "Current interval: $currentInterval seconds",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
