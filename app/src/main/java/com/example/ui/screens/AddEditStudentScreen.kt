package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdmissionChance
import com.example.data.model.Area
import com.example.data.model.SchoolClasses
import com.example.data.model.Student
import com.example.ui.theme.ConfirmedBg
import com.example.ui.theme.ConfirmedText
import com.example.ui.theme.ConsideringBg
import com.example.ui.theme.ConsideringText
import com.example.ui.theme.LocalSchoolDarkTheme
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyTertiary
import com.example.ui.theme.NotSureBg
import com.example.ui.theme.NotSureText
import com.example.util.BengaliFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditStudentScreen(
    editingStudent: Student?,
    areas: List<Area>,
    isSubmitting: Boolean,
    onSaveStudent: (
        studentName: String,
        studentClass: String,
        fatherName: String,
        motherName: String,
        areaId: String,
        areaName: String,
        mobileNumber: String,
        chance: AdmissionChance,
        onSuccess: () -> Unit
    ) -> Unit,
    onQuickAddArea: (name: String, onAdded: () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        onBack()
    }

    var studentName by remember(editingStudent?.id) {
        mutableStateOf(editingStudent?.studentName.orEmpty())
    }
    var selectedClass by remember(editingStudent?.id) {
        mutableStateOf(
            editingStudent?.studentClass
                ?.takeIf { it.isNotBlank() && it != SchoolClasses.UNSPECIFIED }
                .orEmpty()
        )
    }
    var fatherName by remember(editingStudent?.id) {
        mutableStateOf(editingStudent?.fatherName.orEmpty())
    }
    var motherName by remember(editingStudent?.id) {
        mutableStateOf(editingStudent?.motherName.orEmpty())
    }
    var selectedAreaId by remember(editingStudent?.id) {
        mutableStateOf(editingStudent?.areaId.orEmpty())
    }
    var selectedAreaName by remember(editingStudent?.id) {
        mutableStateOf(editingStudent?.areaName.orEmpty())
    }
    var mobileNumber by remember(editingStudent?.id) {
        mutableStateOf(editingStudent?.mobileNumber.orEmpty())
    }
    var admissionChance by remember(editingStudent?.id) {
        mutableStateOf(editingStudent?.resolvedChance() ?: AdmissionChance.CONFIRMED)
    }

    var classMenuExpanded by remember { mutableStateOf(false) }
    var areaMenuExpanded by remember { mutableStateOf(false) }
    var showQuickAddAreaDialog by remember { mutableStateOf(false) }
    var quickAreaNameInput by remember { mutableStateOf("") }
    var pendingSelectAreaName by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }

    // Auto-select newly added quick area once it arrives from snapshot
    LaunchedEffect(areas, pendingSelectAreaName) {
        val target = pendingSelectAreaName ?: return@LaunchedEffect
        val matched = areas.firstOrNull {
            BengaliFormatters.normalizeText(it.name) == BengaliFormatters.normalizeText(target)
        }
        if (matched != null) {
            selectedAreaId = matched.id
            selectedAreaName = matched.name
            pendingSelectAreaName = null
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (editingStudent == null) {
                    stringResource(id = R.string.add_student_title)
                } else {
                    stringResource(id = R.string.edit_student_title)
                },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = studentName,
                        onValueChange = {
                            studentName = it
                            formError = null
                        },
                        label = { Text(stringResource(id = R.string.label_student_name)) },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_name_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    // Class Dropdown (Play, Nursery through Class 10)
                    ExposedDropdownMenuBox(
                        expanded = classMenuExpanded,
                        onExpandedChange = { classMenuExpanded = !classMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedClass,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(id = R.string.label_student_class)) },
                            placeholder = { Text(stringResource(id = R.string.select_class_hint)) },
                            leadingIcon = { Icon(Icons.Filled.School, contentDescription = null) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classMenuExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("class_dropdown_field"),
                            shape = RoundedCornerShape(14.dp)
                        )

                        ExposedDropdownMenu(
                            expanded = classMenuExpanded,
                            onDismissRequest = { classMenuExpanded = false }
                        ) {
                            SchoolClasses.ALL.forEach { classLabel ->
                                DropdownMenuItem(
                                    text = { Text(classLabel) },
                                    onClick = {
                                        selectedClass = classLabel
                                        classMenuExpanded = false
                                        formError = null
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = fatherName,
                        onValueChange = {
                            fatherName = it
                            formError = null
                        },
                        label = { Text(stringResource(id = R.string.label_father_name)) },
                        leadingIcon = { Icon(Icons.Filled.FamilyRestroom, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("father_name_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    OutlinedTextField(
                        value = motherName,
                        onValueChange = {
                            motherName = it
                            formError = null
                        },
                        label = { Text(stringResource(id = R.string.label_mother_name)) },
                        leadingIcon = { Icon(Icons.Filled.FamilyRestroom, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mother_name_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    // Area dropdown + quick add button
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExposedDropdownMenuBox(
                            expanded = areaMenuExpanded,
                            onExpandedChange = { areaMenuExpanded = !areaMenuExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedAreaName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(id = R.string.label_area_name)) },
                                placeholder = { Text(stringResource(id = R.string.select_area_hint)) },
                                leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = areaMenuExpanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("area_dropdown_field"),
                                shape = RoundedCornerShape(14.dp)
                            )

                            ExposedDropdownMenu(
                                expanded = areaMenuExpanded,
                                onDismissRequest = { areaMenuExpanded = false }
                            ) {
                                if (areas.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("কোনো এলাকা যোগ করা হয়নি — নিচের বাটন থেকে যোগ করুন") },
                                        onClick = {
                                            areaMenuExpanded = false
                                            showQuickAddAreaDialog = true
                                        }
                                    )
                                } else {
                                    areas.forEach { area ->
                                        DropdownMenuItem(
                                            text = { Text(area.name) },
                                            onClick = {
                                                selectedAreaId = area.id
                                                selectedAreaName = area.name
                                                areaMenuExpanded = false
                                                formError = null
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    quickAreaNameInput = ""
                                    showQuickAddAreaDialog = true
                                },
                                modifier = Modifier.testTag("quick_add_area_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddLocationAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(id = R.string.quick_add_area))
                            }
                        }
                    }

                    OutlinedTextField(
                        value = mobileNumber,
                        onValueChange = {
                            mobileNumber = it
                            formError = null
                        },
                        label = { Text(stringResource(id = R.string.label_mobile_number)) },
                        placeholder = { Text("উদাহরণ: ০১৭১১-২২৩৩৪৪ (না দিলে খালি রাখুন)") },
                        leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mobile_number_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = stringResource(id = R.string.label_admission_chance),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val options = listOf(
                            AdmissionChance.CONFIRMED to "১. নিশ্চিত",
                            AdmissionChance.CONSIDERING to "২. ভেবে দেখবে",
                            AdmissionChance.NOT_SURE to "৩. নিশ্চিত না"
                        )
                        options.forEach { (chance, title) ->
                            val (bg, fg) = com.example.ui.theme.chanceColorsForTheme(chance)
                            val selected = admissionChance == chance
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) bg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) fg else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.RadioButton) {
                                        admissionChance = chance
                                    }
                                    .testTag("chance_option_${chance.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) fg else MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (selected) fg else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (formError != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = formError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            val cleanStudent = BengaliFormatters.cleanInput(studentName)
                            val cleanClass = BengaliFormatters.cleanInput(selectedClass)
                            val cleanFather = BengaliFormatters.cleanInput(fatherName)
                            val cleanMother = BengaliFormatters.cleanInput(motherName)
                            val cleanArea = BengaliFormatters.cleanInput(selectedAreaName)
                            val normMobile = BengaliFormatters.normalizeMobile(mobileNumber)

                            val error = when {
                                cleanStudent.isBlank() -> "শিক্ষার্থীর নাম লিখুন।"
                                cleanClass.isBlank() -> "শিক্ষার্থীর শ্রেণি নির্বাচন করুন।"
                                cleanFather.isBlank() -> "পিতার নাম লিখুন।"
                                cleanMother.isBlank() -> "মাতার নাম লিখুন।"
                                cleanArea.isBlank() -> "এলাকার নাম নির্বাচন করুন।"
                                !BengaliFormatters.isValidMobile(mobileNumber) -> "সঠিক মোবাইল নম্বর লিখুন (৬-১৫ অঙ্ক) অথবা খালি রাখুন।"
                                else -> null
                            }

                            if (error != null) {
                                formError = error
                                return@Button
                            }

                            onSaveStudent(
                                cleanStudent,
                                cleanClass,
                                cleanFather,
                                cleanMother,
                                selectedAreaId,
                                cleanArea,
                                normMobile,
                                admissionChance
                            ) {
                                if (editingStudent == null) {
                                    studentName = ""
                                    selectedClass = ""
                                    fatherName = ""
                                    motherName = ""
                                    mobileNumber = ""
                                    admissionChance = AdmissionChance.CONFIRMED
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_student_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (LocalSchoolDarkTheme.current) NavyTertiary else NavyPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("সংরক্ষণ হচ্ছে…")
                        } else {
                            Icon(Icons.Filled.Save, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (editingStudent == null) {
                                    stringResource(id = R.string.save_student)
                                } else {
                                    stringResource(id = R.string.update_student)
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    if (editingStudent != null) {
                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cancel_edit_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(stringResource(id = R.string.cancel_edit))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showQuickAddAreaDialog) {
        AlertDialog(
            onDismissRequest = { showQuickAddAreaDialog = false },
            title = { Text(stringResource(id = R.string.quick_add_area)) },
            text = {
                OutlinedTextField(
                    value = quickAreaNameInput,
                    onValueChange = { quickAreaNameInput = it },
                    label = { Text(stringResource(id = R.string.label_area_name)) },
                    placeholder = { Text("যেমন: বাজার পাড়া") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_area_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = BengaliFormatters.cleanInput(quickAreaNameInput)
                        if (trimmed.isNotBlank()) {
                            pendingSelectAreaName = trimmed
                            onQuickAddArea(trimmed) {
                                showQuickAddAreaDialog = false
                            }
                        }
                    },
                    enabled = quickAreaNameInput.isNotBlank() && !isSubmitting
                ) {
                    Text(stringResource(id = R.string.add_area_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickAddAreaDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}
