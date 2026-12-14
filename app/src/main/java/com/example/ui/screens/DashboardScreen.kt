package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdmissionChance
import com.example.data.model.Student
import com.example.data.model.UiState
import com.example.ui.components.ErrorSection
import com.example.ui.components.LoadingSection
import com.example.ui.theme.ConfirmedBg
import com.example.ui.theme.ConfirmedBgDark
import com.example.ui.theme.ConfirmedText
import com.example.ui.theme.ConfirmedTextDark
import com.example.ui.theme.ConsideringBg
import com.example.ui.theme.ConsideringBgDark
import com.example.ui.theme.ConsideringText
import com.example.ui.theme.ConsideringTextDark
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalSchoolDarkTheme
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.NavyTertiary
import com.example.ui.theme.NotSureBg
import com.example.ui.theme.NotSureBgDark
import com.example.ui.theme.NotSureText
import com.example.ui.theme.NotSureTextDark
import com.example.ui.viewmodel.DashboardSummary
import com.example.util.BengaliFormatters

@Composable
fun DashboardScreen(
    studentsState: UiState<List<Student>>,
    summary: DashboardSummary,
    onAddStudentClick: () -> Unit,
    onViewStudentsClick: () -> Unit,
    onClassSelected: (String) -> Unit,
    onRetry: () -> Unit
) {
    val isDark = LocalSchoolDarkTheme.current
    val confirmedAccent = if (isDark) ConfirmedTextDark else ConfirmedText
    val confirmedContainer = if (isDark) ConfirmedBgDark else ConfirmedBg
    val consideringAccent = if (isDark) ConsideringTextDark else ConsideringText
    val consideringContainer = if (isDark) ConsideringBgDark else ConsideringBg
    val notSureAccent = if (isDark) NotSureTextDark else NotSureText
    val notSureContainer = if (isDark) NotSureBgDark else NotSureBg

    when (studentsState) {
        is UiState.Loading -> LoadingSection("ড্যাশবোর্ড তথ্য লোড হচ্ছে…")
        is UiState.Error -> ErrorSection(studentsState.message, onRetry)
        is UiState.Success -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "hero", contentType = "hero") {
                        HeroSummaryCard(
                            totalStudents = summary.totalStudents,
                            onAddStudentClick = onAddStudentClick,
                            onViewStudentsClick = onViewStudentsClick
                        )
                    }

                    item(key = "stat_grid", contentType = "stat_grid") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StatGridCard(
                                    title = stringResource(id = R.string.total_students),
                                    count = summary.totalStudents,
                                    icon = Icons.Filled.Groups,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                StatGridCard(
                                    title = stringResource(id = R.string.chance_confirmed),
                                    count = summary.confirmedCount,
                                    icon = Icons.Filled.CheckCircle,
                                    accentColor = confirmedAccent,
                                    containerColor = confirmedContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StatGridCard(
                                    title = stringResource(id = R.string.chance_considering),
                                    count = summary.consideringCount,
                                    icon = Icons.Filled.Schedule,
                                    accentColor = consideringAccent,
                                    containerColor = consideringContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                StatGridCard(
                                    title = stringResource(id = R.string.chance_not_sure),
                                    count = summary.notSureCount,
                                    icon = Icons.Filled.Cancel,
                                    accentColor = notSureAccent,
                                    containerColor = notSureContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    item(key = "chance_stats", contentType = "stats_card") {
                        ChanceStatsCard(summary = summary)
                    }

                    item(key = "class_stats", contentType = "stats_card") {
                        ClassStatsCard(
                            summary = summary,
                            onClassClick = onClassSelected
                        )
                    }

                    item(key = "area_stats", contentType = "stats_card") {
                        AreaStatsCard(summary = summary)
                    }

                    item(key = "bottom_spacer", contentType = "spacer") {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSummaryCard(
    totalStudents: Int,
    onAddStudentClick: () -> Unit,
    onViewStudentsClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(NavyPrimary, NavySecondary, NavyTertiary)
                    )
                )
                .padding(20.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(id = R.string.dashboard_header_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFFFE29A)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val totalBn = remember(totalStudents) {
                            "মোট ${BengaliFormatters.toBengaliDigits(totalStudents)} জন শিক্ষার্থী"
                        }
                        Text(
                            text = totalBn,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(id = R.string.school_branch),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD6E4F7)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAddStudentClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_add_student_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = NavyPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "নতুন যোগ",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = onViewStudentsClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_view_list_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "তালিকা দেখুন",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatGridCard(
    title: String,
    count: Int,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = containerColor,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                val countBn = remember(count) { BengaliFormatters.toBengaliDigits(count) }
                Text(
                    text = countBn,
                    style = MaterialTheme.typography.headlineMedium,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ChanceStatsCard(summary: DashboardSummary) {
    val isDark = LocalSchoolDarkTheme.current
    val confirmedAccent = if (isDark) ConfirmedTextDark else ConfirmedText
    val confirmedTrack = if (isDark) ConfirmedBgDark else ConfirmedBg
    val consideringAccent = if (isDark) ConsideringTextDark else ConsideringText
    val consideringTrack = if (isDark) ConsideringBgDark else ConsideringBg
    val notSureAccent = if (isDark) NotSureTextDark else NotSureText
    val notSureTrack = if (isDark) NotSureBgDark else NotSureBg

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(id = R.string.chance_stats_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            val total = summary.totalStudents.coerceAtLeast(1)
            ChanceProgressRow(
                label = AdmissionChance.CONFIRMED.labelBn,
                count = summary.confirmedCount,
                total = summary.totalStudents,
                fraction = if (summary.totalStudents == 0) 0f else summary.confirmedCount.toFloat() / total,
                barColor = confirmedAccent,
                trackColor = confirmedTrack
            )
            ChanceProgressRow(
                label = AdmissionChance.CONSIDERING.labelBn,
                count = summary.consideringCount,
                total = summary.totalStudents,
                fraction = if (summary.totalStudents == 0) 0f else summary.consideringCount.toFloat() / total,
                barColor = consideringAccent,
                trackColor = consideringTrack
            )
            ChanceProgressRow(
                label = AdmissionChance.NOT_SURE.labelBn,
                count = summary.notSureCount,
                total = summary.totalStudents,
                fraction = if (summary.totalStudents == 0) 0f else summary.notSureCount.toFloat() / total,
                barColor = notSureAccent,
                trackColor = notSureTrack
            )
        }
    }
}

@Composable
private fun ChanceProgressRow(
    label: String,
    count: Int,
    total: Int,
    fraction: Float,
    barColor: Color,
    trackColor: Color
) {
    val summaryLabel = remember(count, total) {
        val percent = if (total == 0) 0 else ((count * 100f) / total).toInt()
        "${BengaliFormatters.toBengaliDigits(count)} জন (${BengaliFormatters.toBengaliDigits(percent)}%)"
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = summaryLabel,
                style = MaterialTheme.typography.labelMedium,
                color = barColor,
                fontWeight = FontWeight.SemiBold
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50)),
            color = barColor,
            trackColor = trackColor,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun ClassStatsCard(
    summary: DashboardSummary,
    onClassClick: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.School,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(id = R.string.class_stats_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (summary.classBreakdown.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.no_data_yet),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val maxCount = remember(summary.classBreakdown) {
                    summary.classBreakdown.maxOf { it.second }.coerceAtLeast(1)
                }
                summary.classBreakdown.forEach { (className, count) ->
                    key(className) {
                        val countLabel = remember(count) { "${BengaliFormatters.toBengaliDigits(count)} জন" }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onClassClick(className) }
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = className,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = countLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { count.toFloat() / maxCount.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = GoldAccent,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AreaStatsCard(summary: DashboardSummary) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(id = R.string.area_stats_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (summary.areaBreakdown.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.no_data_yet),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val maxCount = remember(summary.areaBreakdown) {
                    summary.areaBreakdown.maxOf { it.second }.coerceAtLeast(1)
                }
                summary.areaBreakdown.forEach { (areaName, count) ->
                    key(areaName) {
                        val countLabel = remember(count) { "${BengaliFormatters.toBengaliDigits(count)} জন" }
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = areaName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = countLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { count.toFloat() / maxCount.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = NavyTertiary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }
    }
}
