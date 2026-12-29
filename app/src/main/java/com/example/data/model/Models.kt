package com.example.data.model

import androidx.annotation.Keep
import com.example.i18n.AppCopy
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val labelEn: String, val labelSi: String) {
    SUPER_ADMIN("Super Admin", "ප්‍රධාන පරිපාලක"),
    ADMINISTRATOR("Administrator", "පරිපාලක"),
    TEACHER("Teacher", "ගුරුවරයා"),
    HEAD_PREFECT("Head Prefect", "ප්‍රධාන ශිෂ්‍ය නායක"),
    DEPUTY_HEAD_PREFECT("Deputy Head Prefect", "උප ප්‍රධාන ශිෂ්‍ය නායක"),
    SENIOR_PREFECT("Senior Prefect", "ජ්‍යෙෂ්ඨ ශිෂ්‍ය නායක"),
    JUNIOR_PREFECT("Junior Prefect", "කනිෂ්ඨ ශිෂ්‍ය නායක"),
    ASSISTANT_PREFECT("Assistant Prefect", "සහය ශිෂ්‍ය නායක"),
    GENERAL_STUDENT("General Student", "ශිෂ්‍යයා"),
    VERIFIED_PARENT("Verified Parent", "තහවුරු කළ දෙමාපිය");

    val isAdminRole: Boolean
        get() = this == SUPER_ADMIN || this == ADMINISTRATOR

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: GENERAL_STUDENT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = UserRole.GENERAL_STUDENT.name,
    val requestedPortal: String = "STUDENT_PORTAL",
    val accountStatus: String = "PENDING_VERIFICATION",
    val verified: Boolean = false,
    val language: String = "en",
    val linkedStudentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class Prefect(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val schoolScope: String = AppCopy.SCHOOL_SCOPE,
    val fullName: String = "",
    val admissionNumber: String = "",
    val gradeClass: String = "",
    val positionEn: String = "",
    val positionSi: String = "",
    val term: String = "2026",
    val appointmentDate: String = "",
    val activeState: String = "ACTIVE",
    val opaqueQrToken: String = "",
    val nfcTagId: String = "",
    val meritTotal: Long = 0L,
    val demeritTotal: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = buildMap {
        put("ownerUid", ownerUid)
        put("schoolScope", AppCopy.SCHOOL_SCOPE)
        put("fullName", fullName.trim())
        put("admissionNumber", admissionNumber.trim().uppercase())
        put("gradeClass", gradeClass.trim())
        put("positionEn", positionEn.trim())
        put("positionSi", positionSi.trim())
        put("term", term.trim())
        if (appointmentDate.isNotBlank()) put("appointmentDate", appointmentDate.trim())
        put("activeState", activeState)
        put("opaqueQrToken", opaqueQrToken.trim())
        if (nfcTagId.isNotBlank()) put("nfcTagId", nfcTagId.trim())
        put("meritTotal", meritTotal)
        put("demeritTotal", demeritTotal)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val schoolScope: String = AppCopy.SCHOOL_SCOPE,
    val fullName: String = "",
    val admissionNumber: String = "",
    val gradeClass: String = "",
    val studentStatus: String = "ACTIVE",
    val opaqueQrToken: String = "",
    val nfcTagId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = buildMap {
        put("ownerUid", ownerUid)
        put("schoolScope", AppCopy.SCHOOL_SCOPE)
        put("fullName", fullName.trim())
        put("admissionNumber", admissionNumber.trim().uppercase())
        put("gradeClass", gradeClass.trim())
        put("studentStatus", studentStatus)
        put("opaqueQrToken", opaqueQrToken.trim())
        if (nfcTagId.isNotBlank()) put("nfcTagId", nfcTagId.trim())
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val recordedBy: String = "",
    val schoolScope: String = AppCopy.SCHOOL_SCOPE,
    val targetId: String = "",
    val targetName: String = "",
    val targetType: String = "PREFECT",
    val mode: String = "DAILY",
    val method: String = "NFC",
    val status: String = "PRESENT",
    val dateKey: String = "",
    val timeLabel: String = "",
    val syncSource: String = "ONLINE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Duty(
    @DocumentId val id: String = "",
    val createdBy: String = "",
    val schoolScope: String = AppCopy.SCHOOL_SCOPE,
    val title: String = "",
    val location: String = "",
    val dateKey: String = "",
    val timeSlot: String = "",
    val assignedNames: String = "",
    val status: String = "SCHEDULED",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MeritRecord(
    @DocumentId val id: String = "",
    val awardingOfficerUid: String = "",
    val schoolScope: String = AppCopy.SCHOOL_SCOPE,
    val targetId: String = "",
    val targetName: String = "",
    val kind: String = "MERIT",
    val points: Long = 1L,
    val reason: String = "",
    val status: String = "PENDING",
    val approvedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SchoolEvent(
    @DocumentId val id: String = "",
    val createdBy: String = "",
    val schoolScope: String = AppCopy.SCHOOL_SCOPE,
    val kind: String = "EVENT",
    val title: String = "",
    val titleSi: String = "",
    val dateKey: String = "",
    val timeLabel: String = "",
    val location: String = "",
    val agenda: String = "",
    val publicApproved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaveRequest(
    @DocumentId val id: String = "",
    val requesterUid: String = "",
    val requesterName: String = "",
    val dateRange: String = "",
    val reason: String = "",
    val status: String = "PENDING",
    val reviewerUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Complaint(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val category: String = "Welfare",
    val subject: String = "",
    val details: String = "",
    val confidential: Boolean = true,
    val status: String = "OPEN",
    val resolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EquipmentItem(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val schoolScope: String = AppCopy.SCHOOL_SCOPE,
    val name: String = "",
    val itemCode: String = "",
    val condition: String = "GOOD",
    val assignedTo: String = "",
    val opaqueQrToken: String = "",
    val nfcTagId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val schoolScope: String = AppCopy.SCHOOL_SCOPE,
    val title: String = "",
    val titleSi: String = "",
    val body: String = "",
    val bodySi: String = "",
    val publicApproved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ApprovalRequest(
    @DocumentId val id: String = "",
    val requesterUid: String = "",
    val source: String = "USER",
    val category: String = "GENERAL",
    val summary: String = "",
    val details: String = "",
    val status: String = "PENDING",
    val reviewerUid: String = "",
    val decisionReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class KnowledgeEntry(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val schoolScope: String = AppCopy.SCHOOL_SCOPE,
    val title: String = "",
    val content: String = "",
    val verificationStatus: String = "UNVERIFIED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val action: String = "",
    val targetPath: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SchoolInfoItem(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val schoolScope: String = AppCopy.SCHOOL_SCOPE,
    val category: String = "History",
    val titleEn: String = "",
    val titleSi: String = "",
    val contentEn: String = "",
    val contentSi: String = "",
    val referenceUrl: String = "",
    val verificationStatus: String = "UNVERIFIED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiServiceRequest(
    @DocumentId val id: String = "",
    val requesterUid: String = "",
    val requesterName: String = "",
    val serviceName: String = "",
    val description: String = "",
    val approvalStatus: String = "PENDING",
    val activationStatus: String = "DISABLED",
    val reviewerUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiFeedback(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val aiAnswerSnippet: String = "",
    val issueNote: String = "",
    val sourceCategory: String = "GENERAL",
    val reviewStatus: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
