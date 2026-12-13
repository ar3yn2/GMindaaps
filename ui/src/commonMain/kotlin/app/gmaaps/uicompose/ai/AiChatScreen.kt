package app.gmaaps.ui.compose.ai

import app.gmaaps.core.ui.compose.metroViewModel
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class RecommendationHistory(
    val timestamp: String,
    val action: String,
    val details: String,
    val applied: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatScreen(onBackClick: () -> Unit) {
    val viewModel: AiChatViewModel = metroViewModel()
    var showSuppressionDialog by remember { mutableStateOf(false) }
    var recommendationHistory by remember { mutableStateOf<List<RecommendationHistory>>(emptyList()) }

    val uiState by viewModel.uiState.collectAsState()
    
    // Collect profile-related state from config store
    var profileName by remember { mutableStateOf("По умолчанию") }
    var autoApproveEnabled by remember { mutableStateOf(true) }
    var switchInterval by remember { mutableStateOf(60) }

    LaunchedEffect(Unit) {
        viewModel.uiState.collect { state ->
            if (state is AiChatUiState.UserAction || state is AiChatUiState.AnalysisResult) {
                val now = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(System.currentTimeMillis())
                recommendationHistory = listOf(RecommendationHistory(now, "Обновлено", state.toString(), true)) + recommendationHistory.take(19)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ИИ-помощник") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    if (uiState !is AiChatUiState.CheckingConnection && uiState !is AiChatUiState.TimerInfo) {
                        IconButton(onClick = viewModel::testConnection) {
                            Icon(Icons.Default.Refresh, contentDescription = "Проверить API")
                        }
                    } else {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Row 1: Analyze + Suppression buttons centered
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = viewModel::forceAnalyze,
                        modifier = Modifier.weight(1f).height(48.dp),
                        enabled = uiState !is AiChatUiState.CheckingConnection && uiState !is AiChatUiState.TimerInfo
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Анализировать")
                    }
                    OutlinedButton(onClick = { showSuppressionDialog = true }, modifier = Modifier.weight(1f)) { 
                        Text("Подавление") 
                    }
                }

                // Row 2: Reset config centered
                // Вместо огромной красной кнопки — аккуратная текстовая
                TextButton(
                    onClick = viewModel::resetToDefaults,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Сбросить настройки ИИ")
                }

                // Row 3: Profile management card centered
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    border = androidx.compose.foundation.BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Управление профилями", fontWeight = FontWeight.Bold)
                        }

                        // Current profile + switch button
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text("Текущий: ", style = MaterialTheme.typography.bodyMedium)
                            Text(profileName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            
                            Spacer(modifier = Modifier.weight(1f))
                            
                            OutlinedButton(onClick = viewModel::switchActiveProfile) { 
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Сменить", modifier = Modifier.padding(start = 4.dp))
                            }
                        }

                        // Auto-approve toggle
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Авто-одобрение", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Switch(
                                checked = autoApproveEnabled, 
                                onCheckedChange = { autoApproveEnabled = it; viewModel.toggleProfileAutoApprove(it) }
                            )
                        }

                        // Interval selector
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text("Интервал переключения:", style = MaterialTheme.typography.bodySmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(15, 30, 60, 120).forEach { mins ->
                                    val isSelected = switchInterval == mins
                                    Button(
                                        onClick = { switchInterval = mins; viewModel.updateProfileSwitchInterval(mins) },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    ) { Text("$mins мин") }
                                }
                            }
                        }
                    }
                }

                // Timer info row — only when not suppressed and has data
                uiState.let { state ->
                    if (state is AiChatUiState.TimerInfo) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                formatTimerText(state),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (state.isSuppressed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { 
                val state = uiState
                when (state) {
                    is AiChatUiState.Idle -> ConnectionStatusBar(true, "ИИ-помощник готов к работе")
                    is AiChatUiState.CheckingConnection -> CheckingIndicatorCard("Проверка соединения...")
                    is AiChatUiState.ConnectionResult -> ConnectionStatusBar(state.connected, state.message)
                    is AiChatUiState.AnalysisResult -> AnalysisResultCard(
                        state = state as AiChatUiState.AnalysisResult,
                        onApplyClick = { viewModel.applyRecommendation(it); showSuppressionDialog = false },
                        onRejectClick = { viewModel.rejectRecommendation() }
                    )
                    is AiChatUiState.Recommendation -> RecommendationCard(state as AiChatUiState.Recommendation)
                    is AiChatUiState.UserAction -> UserActionCard(
                        (state as AiChatUiState.UserAction).applied,
                        (state as AiChatUiState.UserAction).message
                    )
                    is AiChatUiState.TimerInfo -> CheckingIndicatorCard(formatTimerText(state))
                }
            }

            if (recommendationHistory.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                                Text("История действий", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            }
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            recommendationHistory.forEach { entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(entry.timestamp, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            entry.action, 
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (entry.applied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                        )
                                        Text("Данные обновлены", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Suppression dialog — fixed to show proper day labels
    if (showSuppressionDialog) {
        AlertDialog(
            onDismissRequest = { showSuppressionDialog = false },
            title = { Text("Подавление рекомендаций") },
            text = { Text("Выберите длительность подавления:") },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(1, 3, 7, 14, 30).forEach { days ->
                        Button(
                            onClick = { 
                                viewModel.applyRecommendation(days)
                                showSuppressionDialog = false 
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (days == 7) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = if (days == 7) Color.White else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) { Text("$days д") }
                    }
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSuppressionDialog = false }) { Text("Отмена") }
            }
        )
    }
}

private fun formatTimerText(timer: AiChatUiState.TimerInfo): String {
    return when {
        timer.isSuppressed && timer.suppressionExpiresAt != null -> {
            val sdf = java.text.SimpleDateFormat("dd.MM HH:mm", java.util.Locale.getDefault())
            "Подавление до: ${sdf.format(timer.suppressionExpiresAt)}"
        }
        timer.nextAnalysisInHours > 0 && !timer.isSuppressed -> {
            "Следующий анализ через: ${String.format("%.1f", timer.nextAnalysisInHours)} ч"
        }
        else -> "Готов к работе"
    }
}

@Composable private fun ConnectionStatusBar(connected: Boolean, message: String) {
    Card(colors = CardDefaults.cardColors(containerColor = if (connected) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer)) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable private fun AnalysisResultCard(
    state: AiChatUiState.AnalysisResult,
    onApplyClick: (Int) -> Unit,
    onRejectClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp), // Закругленные углы
        colors = CardDefaults.cardColors(
            containerColor = if (state.success) MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
            else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
    Column(modifier = Modifier.padding(12.dp)) {
            Text(if (state.success) "Результат анализа" else "Ошибка анализа", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
        // Оставляем только короткое сообщение, без технического мусора
        Spacer(modifier = Modifier.height(4.dp))
        if (state.message.length < 100) { // Показываем только короткие сообщения
            // Вместо сырого текста выводим понятный статус
            val displayMessage = if (state.success) "Анализ завершен успешно" else "Ошибка при анализе"
            Text(displayMessage, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)

            if (state.daysAnalyzed != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text("Проанализировано дней: ${state.daysAnalyzed}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
            
            val stats = mutableListOf<String>()
            if (state.avgGlucose != null) stats.add("Глюкоза: ${String.format("%.0f", state.avgGlucose)}") 
            if (state.tirPercent != null) stats.add("TIR: ${String.format("%.1f", state.tirPercent)}%") 
            if (state.tbrPercent != null) stats.add("TBR: ${String.format("%.1f", state.tbrPercent)}%") 
            if (state.cvPercent != null) stats.add("CV: ${String.format("%.1f", state.cvPercent)}%") 
            
            if (stats.isNotEmpty()) { 
                Spacer(modifier = Modifier.height(4.dp))
                Text(stats.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) 
            }

            val hasChanges = (state.isfChangePercent != null && state.isfChangePercent != 0f) || (state.basalChangePercent != null && state.basalChangePercent != 0f)
            if (hasChanges) {
                Spacer(modifier = Modifier.height(8.dp))
                val changesText = buildString { 
                    if (state.isfChangePercent != null) append("ФЧИ: ${String.format("%.1f", state.isfChangePercent)}%")
                    if (state.basalChangePercent != null) { if (this.isNotEmpty()) append(", "); append("Базальная скорость: ${String.format("%.1f", state.basalChangePercent)}%") }
                }
                Text("Обнаружены изменения:", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onApplyClick(7) }, modifier = Modifier.weight(1f)) { Text("Применить") }
                    OutlinedButton(onClick = onRejectClick, modifier = Modifier.weight(1f)) { Text("Отклонить") }
                }
            } else if (state.confidence != null && !hasChanges) {
                Spacer(modifier = Modifier.height(4.dp)); Text("Уверенность: ${String.format("%.0f", state.confidence * 100)}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (state.recommendationsCount == 0) {
                NoRecommendationsContent()
            }
        } 
    } 
}

@Composable private fun RecommendationCard(state: AiChatUiState.Recommendation) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) { 
        Column(modifier = Modifier.padding(12.dp)) { 
            Text("Рекомендация", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            val isfStr = if (state.isfChangePercent != 0f) "ФЧИ: ${String.format("%.1f", state.isfChangePercent)}%" else ""
            val basalStr = if (state.basalChangePercent != 0f) "Базальная скорость: ${String.format("%.1f", state.basalChangePercent)}%" else ""
            val displayText = listOf(isfStr, basalStr).filter { it.isNotEmpty() }.joinToString(", ")
            Text(displayText.ifBlank { "Профиль в целевом диапазоне" }, style = MaterialTheme.typography.bodyMedium, color = if (displayText.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary)
            if (state.reason.isNotEmpty() && state.reason != "No change needed") { 
                Spacer(modifier = Modifier.height(4.dp))
                Text(state.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) 
            }
        } 
    } 
}

@Composable private fun UserActionCard(applied: Boolean, message: String) { 
    Card(colors = CardDefaults.cardColors(containerColor = if (applied) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer)) { 
        Column(modifier = Modifier.padding(12.dp)) { 
            Text(if (applied) "Рекомендация применена" else "Рекомендация отклонена", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(4.dp)); Text(message, style = MaterialTheme.typography.bodyMedium) 
        } 
    } 
}

@Composable private fun NoRecommendationsContent() { 
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) { 
        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), modifier = Modifier.size(48.dp))
        Text("Рекомендаций нет", fontWeight = FontWeight.Medium, style = MaterialTheme.typography.titleMedium)
        Text("Профиль в пределах целевого диапазона на основе проанализированных данных.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) 
    } 
}

@Composable private fun CheckingIndicatorCard(text: String) { 
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) { 
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) { 
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer) 
        } 
    } 
}
