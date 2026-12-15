package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdmissionChance
import com.example.data.model.Area
import com.example.data.model.SchoolClasses
import com.example.data.model.Student
import com.example.data.model.UiState
import com.example.ui.components.ChanceBadge
import com.example.ui.components.ErrorSection
import com.example.ui.components.LoadingSection
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldAccentLight
import com.example.ui.theme.LocalSchoolDarkTheme
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.NavyTertiary
import com.example.ui.theme.chanceColorsForTheme
import com.example.util.BengaliFormatters
import com.example.util.BengaliPdfGenerator
import kotlinx.coroutines.launch

private enum class StudentListDisplayMode {
    PDF_TABLE,
    PDF_CARDS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentListScreen(
    studentsState: UiState<List<Student>>,
    filteredStudents: List<Student>,
    areas: List<Area>,
    searchQuery: String,
    selectedAreaFilter: String?,
    selectedClassFilter: String?,
    selectedChanceFilter: AdmissionChance?,
    onSearchQueryChange: (String) -> Unit,
    onAreaFilterChange: (String?) -> Unit,
    onClassFilterChange: (String?) -> Unit,
    onChanceFilterChange: (AdmissionChance?) -> Unit,
    onClearFilters: () -> Unit,
    onEditStudent: (Student) -> Unit,
    onDeleteStudent: (String, () -> Unit) -> Unit,
    onNotifyMessage: (String) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    focusStudentId: String? = null,
    onConsumeFocusStudent: () -> Unit = {}
) {
    BackHandler {
        onBack()
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalSchoolDarkTheme.current
    val actionButtonNavy = if (isDark) NavyTertiary else NavyPrimary

    var selectedStudent by remember { mutableStateOf<Student?>(null) }
    var deleteCandidate by remember { mutableStateOf<Student?>(null) }
    var pdfTargetStudent by remember { mutableStateOf<Student?>(null) }
    var pdfListTargetStudents by remember { mutableStateOf<List<Student>?>(null) }
    var pdfListSubtitle by remember { mutableStateOf<String?>(null) }
    var showBulkPdfDialog by remember { mutableStateOf(false) }
    var downloadAllScope by remember { mutableStateOf(true) }
    var areaDropdownExpanded by remember { mutableStateOf(false) }
    var classDropdownExpanded by remember { mutableStateOf(false) }
    var filtersExpanded by remember { mutableStateOf(false) }
    var displayMode by remember { mutableStateOf(StudentListDisplayMode.PDF_TABLE) }

    LaunchedEffect(focusStudentId, studentsState) {
        val targetId = focusStudentId
        if (!targetId.isNullOrBlank() && studentsState is UiState.Success) {
            val matched = studentsState.data.firstOrNull { it.id == targetId }
            if (matched != null) {
                selectedStudent = matched
            }
            onConsumeFocusStudent()
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val student = pdfTargetStudent
        pdfTargetStudent = null
        if (uri != null && student != null) {
            scope.launch {
                val res = BengaliPdfGenerator.writeStudentPdfToUri(context, student, uri)
                res.fold(
                    onSuccess = {
                        onNotifyMessage("‘${student.studentName}’-এর বাংলা পিডিএফ সংরক্ষণ করা হয়েছে।")
                    },
                    onFailure = {
                        onNotifyMessage("পিডিএফ সংরক্ষণ করা যায়নি। আবার চেষ্টা করুন।")
                    }
                )
            }
        }
    }

    val saveListPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val list = pdfListTargetStudents
        val subtitle = pdfListSubtitle
        pdfListTargetStudents = null
        pdfListSubtitle = null
        if (uri != null && list != null) {
            scope.launch {
                val res = BengaliPdfGenerator.writeStudentsListPdfToUri(context, list, uri, subtitle)
                res.fold(
                    onSuccess = {
                        onNotifyMessage("${BengaliFormatters.toBengaliDigits(list.size)} জন শিক্ষার্থীর তালিকা পিডিএফ সংরক্ষিত হয়েছে।")
                    },
                    onFailure = {
                        onNotifyMessage("তালিকা পিডিএফ সংরক্ষণ করা যায়নি। আবার চেষ্টা করুন।")
                    }
                )
            }
        }
    }

    val launchPdfDownload = remember(savePdfLauncher) {
        { student: Student ->
            pdfTargetStudent = student
            savePdfLauncher.launch(BengaliPdfGenerator.suggestedPdfFileName(student))
        }
    }
    val selectStudentCard = remember {
        { student: Student ->
            selectedStudent = student
        }
    }

    fun launchPdfShareOrView(student: Student) {
        scope.launch {
            val res = BengaliPdfGenerator.createShareableStudentPdf(context, student)
            res.fold(
                onSuccess = { uri ->
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "রফিকরাজু ক্যাডেট স্কুল - ${student.studentName}")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "পিডিএফ দেখুন বা শেয়ার করুন"))
                },
                onFailure = {
                    onNotifyMessage("পিডিএফ তৈরি করতে সমস্যা হয়েছে।")
                }
            )
        }
    }

    fun launchBulkListDownload(list: List<Student>, subtitle: String?) {
        if (list.isEmpty()) {
            onNotifyMessage("ডাউনলোড করার মতো কোনো শিক্ষার্থী নেই।")
            return
        }
        pdfListTargetStudents = list
        pdfListSubtitle = subtitle
        saveListPdfLauncher.launch(BengaliPdfGenerator.suggestedListPdfFileName())
    }

    fun launchBulkListShare(list: List<Student>, subtitle: String?) {
        if (list.isEmpty()) {
            onNotifyMessage("শেয়ার করার মতো কোনো শিক্ষার্থী নেই।")
            return
        }
        scope.launch {
            val res = BengaliPdfGenerator.createShareableStudentsListPdf(context, list, subtitle)
            res.fold(
                onSuccess = { uri ->
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "রফিকরাজু ক্যাডেট স্কুল - শিক্ষার্থী ভর্তি তালিকা")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "তালিকা পিডিএফ দেখুন বা শেয়ার করুন"))
                },
                onFailure = {
                    onNotifyMessage("তালিকা পিডিএফ তৈরি করা যায়নি।")
                }
            )
        }
    }

    when (studentsState) {
        is UiState.Loading -> LoadingSection("শিক্ষার্থীদের তালিকা লোড হচ্ছে…")
        is UiState.Error -> ErrorSection(studentsState.message, onRetry)
        is UiState.Success -> {
            val allStudents = studentsState.data
            val allFilterAreas = remember(areas, allStudents) {
                (areas.map { it.name } + allStudents.map { it.areaName })
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .sorted()
            }

            val allFilterClasses = remember(allStudents) {
                val extraLegacy = if (allStudents.any { it.studentClass.isBlank() }) {
                    listOf(SchoolClasses.UNSPECIFIED)
                } else {
                    emptyList()
                }
                val extraCustom = allStudents
                    .map { it.resolvedClass() }
                    .filter { it !in SchoolClasses.ALL && it != SchoolClasses.UNSPECIFIED }
                    .distinct()
                    .sorted()
                SchoolClasses.ALL + extraCustom + extraLegacy
            }
            val activeFilterCount = listOfNotNull(
                selectedAreaFilter,
                selectedClassFilter,
                selectedChanceFilter
            ).size
            val hasAnyFilter = searchQuery.isNotBlank() || activeFilterCount > 0
            val activeSubtitle = remember(selectedClassFilter, selectedAreaFilter, selectedChanceFilter) {
                buildList {
                    selectedClassFilter?.let { add("শ্রেণি: $it") }
                    selectedAreaFilter?.let { add("এলাকা: $it") }
                    selectedChanceFilter?.let { add(it.labelBn) }
                }.joinToString(" • ").ifBlank { null }
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 900.dp)
                ) {
                    // Compact Search + Controls Header
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    placeholder = {
                                        Text(
                                            text = stringResource(id = R.string.search_hint),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Filled.PersonSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotBlank()) {
                                            IconButton(onClick = { onSearchQueryChange("") }) {
                                                Icon(Icons.Filled.Clear, contentDescription = "অনুসন্ধান মুছুন")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("student_search_input")
                                )

                                // Filter Drawer Toggle Button
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (filtersExpanded || activeFilterCount > 0) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (activeFilterCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { filtersExpanded = !filtersExpanded }
                                        .testTag("toggle_filters_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.FilterAlt,
                                            contentDescription = "ফিল্টার",
                                            tint = if (activeFilterCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (activeFilterCount > 0) {
                                                "ফিল্টার (${BengaliFormatters.toBengaliDigits(activeFilterCount)})"
                                            } else {
                                                "ফিল্টার"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (activeFilterCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = filtersExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ExposedDropdownMenuBox(
                                            expanded = areaDropdownExpanded,
                                            onExpandedChange = { areaDropdownExpanded = !areaDropdownExpanded },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            OutlinedTextField(
                                                value = selectedAreaFilter ?: stringResource(id = R.string.all_areas),
                                                onValueChange = {},
                                                readOnly = true,
                                                label = { Text("এলাকা", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                leadingIcon = {
                                                    Icon(Icons.Filled.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                                                },
                                                trailingIcon = {
                                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = areaDropdownExpanded)
                                                },
                                                singleLine = true,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                    .fillMaxWidth()
                                                    .testTag("filter_area_dropdown")
                                            )
                                            ExposedDropdownMenu(
                                                expanded = areaDropdownExpanded,
                                                onDismissRequest = { areaDropdownExpanded = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(id = R.string.all_areas)) },
                                                    onClick = {
                                                        onAreaFilterChange(null)
                                                        areaDropdownExpanded = false
                                                    }
                                                )
                                                allFilterAreas.forEach { areaName ->
                                                    DropdownMenuItem(
                                                        text = { Text(areaName) },
                                                        onClick = {
                                                            onAreaFilterChange(areaName)
                                                            areaDropdownExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        ExposedDropdownMenuBox(
                                            expanded = classDropdownExpanded,
                                            onExpandedChange = { classDropdownExpanded = !classDropdownExpanded },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            OutlinedTextField(
                                                value = selectedClassFilter ?: stringResource(id = R.string.all_classes),
                                                onValueChange = {},
                                                readOnly = true,
                                                label = { Text("শ্রেণি", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                leadingIcon = {
                                                    Icon(Icons.Filled.School, contentDescription = null, modifier = Modifier.size(18.dp))
                                                },
                                                trailingIcon = {
                                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = classDropdownExpanded)
                                                },
                                                singleLine = true,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                    .fillMaxWidth()
                                                    .testTag("filter_class_dropdown")
                                            )
                                            ExposedDropdownMenu(
                                                expanded = classDropdownExpanded,
                                                onDismissRequest = { classDropdownExpanded = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(id = R.string.all_classes)) },
                                                    onClick = {
                                                        onClassFilterChange(null)
                                                        classDropdownExpanded = false
                                                    }
                                                )
                                                allFilterClasses.forEach { classLabel ->
                                                    DropdownMenuItem(
                                                        text = { Text(classLabel) },
                                                        onClick = {
                                                            onClassFilterChange(classLabel)
                                                            classDropdownExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = selectedChanceFilter == null,
                                            onClick = { onChanceFilterChange(null) },
                                            label = { Text(stringResource(id = R.string.all_chances)) },
                                            modifier = Modifier.testTag("filter_chance_all")
                                        )
                                        AdmissionChance.entries.forEach { chance ->
                                            FilterChip(
                                                selected = selectedChanceFilter == chance,
                                                onClick = {
                                                    onChanceFilterChange(
                                                        if (selectedChanceFilter == chance) null else chance
                                                    )
                                                },
                                                label = { Text(chance.labelBn) },
                                                modifier = Modifier.testTag("filter_chance_${chance.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }

                            // Mode Switcher (PDF Table | Cards) + Clear Filters + PDF Export Action
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    ) {
                                        Row(modifier = Modifier.padding(3.dp)) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (displayMode == StudentListDisplayMode.PDF_TABLE) actionButtonNavy else Color.Transparent,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { displayMode = StudentListDisplayMode.PDF_TABLE }
                                                    .testTag("display_mode_table")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.TableChart,
                                                        contentDescription = null,
                                                        tint = if (displayMode == StudentListDisplayMode.PDF_TABLE) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = "টেবিল",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (displayMode == StudentListDisplayMode.PDF_TABLE) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (displayMode == StudentListDisplayMode.PDF_CARDS) actionButtonNavy else Color.Transparent,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { displayMode = StudentListDisplayMode.PDF_CARDS }
                                                    .testTag("display_mode_cards")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.ViewAgenda,
                                                        contentDescription = null,
                                                        tint = if (displayMode == StudentListDisplayMode.PDF_CARDS) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = "কার্ড",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (displayMode == StudentListDisplayMode.PDF_CARDS) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (hasAnyFilter) {
                                        TextButton(
                                            onClick = onClearFilters,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.testTag("clear_all_filters_button")
                                        ) {
                                            Text(
                                                text = "ফিল্টার মুছুন",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        downloadAllScope = !hasAnyFilter
                                        showBulkPdfDialog = true
                                    },
                                    enabled = allStudents.isNotEmpty(),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = actionButtonNavy,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("download_all_students_pdf_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PictureAsPdf,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "পিডিএফ তালিকা",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }

                    if (filteredStudents.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Filled.PersonSearch,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (allStudents.isEmpty()) {
                                        "এখনও কোনো শিক্ষার্থী যোগ করা হয়নি"
                                    } else {
                                        "আপনার খোঁজার সাথে মিলে এমন কোনো শিক্ষার্থী পাওয়া যায়নি"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    } else if (displayMode == StudentListDisplayMode.PDF_TABLE) {
                        // Official PDF Register Table Mode (matches BengaliPdfGenerator.renderStudentsListPdf)
                        PdfRegisterSheetView(
                            students = filteredStudents,
                            filterSubtitle = activeSubtitle,
                            onRowClick = selectStudentCard,
                            onDownloadPdfClick = launchPdfDownload,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        )
                    } else {
                        // PDF-Styled Institutional Card Mode (matches BengaliPdfGenerator.renderStudentPdf)
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item(key = "pdf_banner_header", contentType = "header") {
                                PdfSheetHeaderCard(
                                    studentCount = filteredStudents.size,
                                    filterSubtitle = activeSubtitle
                                )
                            }
                            itemsIndexed(
                                items = filteredStudents,
                                key = { _, student -> student.id },
                                contentType = { _, _ -> "student_card" }
                            ) { index, student ->
                                PdfStyledStudentCard(
                                    serialNumber = index + 1,
                                    student = student,
                                    onCardClick = selectStudentCard,
                                    onDownloadPdfClick = launchPdfDownload
                                )
                            }
                            item(key = "list_bottom_spacer", contentType = "spacer") {
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }

            // Bulk Columnar PDF Download Dialog
            if (showBulkPdfDialog) {
                val hasFilterDifference = filteredStudents.size != allStudents.size ||
                    selectedClassFilter != null ||
                    selectedAreaFilter != null ||
                    selectedChanceFilter != null
                val targetList = if (downloadAllScope || !hasFilterDifference) allStudents else filteredStudents
                val dialogSubtitle = if (!downloadAllScope && hasFilterDifference) activeSubtitle else null
                val highlightNavy = MaterialTheme.colorScheme.primary
                AlertDialog(
                    onDismissRequest = { showBulkPdfDialog = false },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.TableChart,
                                contentDescription = null,
                                tint = highlightNavy
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("শিক্ষার্থী তালিকা পিডিএফ")
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "সব শিক্ষার্থীর তথ্য সিরিয়াল অনুযায়ী কলাম আকারে সাজানো পিডিএফ হিসেবে ডাউনলোড করুন।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "কলাম: সিরিয়াল • নাম • শ্রেণি • বাবার নাম • এলাকা • ফোন নম্বর",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = highlightNavy,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }

                            if (hasFilterDifference) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { downloadAllScope = true }
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (downloadAllScope) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = highlightNavy
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("সকল শিক্ষার্থী (${BengaliFormatters.toBengaliDigits(allStudents.size)} জন)")
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { downloadAllScope = false }
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (!downloadAllScope) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = highlightNavy
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("শুধু ফিল্টারকৃত (${BengaliFormatters.toBengaliDigits(filteredStudents.size)} জন)")
                                    }
                                }
                            } else {
                                Text(
                                    text = "মোট ${BengaliFormatters.toBengaliDigits(allStudents.size)} জন শিক্ষার্থীর তথ্য যুক্ত হবে।",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        showBulkPdfDialog = false
                                        launchBulkListShare(targetList, dialogSubtitle)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("শেয়ার", maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        showBulkPdfDialog = false
                                        launchBulkListDownload(targetList, dialogSubtitle)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .testTag("confirm_bulk_pdf_download_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = actionButtonNavy,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ডাউনলোড", maxLines = 1)
                                }
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { showBulkPdfDialog = false }) {
                            Text("বন্ধ করুন")
                        }
                    }
                )
            }
        }
    }

    // Polished, PDF-Styled Student Profile Modal Sheet
    val detailStudent = selectedStudent
    if (detailStudent != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedStudent = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            StudentProfileSheetContent(
                student = detailStudent,
                onCallPhone = {
                    val dialNumber = BengaliFormatters.normalizeMobile(detailStudent.mobileNumber)
                    if (dialNumber.isNotBlank()) {
                        val dialIntent = Intent(
                            Intent.ACTION_DIAL,
                            Uri.parse("tel:$dialNumber")
                        )
                        context.startActivity(dialIntent)
                    }
                },
                onDownloadPdf = { launchPdfDownload(detailStudent) },
                onSharePdf = { launchPdfShareOrView(detailStudent) },
                onEdit = {
                    selectedStudent = null
                    onEditStudent(detailStudent)
                },
                onDelete = { deleteCandidate = detailStudent }
            )
        }
    }

    // Delete Confirmation Dialog
    val candidate = deleteCandidate
    if (candidate != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(stringResource(id = R.string.delete_student_confirm_title)) },
            text = {
                Text("‘${candidate.studentName}’-এর ভর্তি তথ্য স্থায়ীভাবে মুছে ফেলা হবে।")
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteCandidate = null
                        onDeleteStudent(candidate.id) {
                            selectedStudent = null
                        }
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
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

/**
 * Mirrors Page 1 banner & summary strip from BengaliPdfGenerator.renderStudentsListPdf
 */
@Composable
private fun PdfSheetHeaderCard(
    studentCount: Int,
    filterSubtitle: String?
) {
    val isDark = LocalSchoolDarkTheme.current
    val infoBg = if (isDark) Color(0xFF172B49) else Color(0xFFEEF3FA)
    val frameBorder = if (isDark) Color(0xFF2B4163) else Color(0xFFC7D5E8)
    val primaryText = MaterialTheme.colorScheme.primary
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, frameBorder, RoundedCornerShape(14.dp))
    ) {
        // Navy Blue Institutional Header Banner + Gold Stripe
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(NavyPrimary, NavySecondary)))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.school_logo),
                    contentDescription = stringResource(id = R.string.app_name),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.dp, GoldAccent, CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "শিক্ষাই জাতির মেরুদন্ড  •  কৈয়াদী বাজার শাখা",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFDCE7F7),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = NavySecondary,
                        border = BorderStroke(0.9.dp, GoldAccent)
                    ) {
                        Text(
                            text = if (!filterSubtitle.isNullOrBlank()) {
                                "ভর্তি তালিকা • $filterSubtitle"
                            } else {
                                "সকল শিক্ষার্থীর ভর্তি তালিকা"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = GoldAccentLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(GoldAccent)
        )

        // Summary Info Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(infoBg)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "মোট শিক্ষার্থী: ${BengaliFormatters.toBengaliDigits(studentCount)} জন",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )
            Text(
                text = "বিস্তারিত দেখতে সারিতে ট্যাপ করুন",
                style = MaterialTheme.typography.labelSmall,
                color = secondaryText
            )
        }
    }
}

/**
 * Interactive multi-column Register Table matching BengaliPdfGenerator.renderStudentsListPdf
 */
@Composable
private fun PdfRegisterSheetView(
    students: List<Student>,
    filterSubtitle: String?,
    onRowClick: (Student) -> Unit,
    onDownloadPdfClick: (Student) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalSchoolDarkTheme.current
    val outerFrameColor = if (isDark) Color(0xFF3E6196) else NavyPrimary
    val cellBorderColor = if (isDark) Color(0xFF2B4163) else Color(0xFFC7D5E8)
    val zebraBgColor = if (isDark) Color(0xFF172844) else Color(0xFFF4F7FC)
    val rowBgColor = MaterialTheme.colorScheme.surface
    val headerDividerColor = Color(0xFF2B4C7E)
    val hScrollState = rememberScrollState()

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PdfSheetHeaderCard(
            studentCount = students.size,
            filterSubtitle = filterSubtitle
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(rowBgColor)
                .border(1.2.dp, outerFrameColor, RoundedCornerShape(12.dp))
        ) {
            val baseColsWidth = 56.dp + 138.dp + 82.dp + 122.dp + 102.dp + 114.dp + 54.dp // 668.dp
            val extraWidth = (maxWidth - baseColsWidth).coerceAtLeast(0.dp)
            val colSerial = 56.dp
            val colName = 138.dp + (extraWidth * 0.35f)
            val colClass = 82.dp + (extraWidth * 0.12f)
            val colFather = 122.dp + (extraWidth * 0.25f)
            val colArea = 102.dp + (extraWidth * 0.16f)
            val colPhone = 114.dp + (extraWidth * 0.12f)
            val colPdf = 54.dp
            val totalTableWidth = colSerial + colName + colClass + colFather + colArea + colPhone + colPdf

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(hScrollState)
            ) {
                // Table Header Row (Navy + Gold bottom line)
                Column(modifier = Modifier.width(totalTableWidth)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .background(NavyPrimary),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TableHeaderCell("সিরিয়াল", colSerial, TextAlign.Center)
                        VerticalDivider(color = headerDividerColor, thickness = 1.dp)
                        TableHeaderCell("শিক্ষার্থীর নাম", colName, TextAlign.Start)
                        VerticalDivider(color = headerDividerColor, thickness = 1.dp)
                        TableHeaderCell("শ্রেণি", colClass, TextAlign.Center)
                        VerticalDivider(color = headerDividerColor, thickness = 1.dp)
                        TableHeaderCell("বাবার নাম", colFather, TextAlign.Start)
                        VerticalDivider(color = headerDividerColor, thickness = 1.dp)
                        TableHeaderCell("এলাকার নাম", colArea, TextAlign.Start)
                        VerticalDivider(color = headerDividerColor, thickness = 1.dp)
                        TableHeaderCell("ফোন নম্বর", colPhone, TextAlign.Start)
                        VerticalDivider(color = headerDividerColor, thickness = 1.dp)
                        TableHeaderCell("পিডিএফ", colPdf, TextAlign.Center)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(GoldAccent)
                    )
                }

                // Table Rows
                LazyColumn(
                    modifier = Modifier
                        .width(totalTableWidth)
                        .weight(1f)
                ) {
                    itemsIndexed(
                        items = students,
                        key = { _, s -> s.id },
                        contentType = { _, _ -> "pdf_table_row" }
                    ) { index, student ->
                        val rowBg = if (index % 2 == 1) zebraBgColor else rowBgColor
                        PdfTableDataRow(
                            serial = index + 1,
                            student = student,
                            rowBackground = rowBg,
                            borderColor = cellBorderColor,
                            colSerial = colSerial,
                            colName = colName,
                            colClass = colClass,
                            colFather = colFather,
                            colArea = colArea,
                            colPhone = colPhone,
                            colPdf = colPdf,
                            onRowClick = onRowClick,
                            onDownloadPdfClick = onDownloadPdfClick
                        )
                    }
                    item(key = "table_footer", contentType = "footer") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isDark) Color(0xFF14243D) else Color(0xFFEEF3FA))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "রফিকরাজু ক্যাডেট স্কুল • অনলাইন ভর্তি ব্যবস্থাপনা",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "মোট ${BengaliFormatters.toBengaliDigits(students.size)} জন শিক্ষার্থী",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TableHeaderCell(
    title: String,
    width: Dp,
    align: TextAlign
) {
    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .padding(horizontal = 6.dp),
        contentAlignment = if (align == TextAlign.Center) Alignment.Center else Alignment.CenterStart
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = align,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PdfTableDataRow(
    serial: Int,
    student: Student,
    rowBackground: Color,
    borderColor: Color,
    colSerial: Dp,
    colName: Dp,
    colClass: Dp,
    colFather: Dp,
    colArea: Dp,
    colPhone: Dp,
    colPdf: Dp,
    onRowClick: (Student) -> Unit,
    onDownloadPdfClick: (Student) -> Unit
) {
    val serialBn = remember(serial) { BengaliFormatters.toBengaliDigits(serial) }
    val resolvedClass = remember(student.studentClass) { student.resolvedClass() }
    val resolvedChance = remember(student.admissionChance) { student.resolvedChance() }
    val mobileBn = remember(student.mobileNumber) {
        BengaliFormatters.toBengaliDigits(student.mobileNumber).ifBlank { "-" }
    }
    val (chanceBg, chanceFg) = chanceColorsForTheme(resolvedChance)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBackground)
            .clickable { onRowClick(student) }
            .testTag("student_card_${student.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Serial Column
            Box(
                modifier = Modifier
                    .width(colSerial)
                    .fillMaxHeight()
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = serialBn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }
            VerticalDivider(color = borderColor, thickness = 0.9.dp)

            // Student Name + small status dot/tag
            Column(
                modifier = Modifier
                    .width(colName)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = student.studentName.ifBlank { "-" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = chanceBg
                ) {
                    Text(
                        text = resolvedChance.labelBn,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = chanceFg,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                    )
                }
            }
            VerticalDivider(color = borderColor, thickness = 0.9.dp)

            // Class Column
            Box(
                modifier = Modifier
                    .width(colClass)
                    .fillMaxHeight()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = resolvedClass,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            VerticalDivider(color = borderColor, thickness = 0.9.dp)

            // Father Column
            Box(
                modifier = Modifier
                    .width(colFather)
                    .fillMaxHeight()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = student.fatherName.ifBlank { "-" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            VerticalDivider(color = borderColor, thickness = 0.9.dp)

            // Area Column
            Box(
                modifier = Modifier
                    .width(colArea)
                    .fillMaxHeight()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = student.areaName.ifBlank { "-" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            VerticalDivider(color = borderColor, thickness = 0.9.dp)

            // Mobile Column
            Box(
                modifier = Modifier
                    .width(colPhone)
                    .fillMaxHeight()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = mobileBn,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            VerticalDivider(color = borderColor, thickness = 0.9.dp)

            // PDF Download Button Column
            Box(
                modifier = Modifier
                    .width(colPdf)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = { onDownloadPdfClick(student) },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("card_pdf_button_${student.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = stringResource(id = R.string.download_pdf),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = borderColor, thickness = 0.9.dp)
    }
}

/**
 * Alternative Card Mode: Mirrors the Hero + Structured Two-Column Table of BengaliPdfGenerator.renderStudentPdf
 */
@Composable
private fun PdfStyledStudentCard(
    serialNumber: Int,
    student: Student,
    onCardClick: (Student) -> Unit,
    onDownloadPdfClick: (Student) -> Unit
) {
    val isDark = LocalSchoolDarkTheme.current
    val resolvedChance = remember(student.admissionChance) { student.resolvedChance() }
    val resolvedClass = remember(student.studentClass) { student.resolvedClass() }
    val mobileBn = remember(student.mobileNumber) {
        BengaliFormatters.toBengaliDigits(student.mobileNumber).ifBlank { "নম্বর নেই" }
    }
    val serialBn = remember(serialNumber) { BengaliFormatters.toBengaliDigits(serialNumber) }
    val softHeaderTint = if (isDark) Color(0xFF172B49) else Color(0xFFECF2FB)
    val tableTint = if (isDark) Color(0xFF14243D) else Color(0xFFF5F8FD)
    val borderColor = if (isDark) Color(0xFF2B4163) else Color(0xFFC7D5E8)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick(student) }
            .testTag("student_card_${student.id}")
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            // Left Navy + Gold institutional strip (matches single-student PDF hero card)
            Column(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(NavyPrimary)
                )
                Box(
                    modifier = Modifier
                        .height(14.dp)
                        .fillMaxWidth()
                        .background(GoldAccent)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                // Header strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(softHeaderTint)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(NavyPrimary)
                            .border(1.5.dp, GoldAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = serialBn,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = student.studentName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "শ্রেণি: $resolvedClass",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    ChanceBadge(chance = resolvedChance)
                    IconButton(
                        onClick = { onDownloadPdfClick(student) },
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("card_pdf_button_${student.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = stringResource(id = R.string.download_pdf),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(color = borderColor, thickness = 0.9.dp)

                // Structured 2-row mini PDF table
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .background(tableTint)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "পিতা: ${student.fatherName.ifBlank { "-" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        color = borderColor,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Text(
                        text = "এলাকা: ${student.areaName.ifBlank { "-" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(0.85f)
                    )
                }

                HorizontalDivider(color = borderColor, thickness = 0.9.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Phone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = mobileBn,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "মাতা: ${student.motherName.ifBlank { "-" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Full Profile Modal Sheet matching BengaliPdfGenerator.renderStudentPdf
 */
@Composable
private fun StudentProfileSheetContent(
    student: Student,
    onCallPhone: () -> Unit,
    onDownloadPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = LocalSchoolDarkTheme.current
    val actionButtonNavy = if (isDark) NavyTertiary else NavyPrimary
    val borderColor = if (isDark) Color(0xFF2B4163) else Color(0xFFC7D5E8)
    val zebraBg = if (isDark) Color(0xFF14243D) else Color(0xFFF5F8FD)

    val initialChar = remember(student.studentName) {
        student.studentName.trim().firstOrNull()?.toString() ?: "শ"
    }
    val resolvedClass = remember(student.studentClass) { student.resolvedClass() }
    val resolvedChance = remember(student.admissionChance) { student.resolvedChance() }
    val hasMobile = remember(student.mobileNumber) {
        BengaliFormatters.normalizeMobile(student.mobileNumber).isNotBlank()
    }
    val mobileBn = remember(student.mobileNumber) {
        BengaliFormatters.toBengaliDigits(student.mobileNumber)
    }
    val createdAtText = remember(student.createdAt) {
        BengaliFormatters.formatDateTime(student.createdAt)
    }
    val updatedAtText = remember(student.updatedAt, student.createdAt) {
        BengaliFormatters.formatDateTime(student.updatedAt ?: student.createdAt)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Institutional Navy Blue & Gold Header Card (matches renderStudentPdf)
        Card(
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(colors = listOf(NavyPrimary, NavySecondary))
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(2.dp, GoldAccent, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initialChar,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = NavyPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ভর্তিচ্ছু শিক্ষার্থী • শ্রেণি: $resolvedClass",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldAccentLight
                                )
                                Text(
                                    text = student.studentName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                ChanceBadge(chance = resolvedChance)
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.18f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = GoldAccentLight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = student.areaName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = if (hasMobile) 0.16f else 0.10f),
                                modifier = if (hasMobile) {
                                    Modifier.clickable(onClick = onCallPhone)
                                } else {
                                    Modifier
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Call,
                                        contentDescription = if (hasMobile) "কল করুন" else null,
                                        tint = if (hasMobile) Color(0xFF8EF0C0) else Color.White.copy(alpha = 0.55f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = mobileBn.ifBlank { "নম্বর উল্লেখ নেই" },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (hasMobile) Color.White else Color.White.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(GoldAccent)
                )
            }
        }

        // 2. Section 1: PDF-Styled Structured Table
        PdfProfileTableSection(
            title = "১. শিক্ষার্থী ও অভিভাবকের তথ্য",
            rows = listOf(
                "শিক্ষার্থীর নাম" to student.studentName,
                "শ্রেণি" to resolvedClass,
                "পিতার নাম" to student.fatherName,
                "মাতার নাম" to student.motherName
            ),
            borderColor = borderColor,
            zebraBg = zebraBg
        )

        // 3. Section 2: Contact, Area & Timeline Table
        PdfProfileTableSection(
            title = "২. এলাকা, যোগাযোগ ও ভর্তি সংক্রান্ত তথ্য",
            rows = listOf(
                "এলাকার নাম" to student.areaName,
                "মোবাইল নম্বর" to mobileBn,
                "ভর্তি সম্ভাবনা" to resolvedChance.labelBn,
                "তথ্য নথিভুক্তির তারিখ" to createdAtText,
                "সর্বশেষ হালনাগাদ" to updatedAtText
            ),
            borderColor = borderColor,
            zebraBg = zebraBg,
            trailingActionRowIndex = if (hasMobile) 1 else -1,
            onCallPhone = if (hasMobile) onCallPhone else null
        )

        // 4. PDF & Management Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onDownloadPdf,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("detail_download_pdf_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = actionButtonNavy,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    Icons.Filled.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(id = R.string.download_pdf),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onSharePdf,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("detail_share_pdf_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    Icons.Filled.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "শেয়ার / দেখুন",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onEdit,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("detail_edit_student_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(id = R.string.edit_action))
            }

            OutlinedButton(
                onClick = onDelete,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("detail_delete_student_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(id = R.string.delete_action))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun PdfProfileTableSection(
    title: String,
    rows: List<Pair<String, String>>,
    borderColor: Color,
    zebraBg: Color,
    trailingActionRowIndex: Int = -1,
    onCallPhone: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        // Navy Section Header Bar + Gold Line (matches renderStudentPdf)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavyPrimary)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(GoldAccent)
        )

        rows.forEachIndexed { index, (label, value) ->
            val rowBg = if (index % 2 == 0) zebraBg else MaterialTheme.colorScheme.surface
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .background(rowBg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.40f)
                        .fillMaxHeight()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                VerticalDivider(color = borderColor, thickness = 0.9.dp)
                Row(
                    modifier = Modifier
                        .weight(0.60f)
                        .fillMaxHeight()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = value.ifBlank { "উল্লেখ নেই" },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (index == trailingActionRowIndex && onCallPhone != null) {
                        OutlinedButton(
                            onClick = onCallPhone,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("কল", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (index < rows.lastIndex) {
                HorizontalDivider(color = borderColor, thickness = 0.9.dp)
            }
        }
    }
}
