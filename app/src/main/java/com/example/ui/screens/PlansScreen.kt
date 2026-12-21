package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.ReadingPlanEntity
import com.example.data.local.UserPreferences
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalNoorColors
import com.example.ui.viewmodel.ReadingStats
import java.util.Calendar
import java.util.Locale

@Composable
fun PlansScreen(
    preferences: UserPreferences,
    plans: List<ReadingPlanEntity>,
    stats: ReadingStats,
    journalCount: Int,
    onStartBuiltInPlan: (String) -> Unit,
    onCreateCustomPlan: (String, String, Int, Int) -> Unit,
    onActivatePlan: (String) -> Unit,
    onDeletePlan: (String) -> Unit,
    onLogReadingSession: (Int, Int, Int) -> Unit,
    onUpdateReminder: (Boolean, Int, Int) -> Unit,
    onShowToast: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val noorColors = LocalNoorColors.current
    var showCustomPlanDialog by remember { mutableStateOf(false) }
    var showReminderTimeDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateReminder(true, preferences.reminderHour, preferences.reminderMinute)
            onShowToast("Daily reminder scheduled")
        } else {
            onShowToast("Notifications permission was not granted")
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(strings.plansTitle, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.encouragingNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Encouraging Progress & Streak Summary
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, noorColors.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTile(
                                label = strings.streakDays,
                                value = "${stats.currentStreak}d",
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                label = strings.longestStreak,
                                value = "${stats.longestStreak}d",
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                label = strings.completion,
                                value = "${(stats.completionPercent * 100).toInt()}%",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { stats.completionPercent },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {
                                onLogReadingSession(4, 30, 15)
                                onShowToast(strings.loggedReadingToast)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("log_today_reading_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.logReadingToday)
                        }
                    }
                }
            }

            // 2. Active & Saved Reading Plans
            if (plans.isNotEmpty()) {
                items(plans, key = { it.id }) { plan ->
                    val pct = if (plan.totalTarget > 0) {
                        (plan.completedAmount.toFloat() / plan.totalTarget.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (plan.active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (plan.active) MaterialTheme.colorScheme.primary else noorColors.cardBorder
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(plan.title, style = MaterialTheme.typography.titleMedium)
                                    val unit = when (plan.planType) {
                                        "JUZ_DAILY" -> "Juz"
                                        "CUSTOM_VERSES" -> "verses"
                                        "CUSTOM_MINUTES" -> "min"
                                        else -> "pages"
                                    }
                                    Text(
                                        text = "${plan.completedAmount} / ${plan.totalTarget} $unit • ${plan.dailyTarget} $unit/day",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!plan.active) {
                                    TextButton(onClick = { onActivatePlan(plan.id) }) { Text("Set Active") }
                                }
                                IconButton(onClick = { onDeletePlan(plan.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { pct },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }

            // 3. Built-in Guided Plans + Custom Plan Creator
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.builtInPlans, style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        onClick = { showCustomPlanDialog = true },
                        modifier = Modifier.testTag("create_custom_plan_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.customPlan)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple("KHATM_30", "Finish Quran in 30 Days", "20 pages/day • ~4 pages after each prayer"),
                        Triple("JUZ_DAILY", "1 Juz a Day", "30 Juz • Gentle daily Juz milestone"),
                        Triple("RAMADAN", "Ramadan Khatm", "30 days • Full blessed month companion")
                    ).forEach { (type, title, subtitle) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, noorColors.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = {
                                        onStartBuiltInPlan(type)
                                        onShowToast("Started $title")
                                    },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) { Text("Start") }
                            }
                        }
                    }
                }
            }

            // 4. Daily Push-Notification Reminder
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, noorColors.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(strings.dailyReminder, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "%s: %02d:%02d",
                                            strings.reminderTime,
                                            preferences.reminderHour,
                                            preferences.reminderMinute
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = preferences.reminderEnabled,
                                onCheckedChange = { enable ->
                                    if (enable) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            onUpdateReminder(true, preferences.reminderHour, preferences.reminderMinute)
                                        }
                                    } else {
                                        onUpdateReminder(false, preferences.reminderHour, preferences.reminderMinute)
                                    }
                                },
                                modifier = Modifier.testTag("daily_reminder_switch")
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { showReminderTimeDialog = true }) {
                            Text("${strings.reminderTime} (${String.format(Locale.US, "%02d:%02d", preferences.reminderHour, preferences.reminderMinute)})")
                        }
                    }
                }
            }

            // 5. Monthly Reading History Calendar
            item {
                ReadingHistoryCalendarCard(
                    loggedEpochDays = stats.loggedEpochDays,
                    cardBorder = noorColors.cardBorder
                )
            }

            // 6. Encouraging Goal Achievements
            item {
                Text(strings.milestones, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                val achievements = listOf(
                    Triple("First Light", "Log your first reading session", stats.totalPagesRead > 0 || stats.totalVersesRead > 0),
                    Triple("Quiet Habit", "Read 3 days in a row", stats.longestStreak >= 3),
                    Triple("Steadfast Heart", "Reach a 7-day reading streak", stats.longestStreak >= 7),
                    Triple("First Juz", "Complete 20 pages of the Quran", stats.totalPagesRead >= 20),
                    Triple("Reflective Soul", "Write a spiritual journal reflection", journalCount > 0),
                    Triple("Halfway Light", "Reach 50% of your reading plan", stats.completionPercent >= 0.5f)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    achievements.forEach { (title, desc, earned) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = if (earned) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (earned) noorColors.goldAccent else noorColors.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (earned) Icons.Rounded.EmojiEvents else Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = if (earned) noorColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, style = MaterialTheme.typography.titleSmall)
                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (earned) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Unlocked", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }

    if (showCustomPlanDialog) {
        var planTitle by remember { mutableStateOf("My Daily Quran Plan") }
        var planType by remember { mutableStateOf("CUSTOM_PAGES") }
        var dailyAmount by remember { mutableStateOf("4") }
        var totalDays by remember { mutableStateOf("30") }

        AlertDialog(
            onDismissRequest = { showCustomPlanDialog = false },
            title = { Text(strings.createCustomPlan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = planTitle,
                        onValueChange = { planTitle = it },
                        label = { Text("Plan Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "CUSTOM_PAGES" to "Pages",
                            "CUSTOM_VERSES" to "Verses",
                            "CUSTOM_MINUTES" to "Minutes"
                        ).forEach { (type, label) ->
                            FilterChip(
                                selected = planType == type,
                                onClick = { planType = type },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dailyAmount,
                            onValueChange = { dailyAmount = it.filter(Char::isDigit).take(3) },
                            label = { Text("Per day") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = totalDays,
                            onValueChange = { totalDays = it.filter(Char::isDigit).take(3) },
                            label = { Text("Days") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val daily = (dailyAmount.toIntOrNull() ?: 4).coerceAtLeast(1)
                    val days = (totalDays.toIntOrNull() ?: 30).coerceAtLeast(1)
                    val total = (daily * days).coerceIn(1, 6236)
                    onCreateCustomPlan(planTitle, planType, daily, total)
                    showCustomPlanDialog = false
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomPlanDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showReminderTimeDialog) {
        var hour by remember { mutableIntStateOf(preferences.reminderHour) }
        var minute by remember { mutableIntStateOf(preferences.reminderMinute) }

        AlertDialog(
            onDismissRequest = { showReminderTimeDialog = false },
            title = { Text(strings.reminderTime) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            OutlinedButton(onClick = { hour = (hour + 1) % 24 }) { Text("+") }
                            Text(String.format(Locale.US, "%02d", hour), style = MaterialTheme.typography.headlineMedium)
                            OutlinedButton(onClick = { hour = (hour + 23) % 24 }) { Text("-") }
                        }
                        Text(":", style = MaterialTheme.typography.headlineMedium)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            OutlinedButton(onClick = { minute = (minute + 5) % 60 }) { Text("+") }
                            Text(String.format(Locale.US, "%02d", minute), style = MaterialTheme.typography.headlineMedium)
                            OutlinedButton(onClick = { minute = (minute + 55) % 60 }) { Text("-") }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateReminder(preferences.reminderEnabled, hour, minute)
                    showReminderTimeDialog = false
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showReminderTimeDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ReadingHistoryCalendarCard(
    loggedEpochDays: Set<Long>,
    cardBorder: androidx.compose.ui.graphics.Color
) {
    val strings = LocalAppStrings.current
    val cal = remember { Calendar.getInstance() }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val todayDom = cal.get(Calendar.DAY_OF_MONTH)
    val todayEpoch = System.currentTimeMillis() / 86_400_000L

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(strings.readingHistory, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            val weeks = (1..daysInMonth).chunked(7)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                weeks.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        week.forEach { dayOfMonth ->
                            val epoch = todayEpoch - (todayDom - dayOfMonth)
                            val read = epoch in loggedEpochDays
                            val isToday = dayOfMonth == todayDom
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            read -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.primaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        read -> MaterialTheme.colorScheme.onPrimary
                                        isToday -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                        repeat(7 - week.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
