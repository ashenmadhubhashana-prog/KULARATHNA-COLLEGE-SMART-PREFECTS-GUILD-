package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PendingSyncOpEntity
import com.example.data.model.AiFeedback
import com.example.data.model.AiServiceRequest
import com.example.data.model.Announcement
import com.example.data.model.ApprovalRequest
import com.example.data.model.AttendanceRecord
import com.example.data.model.AuditLog
import com.example.data.model.Complaint
import com.example.data.model.Duty
import com.example.data.model.EquipmentItem
import com.example.data.model.KnowledgeEntry
import com.example.data.model.LeaveRequest
import com.example.data.model.MeritRecord
import com.example.data.model.Prefect
import com.example.data.model.SchoolEvent
import com.example.data.model.SchoolInfoItem
import com.example.data.model.Student
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.KcsRepository
import com.example.i18n.AppLanguage
import com.example.i18n.LoginPortal
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DataState<out T> {
    data object Loading : DataState<Nothing>
    data class Success<T>(val data: T) : DataState<T>
    data class Error(val message: String) : DataState<Nothing>
}

class KcsViewModel(
    private val repository: KcsRepository,
    private val initialPortal: LoginPortal,
    private val initialLanguage: AppLanguage
) : ViewModel() {

    val isBootstrapAdmin: Boolean = repository.isBootstrapAdmin()

    private fun <T> Flow<T>.toDataState(initial: DataState<T> = DataState.Loading): StateFlow<DataState<T>> =
        this.map<T, DataState<T>> { DataState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(DataState.Error(root.localizedMessage ?: "Failed to load records."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val profileState: StateFlow<DataState<UserProfile?>> =
        repository.observeMyProfile().toDataState()

    val prefectsState: StateFlow<DataState<List<Prefect>>> =
        repository.observePrefects().toDataState()

    val studentsState: StateFlow<DataState<List<Student>>> =
        repository.observeStudents().toDataState()

    val attendanceState: StateFlow<DataState<List<AttendanceRecord>>> =
        repository.observeAttendance().toDataState()

    val dutiesState: StateFlow<DataState<List<Duty>>> =
        repository.observeDuties().toDataState()

    val meritsState: StateFlow<DataState<List<MeritRecord>>> =
        repository.observeMerits().toDataState()

    val eventsState: StateFlow<DataState<List<SchoolEvent>>> =
        repository.observeEvents().toDataState()

    val equipmentState: StateFlow<DataState<List<EquipmentItem>>> =
        repository.observeEquipment().toDataState()

    val announcementsState: StateFlow<DataState<List<Announcement>>> =
        repository.observeAnnouncements().toDataState()

    val knowledgeBaseState: StateFlow<DataState<List<KnowledgeEntry>>> =
        repository.observeKnowledgeBase().toDataState()

    val leaveState: StateFlow<DataState<List<LeaveRequest>>> =
        repository.observeLeaveRequests(isBootstrapAdmin).toDataState()

    val complaintsState: StateFlow<DataState<List<Complaint>>> =
        repository.observeComplaints(isBootstrapAdmin).toDataState()

    val approvalsState: StateFlow<DataState<List<ApprovalRequest>>> =
        repository.observeApprovals(isBootstrapAdmin).toDataState()

    val auditLogsState: StateFlow<DataState<List<AuditLog>>> =
        repository.observeAuditLogs(isBootstrapAdmin).toDataState()

    val schoolInfoState: StateFlow<DataState<List<SchoolInfoItem>>> =
        repository.observeSchoolInfo().toDataState()

    val allUsersState: StateFlow<DataState<List<UserProfile>>> =
        repository.observeAllUsers(isBootstrapAdmin).toDataState()

    val aiServiceRequestsState: StateFlow<DataState<List<AiServiceRequest>>> =
        repository.observeAiServiceRequests(isBootstrapAdmin).toDataState()

    val aiFeedbackState: StateFlow<DataState<List<AiFeedback>>> =
        repository.observeAiFeedback(isBootstrapAdmin).toDataState()

    val offlineQueue: StateFlow<List<PendingSyncOpEntity>> =
        repository.observePendingOfflineOps()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            val res = repository.ensureUserProfile(initialPortal, initialLanguage.code)
            if (res.isFailure) {
                _toastMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Profile sync issue."
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun postToast(msg: String) {
        _toastMessage.value = msg
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = block()
            _isBusy.value = false
            _toastMessage.value = if (res.isSuccess) successMessage
            else res.exceptionOrNull()?.localizedMessage ?: "Operation failed."
        }
    }

    fun syncLanguageToProfile(lang: AppLanguage) {
        viewModelScope.launch {
            repository.updateLanguagePreference(lang.code)
        }
    }

    fun addPrefect(
        fullName: String,
        admissionNumber: String,
        gradeClass: String,
        positionEn: String,
        positionSi: String,
        term: String,
        nfcTagId: String
    ) = runAction("Prefect registered securely.") {
        repository.addPrefect(fullName, admissionNumber, gradeClass, positionEn, positionSi, term, nfcTagId)
    }

    fun addStudent(
        fullName: String,
        admissionNumber: String,
        gradeClass: String,
        nfcTagId: String
    ) = runAction("Student registered.") {
        repository.addStudent(fullName, admissionNumber, gradeClass, nfcTagId)
    }

    fun recordAttendance(
        targetId: String,
        targetName: String,
        targetType: String,
        mode: String,
        method: String,
        status: String,
        isOnline: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.recordAttendance(targetId, targetName, targetType, mode, method, status, isOnline)
            _isBusy.value = false
            _toastMessage.value = res.fold(
                onSuccess = { outcome ->
                    if (outcome == "QUEUED_OFFLINE") {
                        "Saved offline in Room sync queue ($targetName)."
                    } else {
                        "Attendance recorded ($method): $targetName"
                    }
                },
                onFailure = { it.localizedMessage ?: "Could not record attendance." }
            )
        }
    }

    fun syncOfflineQueueNow() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.syncPendingQueue()
            _isBusy.value = false
            _toastMessage.value = res.fold(
                onSuccess = { count -> if (count == 0) "Offline queue is already clean." else "Synchronized $count record(s) to Firestore." },
                onFailure = { it.localizedMessage ?: "Sync failed." }
            )
        }
    }

    fun bindNfcTag(prefectId: String, nfcUid: String) = runAction("NFC tag bound to profile.") {
        repository.bindNfcTagToPrefect(prefectId, nfcUid)
    }

    fun createDuty(title: String, location: String, dateKey: String, timeSlot: String, assignedNames: String, notes: String) =
        runAction("Duty scheduled.") {
            repository.createDuty(title, location, dateKey, timeSlot, assignedNames, notes)
        }

    fun updateDutyStatus(dutyId: String, status: String) = runAction("Duty marked $status.") {
        repository.updateDutyStatus(dutyId, status)
    }

    fun submitMerit(targetId: String, targetName: String, kind: String, points: Int, reason: String) =
        runAction("$kind proposal submitted (Pending review).") {
            repository.submitMeritProposal(targetId, targetName, kind, points, reason)
        }

    fun createEvent(kind: String, title: String, titleSi: String, dateKey: String, timeLabel: String, location: String, agenda: String) =
        runAction("$kind added to calendar.") {
            repository.createEvent(kind, title, titleSi, dateKey, timeLabel, location, agenda)
        }

    fun submitLeave(requesterName: String, dateRange: String, reason: String) =
        runAction("Leave request submitted.") {
            repository.submitLeaveRequest(requesterName, dateRange, reason)
        }

    fun submitComplaint(category: String, subject: String, details: String, confidential: Boolean) =
        runAction("Confidential complaint logged.") {
            repository.submitComplaint(category, subject, details, confidential)
        }

    fun addEquipment(name: String, itemCode: String, condition: String, assignedTo: String) =
        runAction("Equipment registered with QR token.") {
            repository.addEquipment(name, itemCode, condition, assignedTo)
        }

    fun createAnnouncement(title: String, titleSi: String, body: String, bodySi: String) =
        runAction("Announcement drafted (pending public approval).") {
            repository.createAnnouncement(title, titleSi, body, bodySi)
        }

    fun reviewApproval(approvalId: String, approve: Boolean, reason: String) =
        runAction(if (approve) "Approval granted." else "Request rejected.") {
            repository.reviewApprovalRequest(approvalId, approve, reason)
        }

    fun addKnowledge(title: String, content: String, status: String) =
        runAction("Knowledge base entry saved / දැනුම සුරකින ලදී.") {
            repository.addKnowledgeEntry(title, content, status)
        }

    fun addSchoolInfo(
        category: String,
        titleEn: String,
        titleSi: String,
        contentEn: String,
        contentSi: String,
        referenceUrl: String,
        markVerified: Boolean
    ) = runAction("School info saved for KC Smart AI / පාසල් තොරතුරු සුරකින ලදී.") {
        repository.addSchoolInfo(category, titleEn, titleSi, contentEn, contentSi, referenceUrl, markVerified)
    }

    fun verifySchoolInfo(infoId: String, verify: Boolean) =
        runAction(if (verify) "Verified / තහවුරු කරන ලදී." else "Marked unverified / තහවුරු නොකළ ලෙස සලකුණු කළා.") {
            repository.verifySchoolInfo(infoId, verify)
        }

    fun deleteSchoolInfo(infoId: String) =
        runAction("School info deleted / පාසල් තොරතුර මකා දමන ලදී.") {
            repository.deleteSchoolInfo(infoId)
        }

    fun updateUserRole(
        targetUid: String,
        targetName: String,
        targetEmail: String,
        newRole: UserRole,
        verified: Boolean
    ) = runAction("User role updated / පරිශීලක තනතුර යාවත්කාලීන කළා.") {
        repository.updateUserRoleByAdmin(targetUid, targetName, targetEmail, newRole, verified)
    }

    fun submitAiServiceRequest(requesterName: String, serviceName: String, description: String) =
        runAction("AI service request submitted / AI සේවා ඉල්ලීම යොමු කළා.") {
            repository.submitAiServiceRequest(requesterName, serviceName, description)
        }

    fun reviewAiServiceRequest(reqId: String, approve: Boolean, activate: Boolean) =
        runAction(if (approve) "AI service updated / AI සේවාව යාවත්කාලීන කළා." else "AI request rejected / ප්‍රතික්ෂේප කළා.") {
            repository.reviewAiServiceRequest(reqId, approve, activate)
        }

    fun reportAiFeedback(aiSnippet: String, issueNote: String, sourceCategory: String) =
        runAction("AI answer reported / වැරදි පිළිතුර වාර්තා කළා.") {
            repository.reportAiFeedback(aiSnippet, issueNote, sourceCategory)
        }
}
