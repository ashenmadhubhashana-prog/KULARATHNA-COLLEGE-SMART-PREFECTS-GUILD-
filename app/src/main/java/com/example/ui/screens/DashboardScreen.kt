package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TimeToLeave
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.PendingSyncOpEntity
import com.example.data.model.Announcement
import com.example.data.model.ApprovalRequest
import com.example.data.model.AttendanceRecord
import com.example.data.model.Duty
import com.example.data.model.MeritRecord
import com.example.data.model.Prefect
import com.example.data.model.Student
import com.example.data.model.UserProfile
import com.example.data.repository.KcsRepository
import com.example.i18n.AppCopy
import com.example.i18n.AppLanguage
import com.example.i18n.tr
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.DataState

enum class KcsModuleRoute(val labelEn: String, val labelSi: String) {
    HOME("Dashboard", "මුල් පුවරුව"),
    NFC_QR("NFC & QR", "NFC සහ QR"),
    AI("KC Smart AI", "KC AI"),
    PREFECTS("Prefects", "ශිෂ්‍ය නායක"),
    STUDENTS("Students", "සිසුන්"),
    ATTENDANCE("Attendance", "පැමිණීම"),
    DUTIES("Duties", "රාජකාරි"),
    MERITS("Merits", "කුසලතා"),
    EVENTS("Calendar", "දින දර්ශනය"),
    LEAVE("Leave", "නිවාඩු"),
    ANNOUNCEMENTS("Notices", "දැන්වීම්"),
    COMPLAINTS("Welfare", "පැමිණිලි"),
    EQUIPMENT("Inventory", "උපකරණ"),
    APPROVALS("Approvals", "අනුමැතිය"),
    SCHOOL_INFO("School Info Box", "පාසල් තොරතුරු"),
    USER_ROLES("Users & Roles", "පරිශීලක/තනතුරු"),
    AI_ADMIN("AI Admin", "AI පාලනය"),
    CERTIFICATES("Certificates", "සහතික"),
    AUDIT_LOGS("Audit Logs", "විගණන සටහන්"),
    BACKUP_WEB("Web & Backup", "Web සහ උපස්ථ"),
    MORE("Modules", "සියලු මොඩියුල")
}

