package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AccessState
import com.example.data.model.AdmissionChance
import com.example.data.model.Area
import com.example.data.model.AuthorizedUser
import com.example.data.model.SchoolClasses
import com.example.data.model.Student
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.repository.AdmissionsRepository
import com.example.data.repository.AuthAccessRepository
import com.example.data.repository.friendlyBengaliError
import com.example.util.AdmissionNotificationCoordinator
import com.example.util.AdmissionNotificationHelper
import com.example.util.BackupPayload
import com.example.util.BengaliFormatters
import com.example.util.NetworkMonitor
import com.example.worker.AdmissionSyncWorker
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab {
    DASHBOARD,
    ADD_STUDENT,
    STUDENT_LIST,
    AREAS
}

@Immutable
data class DashboardSummary(
    val totalStudents: Int = 0,
    val confirmedCount: Int = 0,
    val consideringCount: Int = 0,
    val notSureCount: Int = 0,
    val classBreakdown: List<Pair<String, Int>> = emptyList(),
    val areaBreakdown: List<Pair<String, Int>> = emptyList()
)

class AdmissionsViewModel(
    private val admissionsRepository: AdmissionsRepository,
    private val authAccessRepository: AuthAccessRepository,
    private val networkMonitor: NetworkMonitor,
    private val currentUserId: String,
    private val ownsNetworkMonitor: Boolean = true,
    private val appContext: Context? = null
) : ViewModel() {

    private val _accessState = MutableStateFlow<AccessState>(AccessState.Checking)
    val accessState: StateFlow<AccessState> = _accessState.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    private val _currentTab = MutableStateFlow(AppTab.DASHBOARD)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _editingStudent = MutableStateFlow<Student?>(null)
    val editingStudent: StateFlow<Student?> = _editingStudent.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedAreaFilter = MutableStateFlow<String?>(null)
    val selectedAreaFilter: StateFlow<String?> = _selectedAreaFilter.asStateFlow()

    private val _selectedClassFilter = MutableStateFlow<String?>(null)
    val selectedClassFilter: StateFlow<String?> = _selectedClassFilter.asStateFlow()

    private val _selectedChanceFilter = MutableStateFlow<AdmissionChance?>(null)
    val selectedChanceFilter: StateFlow<AdmissionChance?> = _selectedChanceFilter.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private val _studentsState = MutableStateFlow<UiState<List<Student>>>(UiState.Loading)
    val studentsState: StateFlow<UiState<List<Student>>> = _studentsState.asStateFlow()

    private val _areasState = MutableStateFlow<UiState<List<Area>>>(UiState.Loading)
    val areasState: StateFlow<UiState<List<Area>>> = _areasState.asStateFlow()

    private val _authorizedUsersState = MutableStateFlow<UiState<List<AuthorizedUser>>>(UiState.Loading)
    val authorizedUsersState: StateFlow<UiState<List<AuthorizedUser>>> = _authorizedUsersState.asStateFlow()

    val dashboardSummary: StateFlow<DashboardSummary> = studentsState
        .map { state ->
            val list = (state as? UiState.Success)?.data.orEmpty()
            val confirmed = list.count { it.resolvedChance() == AdmissionChance.CONFIRMED }
            val considering = list.count { it.resolvedChance() == AdmissionChance.CONSIDERING }
            val notSure = list.count { it.resolvedChance() == AdmissionChance.NOT_SURE }
            val classCounts = list
                .groupBy { it.resolvedClass() }
                .map { (className, students) -> className to students.size }
                .sortedWith(
                    compareBy<Pair<String, Int>> { SchoolClasses.orderIndex(it.first) }
                        .thenBy { it.first }
                )
            val areaCounts = list
                .groupBy { it.areaName.ifBlank { "অনির্ধারিত" } }
                .map { (name, students) -> name to students.size }
                .sortedByDescending { it.second }
            DashboardSummary(
                totalStudents = list.size,
                confirmedCount = confirmed,
                consideringCount = considering,
                notSureCount = notSure,
                classBreakdown = classCounts,
                areaBreakdown = areaCounts
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DashboardSummary()
        )

    val filteredStudents: StateFlow<List<Student>> = combine(
        studentsState,
        searchQuery,
        selectedAreaFilter,
        selectedClassFilter,
        selectedChanceFilter
    ) { state, query, areaFilter, classFilter, chanceFilter ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        val normalizedQuery = query.trim()
        val asciiQuery = BengaliFormatters.toAsciiDigits(normalizedQuery)
        list.filter { student ->
            val matchesQuery = if (normalizedQuery.isBlank()) {
                true
            } else {
                student.studentName.contains(normalizedQuery, ignoreCase = true) ||
                    student.fatherName.contains(normalizedQuery, ignoreCase = true) ||
                    student.resolvedClass().contains(normalizedQuery, ignoreCase = true) ||
                    student.mobileNumber.contains(asciiQuery, ignoreCase = true) ||
                    BengaliFormatters.toBengaliDigits(student.mobileNumber).contains(normalizedQuery)
            }
            val matchesArea = areaFilter == null || student.areaName == areaFilter
            val matchesClass = classFilter == null || student.resolvedClass() == classFilter
            val matchesChance = chanceFilter == null || student.resolvedChance() == chanceFilter
            matchesQuery && matchesArea && matchesClass && matchesChance
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private var dataListenersJob: Job? = null
    private var adminUsersJob: Job? = null

    init {
        verifyAccess()
    }

    fun verifyAccess() {
        viewModelScope.launch {
            _accessState.value = AccessState.Checking
            val result = withContext(Dispatchers.IO) {
                authAccessRepository.resolveOrBootstrapAccess()
            }
            _accessState.value = result
            if (result is AccessState.Authorized) {
                appContext?.let { ctx ->
                    launch(Dispatchers.IO) {
                        AdmissionNotificationHelper.ensureNotificationChannel(ctx)
                        AdmissionSyncWorker.schedule(ctx)
                    }
                }
                startAuthorizedListeners(result.role)
            } else {
                appContext?.let { ctx ->
                    launch(Dispatchers.IO) {
                        AdmissionSyncWorker.cancel(ctx)
                    }
                }
                stopListeners()
            }
        }
    }

    private fun startAuthorizedListeners(role: UserRole) {
        if (dataListenersJob == null) {
            dataListenersJob = viewModelScope.launch {
                launch {
                    admissionsRepository.observeStudents()
                        .map<List<Student>, UiState<List<Student>>> { UiState.Success(it) }
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val rootError = firestoreError ?: error
                            Log.w(TAG, "Error observing students", rootError)
                            emit(UiState.Error(friendlyBengaliError(rootError)))
                        }
                        .collect { state ->
                            _studentsState.value = state
                            if (state is UiState.Success && appContext != null) {
                                AdmissionNotificationCoordinator.processStudents(
                                    context = appContext,
                                    currentUid = currentUserId,
                                    students = state.data
                                )
                            }
                        }
                }
                launch {
                    admissionsRepository.observeAreas()
                        .map<List<Area>, UiState<List<Area>>> { UiState.Success(it) }
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val rootError = firestoreError ?: error
                            Log.w(TAG, "Error observing areas", rootError)
                            emit(UiState.Error(friendlyBengaliError(rootError)))
                        }
                        .collect { _areasState.value = it }
                }
            }
        }

        if (role == UserRole.CHIEF_ADMIN && adminUsersJob == null) {
            adminUsersJob = viewModelScope.launch {
                authAccessRepository.observeAuthorizedUsers()
                    .map<List<AuthorizedUser>, UiState<List<AuthorizedUser>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing authorized users", rootError)
                        emit(UiState.Error(friendlyBengaliError(rootError)))
                    }
                    .collect { _authorizedUsersState.value = it }
            }
        }
    }

    fun stopListeners() {
        dataListenersJob?.cancel()
        dataListenersJob = null
        adminUsersJob?.cancel()
        adminUsersJob = null
    }

    fun selectTab(tab: AppTab) {
        if (tab != AppTab.ADD_STUDENT) {
            _editingStudent.value = null
        }
        _currentTab.value = tab
    }

    fun startEditStudent(student: Student) {
        _editingStudent.value = student
        _currentTab.value = AppTab.ADD_STUDENT
    }

    fun cancelEditStudent() {
        _editingStudent.value = null
        _currentTab.value = AppTab.STUDENT_LIST
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateAreaFilter(areaName: String?) {
        _selectedAreaFilter.value = areaName
    }

    fun updateClassFilter(className: String?) {
        _selectedClassFilter.value = className
    }

    fun updateChanceFilter(chance: AdmissionChance?) {
        _selectedChanceFilter.value = chance
    }

    fun clearListFilters() {
        _searchQuery.value = ""
        _selectedAreaFilter.value = null
        _selectedClassFilter.value = null
        _selectedChanceFilter.value = null
    }

    fun openStudentListForClass(className: String) {
        _searchQuery.value = ""
        _selectedAreaFilter.value = null
        _selectedChanceFilter.value = null
        _selectedClassFilter.value = className
        _editingStudent.value = null
        _currentTab.value = AppTab.STUDENT_LIST
    }

    fun currentStudentsList(): List<Student> =
        (_studentsState.value as? UiState.Success)?.data.orEmpty()

    fun currentAreasList(): List<Area> =
        (_areasState.value as? UiState.Success)?.data.orEmpty()

    fun saveStudent(
        studentName: String,
        studentClass: String,
        fatherName: String,
        motherName: String,
        areaId: String,
        areaName: String,
        mobileNumber: String,
        chance: AdmissionChance,
        onSuccess: () -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val editing = _editingStudent.value
            val result = if (editing == null) {
                admissionsRepository.addStudent(
                    studentNameInput = studentName,
                    studentClassInput = studentClass,
                    fatherNameInput = fatherName,
                    motherNameInput = motherName,
                    areaId = areaId,
                    areaNameInput = areaName,
                    mobileInput = mobileNumber,
                    chance = chance,
                    existingStudents = currentStudentsList(),
                    isOnline = isOnline.value
                )
            } else {
                admissionsRepository.updateStudent(
                    studentId = editing.id,
                    studentNameInput = studentName,
                    studentClassInput = studentClass,
                    fatherNameInput = fatherName,
                    motherNameInput = motherName,
                    areaId = areaId,
                    areaNameInput = areaName,
                    mobileInput = mobileNumber,
                    chance = chance,
                    existingStudents = currentStudentsList(),
                    isOnline = isOnline.value
                )
            }
            _isSubmitting.value = false
            result.fold(
                onSuccess = { outcome ->
                    _editingStudent.value = null
                    _snackbarMessages.tryEmit(outcome.messageBn)
                    onSuccess()
                },
                onFailure = { error ->
                    _snackbarMessages.tryEmit(error.message ?: friendlyBengaliError(error))
                }
            )
        }
    }

    fun deleteStudent(studentId: String, onDeleted: () -> Unit = {}) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = admissionsRepository.deleteStudent(studentId, isOnline.value)
            _isSubmitting.value = false
            result.fold(
                onSuccess = { outcome ->
                    _snackbarMessages.tryEmit(outcome.messageBn)
                    onDeleted()
                },
                onFailure = { error ->
                    _snackbarMessages.tryEmit(error.message ?: friendlyBengaliError(error))
                }
            )
        }
    }

    fun addArea(name: String, onAdded: () -> Unit = {}) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = admissionsRepository.addArea(name, currentAreasList(), isOnline.value)
            _isSubmitting.value = false
            result.fold(
                onSuccess = { outcome ->
                    _snackbarMessages.tryEmit(outcome.messageBn)
                    onAdded()
                },
                onFailure = { error ->
                    _snackbarMessages.tryEmit(error.message ?: friendlyBengaliError(error))
                }
            )
        }
    }

    fun updateArea(areaId: String, newName: String, onUpdated: () -> Unit = {}) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = admissionsRepository.updateArea(areaId, newName, currentAreasList(), isOnline.value)
            _isSubmitting.value = false
            result.fold(
                onSuccess = { outcome ->
                    _snackbarMessages.tryEmit(outcome.messageBn)
                    onUpdated()
                },
                onFailure = { error ->
                    _snackbarMessages.tryEmit(error.message ?: friendlyBengaliError(error))
                }
            )
        }
    }

    fun deleteArea(areaId: String) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = admissionsRepository.deleteArea(areaId, isOnline.value)
            _isSubmitting.value = false
            result.fold(
                onSuccess = { outcome ->
                    _snackbarMessages.tryEmit(outcome.messageBn)
                },
                onFailure = { error ->
                    _snackbarMessages.tryEmit(error.message ?: friendlyBengaliError(error))
                }
            )
        }
    }

    fun addAuthorizedUser(
        email: String,
        displayName: String,
        onSuccess: (String) -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = authAccessRepository.addAuthorizedUser(email, displayName, isOnline.value)
            _isSubmitting.value = false
            result.fold(
                onSuccess = { outcome ->
                    _snackbarMessages.tryEmit(outcome.messageBn)
                    onSuccess(outcome.messageBn)
                },
                onFailure = { error ->
                    val msg = error.message ?: friendlyBengaliError(error)
                    _snackbarMessages.tryEmit(msg)
                    onFailure(msg)
                }
            )
        }
    }

    fun removeAuthorizedUser(
        emailKey: String,
        emailFallback: String = "",
        onSuccess: (String) -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = authAccessRepository.removeAuthorizedUser(
                emailKey = emailKey,
                emailFallback = emailFallback,
                isOnline = isOnline.value
            )
            _isSubmitting.value = false
            result.fold(
                onSuccess = { outcome ->
                    _snackbarMessages.tryEmit(outcome.messageBn)
                    onSuccess(outcome.messageBn)
                },
                onFailure = { error ->
                    val msg = error.message ?: friendlyBengaliError(error)
                    _snackbarMessages.tryEmit(msg)
                    onFailure(msg)
                }
            )
        }
    }

    fun restoreBackup(payload: BackupPayload) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = admissionsRepository.restoreBackup(
                payload = payload,
                existingAreas = currentAreasList(),
                existingStudents = currentStudentsList(),
                isOnline = isOnline.value
            )
            _isSubmitting.value = false
            result.fold(
                onSuccess = { summary ->
                    val addedTotal = summary.addedStudents + summary.addedAreas
                    val msg = if (addedTotal == 0) {
                        "সব তথ্য ইতিমধ্যেই সংরক্ষিত রয়েছে (নতুন কোনো তথ্য যোগ হয়নি)।"
                    } else {
                        "${BengaliFormatters.toBengaliDigits(summary.addedStudents)} জন শিক্ষার্থী ও ${BengaliFormatters.toBengaliDigits(summary.addedAreas)}টি এলাকা পুনরুদ্ধার হয়েছে। (${BengaliFormatters.toBengaliDigits(summary.skippedDuplicates)}টি অনুলিপি বাদ দেওয়া হয়েছে)"
                    }
                    _snackbarMessages.tryEmit(msg)
                },
                onFailure = { error ->
                    _snackbarMessages.tryEmit(error.message ?: friendlyBengaliError(error))
                }
            )
        }
    }

    fun notifyMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }

    override fun onCleared() {
        super.onCleared()
        stopListeners()
        if (ownsNetworkMonitor) {
            networkMonitor.unregister()
        }
    }

    private companion object {
        const val TAG = "AdmissionsVM"
    }
}
