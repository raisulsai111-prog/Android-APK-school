package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.util.BengaliFormatters
import com.example.util.BengaliPdfGenerator
import kotlinx.coroutines.launch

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
    onBack: () -> Unit
) {
    BackHandler {
        onBack()
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedStudent by remember { mutableStateOf<Student?>(null) }
    var deleteCandidate by remember { mutableStateOf<Student?>(null) }
    var pdfTargetStudent by remember { mutableStateOf<Student?>(null) }
    var pdfListTargetStudents by remember { mutableStateOf<List<Student>?>(null) }
    var pdfListSubtitle by remember { mutableStateOf<String?>(null) }
    var showBulkPdfDialog by remember { mutableStateOf(false) }
    var downloadAllScope by remember { mutableStateOf(true) }
    var areaDropdownExpanded by remember { mutableStateOf(false) }
    var classDropdownExpanded by remember { mutableStateOf(false) }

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
            val hasAnyFilter = searchQuery.isNotBlank() ||
                selectedAreaFilter != null ||
                selectedClassFilter != null ||
                selectedChanceFilter != null

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                ) {
                    // Search, Area + Class Filters & Bulk List PDF Download Header
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = {
                                    Text(
                                        text = stringResource(id = R.string.search_hint),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.PersonSearch, contentDescription = null)
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotBlank()) {
                                        IconButton(onClick = { onSearchQueryChange("") }) {
                                            Icon(Icons.Filled.Clear, contentDescription = "অনুসন্ধান মুছুন")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("student_search_input")
                            )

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
                                        shape = RoundedCornerShape(14.dp),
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
                                        shape = RoundedCornerShape(14.dp),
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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "মোট: ${BengaliFormatters.toBengaliDigits(filteredStudents.size)} জন",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (hasAnyFilter) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        TextButton(
                                            onClick = onClearFilters,
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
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
                                        containerColor = NavyPrimary,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("download_all_students_pdf_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.TableChart,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "সব তালিকা ডাউনলোড",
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
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = filteredStudents,
                                key = { it.id },
                                contentType = { "student_card" }
                            ) { student ->
                                StudentListCard(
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
                val activeSubtitle = if (!downloadAllScope && hasFilterDifference) {
                    buildList {
                        selectedClassFilter?.let { add("শ্রেণি: $it") }
                        selectedAreaFilter?.let { add("এলাকা: $it") }
                        selectedChanceFilter?.let { add(it.labelBn) }
                    }.joinToString(" • ").ifBlank { null }
                } else {
                    null
                }
                AlertDialog(
                    onDismissRequest = { showBulkPdfDialog = false },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.TableChart,
                                contentDescription = null,
                                tint = NavyPrimary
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
                                    color = NavyPrimary,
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
                                            tint = NavyPrimary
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
                                            tint = NavyPrimary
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
                                        launchBulkListShare(targetList, activeSubtitle)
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
                                        launchBulkListDownload(targetList, activeSubtitle)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .testTag("confirm_bulk_pdf_download_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NavyPrimary,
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

    // Polished, Well-Organized Student Profile Modal Sheet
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
                    val dialIntent = Intent(
                        Intent.ACTION_DIAL,
                        Uri.parse("tel:${BengaliFormatters.normalizeMobile(detailStudent.mobileNumber)}")
                    )
                    context.startActivity(dialIntent)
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

@Composable
private fun StudentProfileSheetContent(
    student: Student,
    onCallPhone: () -> Unit,
    onDownloadPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val initialChar = remember(student.studentName) {
        student.studentName.trim().firstOrNull()?.toString() ?: "শ"
    }
    val resolvedClass = remember(student.studentClass) { student.resolvedClass() }
    val resolvedChance = remember(student.admissionChance) { student.resolvedChance() }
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
        // 1. Navy Blue Profile Header Card
        Card(
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(colors = listOf(NavyPrimary, NavySecondary))
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(2.5.dp, GoldAccent, CircleShape),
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
                                text = "শিক্ষার্থী প্রোফাইল • $resolvedClass",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFFE29A)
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
                                tint = Color(0xFFFFE29A),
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
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.clickable(onClick = onCallPhone)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Call,
                                    contentDescription = "কল করুন",
                                    tint = Color(0xFF8EF0C0),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = mobileBn,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Family Details Card
        ProfileSectionCard(
            title = "পারিবারিক ও শ্রেণি তথ্য",
            icon = Icons.Filled.FamilyRestroom
        ) {
            ProfileFieldTile(
                icon = Icons.Filled.Person,
                label = "শিক্ষার্থীর নাম",
                value = student.studentName
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProfileFieldTile(
                icon = Icons.Filled.School,
                label = "শ্রেণি",
                value = resolvedClass
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProfileFieldTile(
                icon = Icons.Filled.FamilyRestroom,
                label = "পিতার নাম",
                value = student.fatherName
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProfileFieldTile(
                icon = Icons.Filled.FamilyRestroom,
                label = "মাতার নাম",
                value = student.motherName
            )
        }

        // 3. Contact & Area Card
        ProfileSectionCard(
            title = "যোগাযোগ ও এলাকা",
            icon = Icons.Filled.LocationOn
        ) {
            ProfileFieldTile(
                icon = Icons.Filled.LocationOn,
                label = "এলাকার নাম",
                value = student.areaName
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    ProfileFieldTile(
                        icon = Icons.Filled.Phone,
                        label = "মোবাইল নম্বর",
                        value = mobileBn
                    )
                }
                OutlinedButton(
                    onClick = onCallPhone,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("কল", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // 4. Admission & Record Timeline Card
        ProfileSectionCard(
            title = "ভর্তি ও নথিভুক্তি বিবরণ",
            icon = Icons.Filled.Verified
        ) {
            ProfileFieldTile(
                icon = Icons.Filled.Verified,
                label = "ভর্তি সম্ভাবনা",
                value = resolvedChance.labelBn
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProfileFieldTile(
                icon = Icons.Filled.Event,
                label = "নথিভুক্তির সময়",
                value = createdAtText
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProfileFieldTile(
                icon = Icons.Filled.Event,
                label = "সর্বশেষ হালনাগাদ",
                value = updatedAtText
            )
        }

        // 5. PDF & Management Action Buttons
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
                    containerColor = NavyPrimary,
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
private fun ProfileSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = NavyPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = NavyPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            content()
        }
    }
}

@Composable
private fun ProfileFieldTile(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value.ifBlank { "উল্লেখ নেই" },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun StudentListCard(
    student: Student,
    onCardClick: (Student) -> Unit,
    onDownloadPdfClick: (Student) -> Unit
) {
    val resolvedChance = remember(student.admissionChance) { student.resolvedChance() }
    val resolvedClass = remember(student.studentClass) { student.resolvedClass() }
    val mobileBn = remember(student.mobileNumber) {
        BengaliFormatters.toBengaliDigits(student.mobileNumber)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick(student) }
            .testTag("student_card_${student.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = student.studentName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "পিতা: ${student.fatherName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                ChanceBadge(chance = resolvedChance)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = GoldAccent.copy(alpha = 0.18f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.School,
                                    contentDescription = null,
                                    tint = NavyPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = resolvedClass,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NavyPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = student.areaName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Phone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = mobileBn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = { onDownloadPdfClick(student) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("card_pdf_button_${student.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = stringResource(id = R.string.download_pdf),
                        tint = NavyPrimary
                    )
                }
            }
        }
    }
}
