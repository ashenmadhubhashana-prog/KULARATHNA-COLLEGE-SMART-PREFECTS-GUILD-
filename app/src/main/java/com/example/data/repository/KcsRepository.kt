package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.local.OfflineSyncDatabase
import com.example.data.local.PendingSyncOpEntity
import com.example.data.model.AiFeedback
import com.example.data.model.AiServiceRequest
import com.example.data.model.Announcement
import com.example.data.model.SchoolInfoItem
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
import com.example.data.model.Student
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.i18n.AppCopy
import com.example.i18n.LoginPortal
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class KcsRepository(
    private val db: FirebaseFirestore,
    private val offlineDb: OfflineSyncDatabase
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        offlineDb = OfflineSyncDatabase.getInstance(context.applicationContext)
    )

    private val auth = Firebase.auth
    private val bootstrapAdminEmail = "ashenmadhubhashana@gmail.com"

    fun currentUserId(): String? = auth.currentUser?.uid

    fun isBootstrapAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == bootstrapAdminEmail
    }

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google before accessing school records.")
        }
        return uid
    }

    private inline fun <reified T : Any> observeCollection(
        path: String,
        crossinline queryBuilder: (String) -> com.google.firebase.firestore.Query
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        emitAll(
            queryBuilder(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePrefects(): Flow<List<Prefect>> = observeCollection("prefects") {
        db.collection("prefects").whereEqualTo("schoolScope", AppCopy.SCHOOL_SCOPE)
    }

    fun observeStudents(): Flow<List<Student>> = observeCollection("students") {
        db.collection("students").whereEqualTo("schoolScope", AppCopy.SCHOOL_SCOPE)
    }

    fun observeAttendance(): Flow<List<AttendanceRecord>> = observeCollection("attendance") {
        db.collection("attendance").whereEqualTo("schoolScope", AppCopy.SCHOOL_SCOPE)
    }

    fun observeDuties(): Flow<List<Duty>> = observeCollection("duties") {
        db.collection("duties").whereEqualTo("schoolScope", AppCopy.SCHOOL_SCOPE)
    }

    fun observeMerits(): Flow<List<MeritRecord>> = observeCollection("meritRecords") {
        db.collection("meritRecords").whereEqualTo("schoolScope", AppCopy.SCHOOL_SCOPE)
    }

    fun observeEvents(): Flow<List<SchoolEvent>> = observeCollection("events") {
        db.collection("events").whereEqualTo("schoolScope", AppCopy.SCHOOL_SCOPE)
    }

    fun observeEquipment(): Flow<List<EquipmentItem>> = observeCollection("equipment") {
        db.collection("equipment").whereEqualTo("schoolScope", AppCopy.SCHOOL_SCOPE)
    }

    fun observeAnnouncements(): Flow<List<Announcement>> = observeCollection("announcements") {
        db.collection("announcements").whereEqualTo("schoolScope", AppCopy.SCHOOL_SCOPE)
    }

    fun observeKnowledgeBase(): Flow<List<KnowledgeEntry>> = observeCollection("knowledgeBase") {
        db.collection("knowledgeBase").whereEqualTo("schoolScope", AppCopy.SCHOOL_SCOPE)
    }

    fun observeLeaveRequests(asAdmin: Boolean): Flow<List<LeaveRequest>> = observeCollection("leaveRequests") { uid ->
        if (asAdmin && isBootstrapAdmin()) db.collection("leaveRequests")
        else db.collection("leaveRequests").whereEqualTo("requesterUid", uid)
    }

    fun observeComplaints(asAdmin: Boolean): Flow<List<Complaint>> = observeCollection("complaints") { uid ->
        if (asAdmin && isBootstrapAdmin()) db.collection("complaints")
        else db.collection("complaints").whereEqualTo("reporterUid", uid)
    }

    fun observeApprovals(asAdmin: Boolean): Flow<List<ApprovalRequest>> = observeCollection("approvalRequests") { uid ->
        if (asAdmin && isBootstrapAdmin()) db.collection("approvalRequests")
        else db.collection("approvalRequests").whereEqualTo("requesterUid", uid)
    }

    fun observeAuditLogs(asAdmin: Boolean): Flow<List<AuditLog>> = observeCollection("auditLogs") { uid ->
        if (asAdmin && isBootstrapAdmin()) db.collection("auditLogs")
        else db.collection("auditLogs").whereEqualTo("actorUid", uid)
    }

    fun observeSchoolInfo(): Flow<List<SchoolInfoItem>> = observeCollection("schoolInformation") {
        db.collection("schoolInformation").whereEqualTo("schoolScope", AppCopy.SCHOOL_SCOPE)
    }

    fun observeAllUsers(asAdmin: Boolean): Flow<List<UserProfile>> = observeCollection("users") { uid ->
        if (asAdmin && isBootstrapAdmin()) db.collection("users")
        else db.collection("users").whereEqualTo("userId", uid)
    }

    fun observeAiServiceRequests(asAdmin: Boolean): Flow<List<AiServiceRequest>> = observeCollection("aiServiceRequests") { uid ->
        if (asAdmin && isBootstrapAdmin()) db.collection("aiServiceRequests")
        else db.collection("aiServiceRequests").whereEqualTo("requesterUid", uid)
    }

    fun observeAiFeedback(asAdmin: Boolean): Flow<List<AiFeedback>> = observeCollection("aiFeedback") { uid ->
        if (asAdmin && isBootstrapAdmin()) db.collection("aiFeedback")
        else db.collection("aiFeedback").whereEqualTo("reporterUid", uid)
    }

    fun observePendingOfflineOps(): Flow<List<PendingSyncOpEntity>> =
        offlineDb.pendingSyncDao().observeAll()

    // Ensure profile exists with least-privilege role (never self-assigned admin unless bootstrap email)
    suspend fun ensureUserProfile(selectedPortal: LoginPortal, languageCode: String): Result<UserProfile> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val user = auth.currentUser!!
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) {
                    return Result.success(existing)
                }
            }
            val isBootstrap = isBootstrapAdmin()
            val role = if (isBootstrap) UserRole.SUPER_ADMIN.name else UserRole.GENERAL_STUDENT.name
            val status = if (isBootstrap) "ACTIVE" else "PENDING_VERIFICATION"
            val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: user.email?.substringBefore("@") ?: "KCSPB User").take(120)
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("displayName", displayName)
                if (!user.email.isNullOrBlank()) put("email", user.email!!.take(160))
                put("role", role)
                put("requestedPortal", selectedPortal.id)
                put("accountStatus", status)
                put("verified", isBootstrap)
                put("language", if (languageCode == "si") "si" else "en")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            appendAuditLog("PROFILE_CREATED", path, "Portal requested: ${selectedPortal.id}")
            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    displayName = displayName,
                    email = user.email.orEmpty(),
                    role = role,
                    requestedPortal = selectedPortal.id,
                    accountStatus = status,
                    verified = isBootstrap,
                    language = if (languageCode == "si") "si" else "en"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguagePreference(languageCode: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "language" to if (languageCode == "si") "si" else "en",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addPrefect(
        fullName: String,
        admissionNumber: String,
        gradeClass: String,
        positionEn: String,
        positionSi: String,
        term: String,
        nfcTagId: String
    ): Result<Unit> {
        var path = "prefects"
        return try {
            val uid = requireUserId()
            val cleanAdm = admissionNumber.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
            require(fullName.trim().length in 2..120) { "Full name must be 2–120 characters." }
            require(cleanAdm.isNotBlank()) { "Admission number is required." }
            val docId = "pref_${cleanAdm.take(40)}"
            val docRef = db.collection("prefects").document(docId)
            path = docRef.path
            if (docRef.get().await().exists()) {
                return Result.failure(IllegalStateException("Duplicate admission number: $cleanAdm already exists."))
            }
            val token = "kcspb_p_${cleanAdm}_${UUID.randomUUID().toString().take(8)}"
            val prefect = Prefect(
                fullName = fullName.trim().take(120),
                admissionNumber = cleanAdm.take(32),
                gradeClass = gradeClass.trim().take(40),
                positionEn = positionEn.trim().take(80),
                positionSi = positionSi.trim().take(120),
                term = term.trim().ifBlank { "2026" }.take(32),
                appointmentDate = todayKey(),
                activeState = "ACTIVE",
                opaqueQrToken = token,
                nfcTagId = nfcTagId.trim().take(120)
            )
            docRef.set(prefect.toCreateMap(uid)).await()
            appendAuditLog("PREFECT_CREATED", path, "Registered ${prefect.fullName} ($cleanAdm)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addStudent(
        fullName: String,
        admissionNumber: String,
        gradeClass: String,
        nfcTagId: String
    ): Result<Unit> {
        var path = "students"
        return try {
            val uid = requireUserId()
            val cleanAdm = admissionNumber.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
            require(fullName.trim().length in 2..120) { "Student name must be 2–120 characters." }
            require(cleanAdm.isNotBlank()) { "Admission number is required." }
            val docId = "stu_${cleanAdm.take(40)}"
            val docRef = db.collection("students").document(docId)
            path = docRef.path
            if (docRef.get().await().exists()) {
                return Result.failure(IllegalStateException("Duplicate student admission number: $cleanAdm"))
            }
            val token = "kcspb_s_${cleanAdm}_${UUID.randomUUID().toString().take(8)}"
            val student = Student(
                fullName = fullName.trim().take(120),
                admissionNumber = cleanAdm.take(32),
                gradeClass = gradeClass.trim().take(40),
                studentStatus = "ACTIVE",
                opaqueQrToken = token,
                nfcTagId = nfcTagId.trim().take(120)
            )
            docRef.set(student.toCreateMap(uid)).await()
            appendAuditLog("STUDENT_CREATED", path, "Registered student ${student.fullName} ($cleanAdm)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Records attendance with deterministic deduplication ID `${dateKey}_${targetId}_${mode}`.
     * If offline (or transient write failure), persists safely to the local Room queue so no scan is lost!
     */
    suspend fun recordAttendance(
        targetId: String,
        targetName: String,
        targetType: String,
        mode: String,
        method: String,
        status: String,
        isOnline: Boolean
    ): Result<String> {
        val dateKey = todayKey()
        val timeLabel = nowTimeLabel()
        val cleanTarget = targetId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(64)
        val dedupKey = "${dateKey}_${cleanTarget}_$mode"
        val docPath = "attendance/$dedupKey"

        if (!isOnline) {
            offlineDb.pendingSyncDao().upsert(
                PendingSyncOpEntity(
                    dedupKey = dedupKey,
                    opType = "ATTENDANCE",
                    targetId = cleanTarget,
                    targetName = targetName.take(120),
                    targetType = targetType,
                    mode = mode,
                    method = method,
                    status = status,
                    dateKey = dateKey,
                    timeLabel = timeLabel
                )
            )
            return Result.success("QUEUED_OFFLINE")
        }

        return try {
            val uid = requireUserId()
            val docRef = db.collection("attendance").document(dedupKey)
            if (docRef.get().await().exists()) {
                return Result.failure(IllegalStateException("Duplicate prevented: already recorded for $targetName ($mode) today."))
            }
            val payload = mapOf(
                "recordedBy" to uid,
                "schoolScope" to AppCopy.SCHOOL_SCOPE,
                "targetId" to cleanTarget,
                "targetName" to targetName.take(120),
                "targetType" to targetType,
                "mode" to mode,
                "method" to method,
                "status" to status,
                "dateKey" to dateKey,
                "timeLabel" to timeLabel,
                "syncSource" to "ONLINE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            appendAuditLog("ATTENDANCE_$method", docPath, "$targetName -> $status ($mode)")
            Result.success("SYNCED_ONLINE")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Queue locally on network failure so scan is never lost silently
            offlineDb.pendingSyncDao().upsert(
                PendingSyncOpEntity(
                    dedupKey = dedupKey,
                    opType = "ATTENDANCE",
                    targetId = cleanTarget,
                    targetName = targetName.take(120),
                    targetType = targetType,
                    mode = mode,
                    method = method,
                    status = status,
                    dateKey = dateKey,
                    timeLabel = timeLabel,
                    syncState = "FAILED",
                    lastError = e.localizedMessage.orEmpty()
                )
            )
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.success("QUEUED_OFFLINE")
        }
    }

    suspend fun syncPendingQueue(): Result<Int> {
        val ops = offlineDb.pendingSyncDao().getAllOnce()
        if (ops.isEmpty()) return Result.success(0)
        var syncedCount = 0
        for (op in ops) {
            val docPath = "attendance/${op.dedupKey}"
            try {
                val uid = requireUserId()
                val docRef = db.collection("attendance").document(op.dedupKey)
                if (!docRef.get().await().exists()) {
                    docRef.set(
                        mapOf(
                            "recordedBy" to uid,
                            "schoolScope" to AppCopy.SCHOOL_SCOPE,
                            "targetId" to op.targetId,
                            "targetName" to op.targetName,
                            "targetType" to op.targetType,
                            "mode" to op.mode,
                            "method" to op.method,
                            "status" to op.status,
                            "dateKey" to op.dateKey,
                            "timeLabel" to op.timeLabel,
                            "syncSource" to "OFFLINE_QUEUE",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                offlineDb.pendingSyncDao().deleteByKey(op.dedupKey)
                syncedCount++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                offlineDb.pendingSyncDao().markFailed(op.dedupKey, e.localizedMessage ?: "Sync error")
                handleFirestoreError(e, OperationType.CREATE, docPath)
            }
        }
        return Result.success(syncedCount)
    }

    suspend fun bindNfcTagToPrefect(prefectId: String, nfcUidHex: String): Result<Unit> {
        var path = "prefects/$prefectId"
        return try {
            requireUserId()
            val ref = db.collection("prefects").document(prefectId)
            path = ref.path
            ref.update(
                mapOf(
                    "nfcTagId" to nfcUidHex.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog("NFC_TAG_BOUND", path, "Bound NFC UID $nfcUidHex")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createDuty(
        title: String,
        location: String,
        dateKey: String,
        timeSlot: String,
        assignedNames: String,
        notes: String
    ): Result<Unit> = safeCreate("duties", "DUTY_CREATED", title) { uid ->
        require(title.trim().length in 2..120) { "Duty title must be 2–120 characters." }
        buildMap {
            put("createdBy", uid)
            put("schoolScope", AppCopy.SCHOOL_SCOPE)
            put("title", title.trim().take(120))
            put("location", location.trim().ifBlank { "Main Gate" }.take(100))
            put("dateKey", dateKey.ifBlank { todayKey() }.take(10))
            put("timeSlot", timeSlot.trim().ifBlank { "07:00 - 07:45" }.take(60))
            put("assignedNames", assignedNames.trim().ifBlank { "On-duty team" }.take(300))
            put("status", "SCHEDULED")
            if (notes.isNotBlank()) put("notes", notes.trim().take(500))
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }

    suspend fun updateDutyStatus(dutyId: String, status: String): Result<Unit> {
        val path = "duties/$dutyId"
        return try {
            requireUserId()
            db.collection("duties").document(dutyId).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            appendAuditLog("DUTY_STATUS", path, "Status changed to $status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitMeritProposal(
        targetId: String,
        targetName: String,
        kind: String,
        points: Int,
        reason: String
    ): Result<Unit> = safeCreate("meritRecords", "MERIT_PROPOSED", "$kind $points pts for $targetName") { uid ->
        require(points in 1..50) { "Points must be between 1 and 50." }
        require(reason.trim().length in 2..400) { "Reason is required." }
        mapOf(
            "awardingOfficerUid" to uid,
            "schoolScope" to AppCopy.SCHOOL_SCOPE,
            "targetId" to targetId.trim().take(128),
            "targetName" to targetName.trim().take(120),
            "kind" to if (kind == "DEMERIT") "DEMERIT" else "MERIT",
            "points" to points.toLong(),
            "reason" to reason.trim().take(400),
            "status" to "PENDING",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    suspend fun createEvent(
        kind: String,
        title: String,
        titleSi: String,
        dateKey: String,
        timeLabel: String,
        location: String,
        agenda: String
    ): Result<Unit> = safeCreate("events", "EVENT_CREATED", title) { uid ->
        buildMap {
            put("createdBy", uid)
            put("schoolScope", AppCopy.SCHOOL_SCOPE)
            put("kind", kind)
            put("title", title.trim().take(140))
            if (titleSi.isNotBlank()) put("titleSi", titleSi.trim().take(160))
            put("dateKey", dateKey.ifBlank { todayKey() }.take(10))
            put("timeLabel", timeLabel.trim().ifBlank { "08:00 AM" }.take(40))
            put("location", location.trim().ifBlank { "College Hall" }.take(120))
            if (agenda.isNotBlank()) put("agenda", agenda.trim().take(1000))
            put("publicApproved", false)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }

    suspend fun submitLeaveRequest(requesterName: String, dateRange: String, reason: String): Result<Unit> =
        safeCreate("leaveRequests", "LEAVE_REQUESTED", dateRange) { uid ->
            require(dateRange.trim().length in 3..60) { "Please provide a valid date range." }
            mapOf(
                "requesterUid" to uid,
                "requesterName" to requesterName.trim().ifBlank { "Student" }.take(120),
                "dateRange" to dateRange.trim().take(60),
                "reason" to reason.trim().take(500),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }

    suspend fun submitComplaint(category: String, subject: String, details: String, confidential: Boolean): Result<Unit> =
        safeCreate("complaints", "COMPLAINT_SUBMITTED", category) { uid ->
            require(subject.trim().length in 2..140) { "Subject is required." }
            require(details.trim().length in 4..2000) { "Details must be at least 4 characters." }
            mapOf(
                "reporterUid" to uid,
                "category" to category.trim().take(60),
                "subject" to subject.trim().take(140),
                "details" to details.trim().take(2000),
                "confidential" to confidential,
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }

    suspend fun addEquipment(name: String, itemCode: String, condition: String, assignedTo: String): Result<Unit> =
        safeCreate("equipment", "EQUIPMENT_ADDED", "$name ($itemCode)") { uid ->
            val token = "kcspb_e_${itemCode.trim().replace(Regex("[^A-Za-z0-9]"), "")}_${UUID.randomUUID().toString().take(6)}"
            buildMap {
                put("ownerUid", uid)
                put("schoolScope", AppCopy.SCHOOL_SCOPE)
                put("name", name.trim().take(120))
                put("itemCode", itemCode.trim().uppercase().take(40))
                put("condition", condition)
                if (assignedTo.isNotBlank()) put("assignedTo", assignedTo.trim().take(120))
                put("opaqueQrToken", token)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
        }

    suspend fun createAnnouncement(title: String, titleSi: String, body: String, bodySi: String): Result<Unit> =
        safeCreate("announcements", "ANNOUNCEMENT_DRAFTED", title) { uid ->
            buildMap {
                put("authorUid", uid)
                put("schoolScope", AppCopy.SCHOOL_SCOPE)
                put("title", title.trim().take(160))
                if (titleSi.isNotBlank()) put("titleSi", titleSi.trim().take(180))
                put("body", body.trim().take(2000))
                if (bodySi.isNotBlank()) put("bodySi", bodySi.trim().take(2000))
                put("publicApproved", false)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
        }

    suspend fun submitApprovalRequest(
        source: String,
        category: String,
        summary: String,
        details: String
    ): Result<Unit> = safeCreate("approvalRequests", "APPROVAL_REQUESTED", "$source: $summary") { uid ->
        mapOf(
            "requesterUid" to uid,
            "source" to if (source == "KC_SMART_AI") "KC_SMART_AI" else "USER",
            "category" to category.trim().take(60),
            "summary" to summary.trim().take(200),
            "details" to details.trim().take(2000),
            "status" to "PENDING",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    suspend fun reviewApprovalRequest(approvalId: String, approve: Boolean, reason: String): Result<Unit> {
        val path = "approvalRequests/$approvalId"
        return try {
            val uid = requireUserId()
            db.collection("approvalRequests").document(approvalId).update(
                mapOf(
                    "status" to if (approve) "APPROVED" else "REJECTED",
                    "reviewerUid" to uid,
                    "decisionReason" to reason.trim().ifBlank { if (approve) "Approved by Admin" else "Declined" }.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(if (approve) "APPROVAL_GRANTED" else "APPROVAL_REJECTED", path, reason)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addKnowledgeEntry(title: String, content: String, status: String): Result<Unit> =
        safeCreate("knowledgeBase", "KNOWLEDGE_ADDED", title) { uid ->
            val safeStatus = if (status == "VERIFIED" && !isBootstrapAdmin()) "UNVERIFIED" else status
            mapOf(
                "authorUid" to uid,
                "schoolScope" to AppCopy.SCHOOL_SCOPE,
                "title" to title.trim().take(140),
                "content" to content.trim().take(3000),
                "verificationStatus" to safeStatus,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }

    suspend fun addSchoolInfo(
        category: String,
        titleEn: String,
        titleSi: String,
        contentEn: String,
        contentSi: String,
        referenceUrl: String,
        markVerified: Boolean
    ): Result<Unit> = safeCreate("schoolInformation", "SCHOOL_INFO_ADDED", "$category: $titleEn") { uid ->
        require(titleEn.trim().length in 2..160 || titleSi.trim().length in 2..160) {
            "Please enter a title in English or Sinhala."
        }
        require(contentEn.trim().length >= 2 || contentSi.trim().length >= 2) {
            "Please enter school information details."
        }
        val finalTitleEn = titleEn.trim().ifBlank { titleSi.trim() }.take(160)
        val finalContentEn = contentEn.trim().ifBlank { contentSi.trim() }.take(4000)
        val safeVerified = if (markVerified && isBootstrapAdmin()) "VERIFIED" else "UNVERIFIED"
        buildMap {
            put("authorUid", uid)
            put("schoolScope", AppCopy.SCHOOL_SCOPE)
            put("category", category.trim().ifBlank { "History" }.take(60))
            put("titleEn", finalTitleEn)
            if (titleSi.isNotBlank()) put("titleSi", titleSi.trim().take(180))
            put("contentEn", finalContentEn)
            if (contentSi.isNotBlank()) put("contentSi", contentSi.trim().take(4000))
            if (referenceUrl.isNotBlank()) put("referenceUrl", referenceUrl.trim().take(500))
            put("verificationStatus", safeVerified)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }

    suspend fun verifySchoolInfo(infoId: String, verify: Boolean): Result<Unit> {
        val path = "schoolInformation/$infoId"
        return try {
            requireUserId()
            db.collection("schoolInformation").document(infoId).update(
                mapOf(
                    "verificationStatus" to if (verify) "VERIFIED" else "UNVERIFIED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog("SCHOOL_INFO_VERIFIED", path, "Verified=$verify")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSchoolInfo(infoId: String): Result<Unit> {
        val path = "schoolInformation/$infoId"
        return try {
            requireUserId()
            db.collection("schoolInformation").document(infoId).delete().await()
            appendAuditLog("SCHOOL_INFO_DELETED", path, "Deleted entry $infoId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserRoleByAdmin(
        targetUid: String,
        targetName: String,
        targetEmail: String,
        newRole: UserRole,
        verified: Boolean
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val actorUid = requireUserId()
            db.collection("users").document(targetUid).update(
                mapOf(
                    "role" to newRole.name,
                    "verified" to verified,
                    "accountStatus" to if (verified) "ACTIVE" else "PENDING_VERIFICATION",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (newRole.isAdminRole) {
                db.collection("admins").document(targetUid).set(
                    buildMap {
                        put("userId", targetUid)
                        put("role", newRole.name)
                        if (targetName.isNotBlank()) put("displayName", targetName.take(120))
                        if (targetEmail.isNotBlank()) put("email", targetEmail.take(160))
                        put("grantedBy", actorUid)
                        put("createdAt", FieldValue.serverTimestamp())
                    }
                ).await()
            } else {
                try { db.collection("admins").document(targetUid).delete().await() } catch (_: Exception) {}
            }
            appendAuditLog("USER_ROLE_UPDATED", path, "$targetName -> ${newRole.name} (verified=$verified)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitAiServiceRequest(requesterName: String, serviceName: String, description: String): Result<Unit> =
        safeCreate("aiServiceRequests", "AI_SERVICE_REQUESTED", serviceName) { uid ->
            require(serviceName.trim().length in 2..120) { "Service name is required." }
            require(description.trim().length in 4..1000) { "Description is required." }
            mapOf(
                "requesterUid" to uid,
                "requesterName" to requesterName.trim().ifBlank { "Teacher" }.take(120),
                "serviceName" to serviceName.trim().take(120),
                "description" to description.trim().take(1000),
                "approvalStatus" to "PENDING",
                "activationStatus" to "DISABLED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }

    suspend fun reviewAiServiceRequest(reqId: String, approve: Boolean, activate: Boolean): Result<Unit> {
        val path = "aiServiceRequests/$reqId"
        return try {
            val uid = requireUserId()
            db.collection("aiServiceRequests").document(reqId).update(
                mapOf(
                    "approvalStatus" to if (approve) "APPROVED" else "REJECTED",
                    "activationStatus" to if (approve && activate) "ACTIVE" else "DISABLED",
                    "reviewerUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog("AI_SERVICE_REVIEWED", path, "approve=$approve active=$activate")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reportAiFeedback(aiSnippet: String, issueNote: String, sourceCategory: String): Result<Unit> =
        safeCreate("aiFeedback", "AI_ANSWER_REPORTED", sourceCategory) { uid ->
            mapOf(
                "reporterUid" to uid,
                "aiAnswerSnippet" to aiSnippet.trim().ifBlank { "Answer" }.take(1000),
                "issueNote" to issueNote.trim().ifBlank { "Needs verification" }.take(1000),
                "sourceCategory" to sourceCategory.trim().ifBlank { "GENERAL" }.take(40),
                "reviewStatus" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }

    private suspend fun safeCreate(
        collection: String,
        auditAction: String,
        auditDetails: String,
        payloadBuilder: (String) -> Map<String, Any>
    ): Result<Unit> {
        var path = collection
        return try {
            val uid = requireUserId()
            val ref = db.collection(collection).document()
            path = ref.path
            ref.set(payloadBuilder(uid)).await()
            appendAuditLog(auditAction, path, auditDetails.take(200))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun appendAuditLog(action: String, targetPath: String, details: String) {
        try {
            val uid = auth.currentUser?.uid ?: return
            db.collection("auditLogs").document().set(
                mapOf(
                    "actorUid" to uid,
                    "action" to action.take(80),
                    "targetPath" to targetPath.take(200),
                    "details" to details.ifBlank { action }.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Non-blocking diagnostic audit failure
        }
    }

    companion object {
        fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        fun nowTimeLabel(): String = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
    }
}
