package com.yourname.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yourname.myapplication.db.AppDatabase
import com.yourname.myapplication.model.Scenario
import com.yourname.myapplication.model.Step
import com.yourname.myapplication.repository.ScenarioRepository
import com.yourname.myapplication.ui.DashboardScreen
import com.yourname.myapplication.ui.ScenarioViewModel
import com.yourname.myapplication.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = ScenarioRepository(applicationContext)
        val database = AppDatabase.getDatabase(applicationContext)
        val resultDao = database.userResultDao()
        
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val viewModel: ScenarioViewModel = viewModel(factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        @Suppress("UNCHECKED_CAST")
                        return ScenarioViewModel(repository, resultDao) as T
                    }
                })
                
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(viewModel)
                }
            }
        }
    }
}

@Composable
fun AppNavigation(viewModel: ScenarioViewModel) {
    val currentScenario by viewModel.currentScenario.collectAsState()
    val currentStep by viewModel.currentStep.collectAsState()
    val score by viewModel.score.collectAsState()
    val scenarios by viewModel.scenarios.collectAsState()
    var showDashboard by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Quit Simulation?") },
            text = { Text("Are you sure you want to exit the current scenario? Your progress will be lost.") },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    viewModel.reset()
                }) {
                    Text("Exit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    when {
        showDashboard -> {
            BackHandler { showDashboard = false }
            DashboardScreen(viewModel) { showDashboard = false }
        }
        currentScenario == null -> {
            ScenarioListScreen(
                scenarios = scenarios, 
                onSelect = { viewModel.startScenario(it.id) },
                onViewDashboard = { showDashboard = true }
            )
        }
        currentStep?.isTerminal == true -> {
            BackHandler { viewModel.reset() }
            ResultScreen(currentScenario!!, currentStep!!, score) { viewModel.reset() }
        }
        else -> {
            BackHandler { showExitDialog = true }
            currentStep?.let {
                ScenarioEngineScreen(currentScenario!!, it, score, onBack = { showExitDialog = true }) { choice -> 
                    viewModel.makeChoice(choice) 
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScenarioListScreen(
    scenarios: List<Scenario>, 
    onSelect: (Scenario) -> Unit,
    onViewDashboard: () -> Unit
) {
    Scaffold(
        topBar = { 
            TopAppBar(
                title = { Text("Incident Simulator", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onViewDashboard) {
                        Icon(Icons.Default.Assessment, contentDescription = "Dashboard")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) 
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
        ) {
            item {
                Text(
                    text = "Select a Training Scenario",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(scenarios) { scenario ->
                ScenarioCard(scenario, onSelect)
            }
        }
    }
}

@Composable
fun ScenarioCard(scenario: Scenario, onSelect: (Scenario) -> Unit) {
    val icon = when (scenario.type.lowercase()) {
        "phishing" -> Icons.Default.Email
        "ransomware" -> Icons.Default.Lock
        "insider threat" -> Icons.Default.Person
        else -> Icons.Default.Security
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable { onSelect(scenario) },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = scenario.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = scenario.description,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScenarioEngineScreen(scenario: Scenario, step: Step, score: Int, onBack: () -> Unit, onChoice: (String) -> Unit) {
    Scaffold(
        topBar = { 
            TopAppBar(
                title = { 
                    Column {
                        Text("Simulation Active", style = MaterialTheme.typography.titleSmall)
                        Text(scenario.title, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) 
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ScoreBadge(score)
            
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = scenario.description,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.secondary
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(
                    text = step.text,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(24.dp),
                    textAlign = TextAlign.Center
                )
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            step.choices?.forEach { choice ->
                Button(
                    onClick = { onChoice(choice.text) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .height(56.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(text = choice.text, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
fun ScoreBadge(score: Int) {
    val color = when {
        score > 0 -> Color(0xFF4CAF50)
        score < 0 -> Color(0xFFF44336)
        else -> MaterialTheme.colorScheme.outline
    }
    
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(2.dp, color)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Star, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Score: $score",
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(scenario: Scenario, step: Step, score: Int, onReset: () -> Unit) {
    Scaffold(
        topBar = { 
            TopAppBar(
                title = { 
                    Column {
                        Text("Scenario Complete", style = MaterialTheme.typography.titleSmall)
                        Text(scenario.title, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onReset) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            ) 
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val isSuccess = score >= 0
            val icon = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.Error
            val color = if (isSuccess) Color(0xFF4CAF50) else Color(0xFFF44336)

            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = color
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "Final Score: $score", style = MaterialTheme.typography.headlineLarge, color = color)
            
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = scenario.description, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)

            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = step.text,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            step.feedback?.let {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Lessons Learned",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(48.dp))
            
            Button(
                onClick = onReset,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Return to Mission Selection")
            }
        }
    }
}