@Composable
fun DashboardScreen(
    language: AppLanguage,
    profile: UserProfile?,
    prefectsState: DataState<List<Prefect>>,
    studentsState: DataState<List<Student>>,
    attendanceState: DataState<List<AttendanceRecord>>,
    dutiesState: DataState<List<Duty>>,
    meritsState: DataState<List<MeritRecord>>,
    approvalsState: DataState<List<ApprovalRequest>>,
    announcementsState: DataState<List<Announcement>>,
    offlineQueue: List<PendingSyncOpEntity>,
    onSyncNow: () -> Unit,
    onNavigate: (KcsModuleRoute) -> Unit
) {
    val prefects = (prefectsState as? DataState.Success)?.data.orEmpty()
    val students = (studentsState as? DataState.Success)?.data.orEmpty()
    val attendance = (attendanceState as? DataState.Success)?.data.orEmpty()
    val duties = (dutiesState as? DataState.Success)?.data.orEmpty()
    val merits = (meritsState as? DataState.Success)?.data.orEmpty()
    val approvals = (approvalsState as? DataState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? DataState.Success)?.data.orEmpty()

    val todayKey = KcsRepository.todayKey()
    val activePrefects = prefects.count { it.activeState == "ACTIVE" }
    val todayAttendance = attendance.count { it.dateKey == todayKey }
    val completedDuties = duties.count { it.status == "COMPLETED" }
    val pendingApprovals = approvals.count { it.status == "PENDING" }
    val netMeritPoints = merits.filter { it.status == "APPROVED" }.sumOf { if (it.kind == "MERIT") it.points else -it.points }

    val previewBanner = if (LocalInspectionMode.current) painterResource(R.drawable.img_portal_banner) else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Branded Institutional Header Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldPrimary)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_portal_banner,
                        contentDescription = null,
                        placeholder = previewBanner,
                        error = previewBanner,
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(EmeraldDeep.copy(alpha = 0.85f), EmeraldPrimary.copy(alpha = 0.55f))
                                )
                            )
                    )
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = profile?.parsedRole?.let { tr(language, it.labelEn, it.labelSi) }
                                    ?: tr(language, "Signing in...", "පිවිසෙමින්..."),
                                color = AntiqueGold
                            )
                            Text(
                                text = todayKey,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = tr(
                                language,
                                "Welcome, ${profile?.displayName ?: "Member"}",
                                "සාදරයෙන් පිළිගනිමු, ${profile?.displayName ?: "සාමාජික"}"
                            ),
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tr(language, AppCopy.SCHOOL_NAME_EN, "${AppCopy.APP_BRAND_SI} — ${AppCopy.SCHOOL_NAME_SI}"),
                            style = MaterialTheme.typography.bodySmall,
                            color = AntiqueGold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = { onNavigate(KcsModuleRoute.NFC_QR) },
                                shape = RoundedCornerShape(50),
                                color = AntiqueGold
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Nfc, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        tr(language, "NFC / QR Scan", "NFC / QR ස්කෑන්"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldDeep,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Surface(
                                onClick = { onNavigate(KcsModuleRoute.AI) },
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "KC Smart AI",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Offline Sync Queue Banner (Never silently drop records!)
        if (offlineQueue.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = StatusWarning.copy(alpha = 0.14f)),
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                tr(language, "${offlineQueue.size} Pending Offline Scan(s)", "නොබැඳි ස්කෑන් ${offlineQueue.size}ක් සමමුහුර්ත කිරීමට ඇත"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = StatusWarning
                            )
                            Text(
                                tr(language, "Safely saved in Room queue.", "Room දේශීය ගබඩාවේ ආරක්ෂිතව සුරැකී ඇත."),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Button(
                            onClick = onSyncNow,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusWarning),
                            modifier = Modifier.testTag("sync_offline_queue_button")
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(language, "Sync", "සමමුහුර්ත"))
                        }
                    }
                }
            }
        }

        // Real Calculated Analytics KPI Grid (Zero Invented Numbers!)
        item {
            SectionHeaderRow(
                title = tr(language, "Live School Analytics", "සජීවී පාසල් විශ්ලේෂණ")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = tr(language, "Active Prefects", "ක්‍රියාකාරී නායකයින්"),
                    value = "$activePrefects",
                    subtitle = "${prefects.size} ${tr(language, "total", "මුළු")}",
                    icon = Icons.Filled.Shield,
                    accent = EmeraldPrimary,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = tr(language, "Students", "ලියාපදිංචි සිසුන්"),
                    value = "${students.size}",
                    subtitle = tr(language, "Verified IDs", "තහවුරු හැඳුනුම්"),
                    icon = Icons.Filled.School,
                    accent = StatusInfo,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = tr(language, "Today Attendance", "අද පැමිණීම"),
                    value = "$todayAttendance",
                    subtitle = "${attendance.size} ${tr(language, "all-time", "මුළු වාර්තා")}",
                    icon = Icons.Filled.VerifiedUser,
                    accent = StatusSuccess,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = tr(language, "Duties Done", "නිම කළ රාජකාරි"),
                    value = "$completedDuties/${duties.size}",
                    subtitle = tr(language, "Live Firestore", "සජීවී දත්ත"),
                    icon = Icons.Filled.AssignmentTurnedIn,
                    accent = AntiqueGold,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = tr(language, "Pending Approvals", "අනුමැතිය බලාපොරොත්තු"),
                    value = "$pendingApprovals",
                    subtitle = tr(language, "Human review", "පරිපාලක සමාලෝචන"),
                    icon = Icons.Filled.Approval,
                    accent = StatusWarning,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = tr(language, "Net Merit Pts", "ශුද්ධ කුසලතා ලකුණු"),
                    value = "$netMeritPoints",
                    subtitle = "${merits.size} ${tr(language, "records", "වාර්තා")}",
                    icon = Icons.Filled.EmojiEvents,
                    accent = EmeraldPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Module Shortcuts Grid
        item {
            SectionHeaderRow(
                title = tr(language, "Management Modules", "කළමනාකරණ මොඩියුල"),
                actionLabel = tr(language, "All", "සියල්ල"),
                onAction = { onNavigate(KcsModuleRoute.MORE) }
            )
            Spacer(modifier = Modifier.height(8.dp))
            val quickModules = listOf(
                Triple(KcsModuleRoute.SCHOOL_INFO, Icons.Filled.Info, EmeraldPrimary),
                Triple(KcsModuleRoute.PREFECTS, Icons.Filled.Shield, EmeraldPrimary),
                Triple(KcsModuleRoute.STUDENTS, Icons.Filled.Badge, StatusInfo),
                Triple(KcsModuleRoute.ATTENDANCE, Icons.Filled.VerifiedUser, StatusSuccess),
                Triple(KcsModuleRoute.DUTIES, Icons.Filled.AssignmentTurnedIn, AntiqueGold),
                Triple(KcsModuleRoute.MERITS, Icons.Filled.EmojiEvents, EmeraldPrimary),
                Triple(KcsModuleRoute.USER_ROLES, Icons.Filled.ManageAccounts, StatusInfo),
                Triple(KcsModuleRoute.AI_ADMIN, Icons.Filled.AdminPanelSettings, AntiqueGold),
                Triple(KcsModuleRoute.APPROVALS, Icons.Filled.Approval, StatusWarning)
            )
            quickModules.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { (route, icon, color) ->
                        ModuleShortcutTile(
                            label = tr(language, route.labelEn, route.labelSi),
                            icon = icon,
                            color = color,
                            onClick = { onNavigate(route) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Latest Announcements
        item {
            SectionHeaderRow(
                title = tr(language, "Latest Notices", "නවතම දැන්වීම්"),
                actionLabel = tr(language, "View", "බලන්න"),
                onAction = { onNavigate(KcsModuleRoute.ANNOUNCEMENTS) }
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (announcements.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = tr(language, "No announcements posted yet. Tap Notices to draft one.", "තවමත් දැන්වීම් නොමැත. නව දැන්වීමක් සඳහා දැන්වීම් වෙත යන්න."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                announcements.take(3).forEach { notice ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (language == AppLanguage.SI && notice.titleSi.isNotBlank()) notice.titleSi else notice.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (language == AppLanguage.SI && notice.bodySi.isNotBlank()) notice.bodySi else notice.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ModuleShortcutTile(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AllModulesMenuScreen(
    language: AppLanguage,
    onNavigate: (KcsModuleRoute) -> Unit,
    onSignOut: () -> Unit
) {
    val entries = listOf(
        Triple(KcsModuleRoute.SCHOOL_INFO, Icons.Filled.Info, tr(language, "School info box & web URLs powering KC Smart AI", "KC Smart AI සඳහා පාසල් තොරතුරු කොටුව හා වෙබ් සබැඳි")),
        Triple(KcsModuleRoute.PREFECTS, Icons.Filled.Shield, tr(language, "Positions, Sinhala titles & NFC badges", "තනතුරු සහ NFC හැඳුනුම්පත්")),
        Triple(KcsModuleRoute.STUDENTS, Icons.Filled.Badge, tr(language, "Registry, duplicate guard & CSV export", "ලේඛනය සහ CSV අපනයනය")),
        Triple(KcsModuleRoute.NFC_QR, Icons.Filled.Nfc, tr(language, "NFC read/write & secure QR tokens", "NFC කියවීම/ලිවීම සහ QR")),
        Triple(KcsModuleRoute.ATTENDANCE, Icons.Filled.VerifiedUser, tr(language, "Daily, duty, meeting & event logs", "දෛනික, රාජකාරි සහ රැස්වීම්")),
        Triple(KcsModuleRoute.DUTIES, Icons.Filled.AssignmentTurnedIn, tr(language, "Schedules & completion tracking", "කාලසටහන් හා නිමාව")),
        Triple(KcsModuleRoute.MERITS, Icons.Filled.EmojiEvents, tr(language, "Points proposals & appeals", "කුසලතා ලකුණු හා අභියාචනා")),
        Triple(KcsModuleRoute.EVENTS, Icons.Filled.CalendarMonth, tr(language, "Meetings, events & school holidays", "රැස්වීම්, උත්සව හා නිවාඩු")),
        Triple(KcsModuleRoute.LEAVE, Icons.Filled.TimeToLeave, tr(language, "Student & prefect leave requests", "නිවාඩු ඉල්ලීම්")),
        Triple(KcsModuleRoute.ANNOUNCEMENTS, Icons.Filled.Campaign, tr(language, "Bilingual notices & manual WhatsApp share", "දැන්වීම් සහ WhatsApp බෙදාගැනීම")),
        Triple(KcsModuleRoute.COMPLAINTS, Icons.Filled.ReportProblem, tr(language, "Confidential welfare reporting", "රහස්‍ය පැමිණිලි සහ සුභසාධන")),
        Triple(KcsModuleRoute.EQUIPMENT, Icons.Filled.Inventory2, tr(language, "QR/NFC equipment inventory", "උපකරණ හා සම්පත් ලේඛනය")),
        Triple(KcsModuleRoute.USER_ROLES, Icons.Filled.ManageAccounts, tr(language, "Manage 3–4 admins, teachers & roles", "පරිපාලකවරුන් 3–4, ගුරුවරුන් හා තනතුරු")),
        Triple(KcsModuleRoute.AI_ADMIN, Icons.Filled.AdminPanelSettings, tr(language, "AI service requests & reported answers", "AI සේවා ඉල්ලීම් හා වැරදි පිළිතුරු වාර්තා")),
        Triple(KcsModuleRoute.APPROVALS, Icons.Filled.Approval, tr(language, "Admin queue & AI proposals", "පරිපාලක අනුමැතිය සහ AI යෝජනා")),
        Triple(KcsModuleRoute.CERTIFICATES, Icons.Filled.Description, tr(language, "Generate official PDF drafts", "PDF සහතික කෙටුම්පත්")),
        Triple(KcsModuleRoute.AUDIT_LOGS, Icons.Outlined.History, tr(language, "Immutable security & action trail", "වෙනස් කළ නොහැකි විගණන සටහන්")),
        Triple(KcsModuleRoute.BACKUP_WEB, Icons.Filled.OpenInBrowser, tr(language, "JSON backup & Web Login portal guide", "JSON උපස්ථ සහ Web පිවිසුම් මගපෙන්වීම"))
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                tr(language, "All KCSPB Modules", "සියලුම KCSPB මොඩියුල"),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
        items(entries.size) { index ->
            val (route, icon, desc) = entries[index]
            Card(
                onClick = { onNavigate(route) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = route.labelEn, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr(language, route.labelEn, route.labelSi), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(tr(language, "Sign Out / Switch Portal", "ඉවත් වන්න / පිවිසුම මාරු කරන්න"))
            }
        }
    }
}
