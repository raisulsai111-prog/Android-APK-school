package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Area
import com.example.data.model.Student
import com.example.data.model.UiState
import com.example.ui.components.ErrorSection
import com.example.ui.components.LoadingSection
import com.example.ui.theme.LocalSchoolDarkTheme
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyTertiary
import com.example.util.BengaliFormatters

@Composable
fun AreaManagementScreen(
    areasState: UiState<List<Area>>,
    students: List<Student>,
    isSubmitting: Boolean,
    onAddArea: (String, () -> Unit) -> Unit,
    onUpdateArea: (String, String, () -> Unit) -> Unit,
    onDeleteArea: (String) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        onBack()
    }

    var newAreaName by remember { mutableStateOf("") }
    var editingArea by remember { mutableStateOf<Area?>(null) }
    var editAreaNameInput by remember { mutableStateOf("") }
    var deletingArea by remember { mutableStateOf<Area?>(null) }

    when (areasState) {
        is UiState.Loading -> LoadingSection("এলাকার তালিকা লোড হচ্ছে…")
        is UiState.Error -> ErrorSection(areasState.message, onRetry)
        is UiState.Success -> {
            val areas = areasState.data
            val studentCountByArea = remember(students) {
                students.groupingBy { it.areaName }.eachCount()
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Text(
                            text = stringResource(id = R.string.area_management_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "নতুন এলাকা যুক্ত করুন",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                OutlinedTextField(
                                    value = newAreaName,
                                    onValueChange = { newAreaName = it },
                                    label = { Text(stringResource(id = R.string.label_area_name)) },
                                    placeholder = { Text(stringResource(id = R.string.new_area_hint)) },
                                    leadingIcon = { Icon(Icons.Filled.AddLocationAlt, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("area_name_input")
                                )
                                Button(
                                    onClick = {
                                        val clean = BengaliFormatters.cleanInput(newAreaName)
                                        if (clean.isNotBlank()) {
                                            onAddArea(clean) {
                                                newAreaName = ""
                                            }
                                        }
                                    },
                                    enabled = newAreaName.isNotBlank() && !isSubmitting,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("add_area_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (LocalSchoolDarkTheme.current) NavyTertiary else NavyPrimary,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.add_area_button),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }

                    if (areas.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocationCity,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "এখনও কোনো এলাকা যোগ করা হয়নি",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "উপরের বক্সে বাজার পাড়া, স্কুল পাড়া বা নতুন পাড়ার মতো এলাকার নাম লিখে যোগ করুন।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            Text(
                                text = "সংরক্ষিত এলাকাসমূহ (${BengaliFormatters.toBengaliDigits(areas.size)}টি)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        items(
                            items = areas,
                            key = { it.id },
                            contentType = { "area_card" }
                        ) { area ->
                            val count = studentCountByArea[area.name] ?: 0
                            val countText = remember(count) {
                                "${BengaliFormatters.toBengaliDigits(count)} জন শিক্ষার্থী"
                            }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.LocationOn,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = area.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = countText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            editingArea = area
                                            editAreaNameInput = area.name
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("edit_area_${area.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = stringResource(id = R.string.edit_action),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { deletingArea = area },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("delete_area_${area.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = stringResource(id = R.string.delete_action),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "areas_bottom_spacer", contentType = "spacer") {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    // Edit Area Dialog
    val areaToEdit = editingArea
    if (areaToEdit != null) {
        AlertDialog(
            onDismissRequest = { editingArea = null },
            title = { Text(stringResource(id = R.string.edit_area_title)) },
            text = {
                OutlinedTextField(
                    value = editAreaNameInput,
                    onValueChange = { editAreaNameInput = it },
                    label = { Text(stringResource(id = R.string.label_area_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = BengaliFormatters.cleanInput(editAreaNameInput)
                        if (clean.isNotBlank()) {
                            onUpdateArea(areaToEdit.id, clean) {
                                editingArea = null
                            }
                        }
                    },
                    enabled = editAreaNameInput.isNotBlank() && !isSubmitting
                ) {
                    Text("হালনাগাদ")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingArea = null }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // Delete Area Confirmation Dialog
    val areaToDelete = deletingArea
    if (areaToDelete != null) {
        AlertDialog(
            onDismissRequest = { deletingArea = null },
            title = { Text(stringResource(id = R.string.delete_area_confirm_title)) },
            text = {
                Text("‘${areaToDelete.name}’ এলাকাটি তালিকা থেকে মুছে যাবে, তবে পুরোনো শিক্ষার্থীর সংরক্ষিত তথ্য অক্ষত থাকবে।")
            },
            confirmButton = {
                Button(
                    onClick = {
                        deletingArea = null
                        onDeleteArea(areaToDelete.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    )
                ) {
                    Text(stringResource(id = R.string.delete_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingArea = null }) {
                    Text("বাতিল")
                }
            }
        )
    }
}
