package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.data.model.ApprovalRequest
import com.example.data.model.AttendanceRecord
import com.example.data.model.AuditLog
import com.example.data.model.Complaint
import com.example.data.model.EquipmentItem
import com.example.data.model.LeaveRequest
import com.example.data.model.Prefect
import com.example.data.model.SchoolEvent
import com.example.data.model.Student
import com.example.data.repository.KcsRepository
import com.example.i18n.AppCopy
import com.example.i18n.AppLanguage
import com.example.i18n.tr
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.LoadingPanel
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.DataState
import com.example.util.ExportHelper

@Composable
fun EventsCalendarScreen(
    language: AppLanguage,
    state: DataState<List<SchoolEvent>>,
    onCreateEvent: (String, String, String, String, String, String, String) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(
            title = tr(language, "Meetings, Events & Holidays", "රැස්වීම්, උත්සව සහ නිවාඩු"),
            actionLabel = tr(language, "+ Add", "+ එක් කරන්න"),
            onAction = { showAdd = true }
        )
        when (state) {
            is DataState.Loading -> LoadingPanel()
            is DataState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is DataState.Success -> {
                if (state.data.isEmpty()) {
                    EmptyModuleState(title = tr(language, "Calendar Empty", "දින දර්ශනය හිස්ය"), message = tr(language, "Add prefect meetings, school events, or official holidays.", "රැස්වීම්, උත්සව සහ පාසල් නිවාඩු දින එක් කරන්න."), actionLabel = tr(language, "Add Event", "එක් කරන්න"), onAction = { showAdd = true })
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.data, key = { it.id }) { e ->
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(if (language == AppLanguage.SI && e.titleSi.isNotBlank()) e.titleSi else e.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${e.dateKey} • ${e.timeLabel} • ${e.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(e.kind, if (e.kind == "HOLIDAY") AntiqueGold else StatusInfo)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAdd) {
        var kind by remember { mutableStateOf("MEETING") }
        var title by remember { mutableStateOf("") }
        var titleSi by remember { mutableStateOf("") }
        var time by remember { mutableStateOf("02:00 PM") }
        var loc by remember { mutableStateOf("College Hall") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(language, "Add Calendar Entry", "දින දර්ශනයට එක් කරන්න")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("MEETING" to "රැස්වීම", "EVENT" to "උත්සවය", "HOLIDAY" to "නිවාඩු").forEach { (k, si) ->
                            FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(tr(language, k, si), style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(tr(language, "Title (EN)", "මාතෘකාව (ඉංග්‍රීසි)")) })
                    OutlinedTextField(value = titleSi, onValueChange = { titleSi = it }, label = { Text(tr(language, "Title (SI, optional)", "මාතෘකාව (සිංහල, අවශ්‍ය නම්)")) })
                    OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text(tr(language, "Time", "වේලාව")) })
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text(tr(language, "Location", "ස්ථානය")) })
                }
            },
            confirmButton = { Button(onClick = { onCreateEvent(kind, title, titleSi, KcsRepository.todayKey(), time, loc, ""); showAdd = false }) { Text(tr(language, "Save", "සුරකින්න")) } },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(language, "Cancel", "අවලංගු කරන්න")) } }
        )
    }
}

@Composable
fun LeaveRequestsScreen(
    language: AppLanguage,
    state: DataState<List<LeaveRequest>>,
    defaultName: String,
    onSubmitLeave: (String, String, String) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(tr(language, "Leave Requests", "නිවාඩු ඉල්ලීම්"), tr(language, "+ Request", "+ ඉල්ලීම"), { showAdd = true })
        when (state) {
            is DataState.Loading -> LoadingPanel()
            is DataState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is DataState.Success -> {
                if (state.data.isEmpty()) {
                    EmptyModuleState(title = tr(language, "No Leave Requests", "නිවාඩු ඉල්ලීම් නොමැත"), message = tr(language, "Approved leave is excluded from absence alerts.", "අනුමත නිවාඩු නොපැමිණීමේ අනතුරු ඇඟවීම් වලින් ඉවත් කෙරේ."), actionLabel = tr(language, "Request Leave", "නිවාඩු ඉල්ලන්න"), onAction = { showAdd = true })
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.data, key = { it.id }) { lr ->
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${lr.requesterName} • ${lr.dateRange}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(lr.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(lr.status, if (lr.status == "APPROVED") StatusSuccess else StatusWarning)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAdd) {
        var name by remember { mutableStateOf(defaultName) }
        var range by remember { mutableStateOf(KcsRepository.todayKey()) }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(language, "Submit Leave Request", "නිවාඩු ඉල්ලීම යොමු කරන්න")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr(language, "Student / Prefect Name", "සිසුවාගේ / නායකයාගේ නම")) })
                    OutlinedTextField(value = range, onValueChange = { range = it }, label = { Text(tr(language, "Date Range", "දින පරාසය")) })
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text(tr(language, "Reason", "හේතුව")) })
                }
            },
            confirmButton = { Button(onClick = { onSubmitLeave(name, range, reason); showAdd = false }) { Text(tr(language, "Submit", "ඉදිරිපත් කරන්න")) } },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(language, "Cancel", "අවලංගු කරන්න")) } }
        )
    }
}

@Composable
fun AnnouncementsScreen(
    language: AppLanguage,
    state: DataState<List<Announcement>>,
    onCreate: (String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(tr(language, "Announcements", "පාසල් දැන්වීම්"), tr(language, "+ Draft", "+ කෙටුම්පත"), { showAdd = true })
        when (state) {
            is DataState.Loading -> LoadingPanel()
            is DataState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is DataState.Success -> {
                if (state.data.isEmpty()) {
                    EmptyModuleState(title = tr(language, "No Notices", "දැන්වීම් නොමැත"), message = tr(language, "Draft bilingual notices and share manually via WhatsApp.", "ද්විභාෂා දැන්වීම් සාදා අතින් WhatsApp හරහා බෙදාගන්න."), actionLabel = tr(language, "Draft Notice", "දැන්වීමක් සාදන්න"), onAction = { showAdd = true })
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.data, key = { it.id }) { a ->
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(if (language == AppLanguage.SI && a.titleSi.isNotBlank()) a.titleSi else a.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(4.dp))
                                    Text(if (language == AppLanguage.SI && a.bodySi.isNotBlank()) a.bodySi else a.body, style = MaterialTheme.typography.bodySmall)
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedButton(onClick = {
                                        ExportHelper.shareTextManual(context, "${a.title}\n\n${a.body}\n— ${AppCopy.SCHOOL_NAME_EN}", tr(language, "Share Notice (WhatsApp / Manual)", "දැන්වීම බෙදාගන්න (WhatsApp / අතින්)"))
                                    }) {
                                        Icon(Icons.Filled.Share, contentDescription = tr(language, "Manual Share", "අතින් බෙදාගන්න"), modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(tr(language, "Share Manually", "අතින් බෙදාගන්න"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var titleSi by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(language, "Draft Bilingual Announcement", "ද්විභාෂා දැන්වීම් කෙටුම්පත")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(tr(language, "Title (EN)", "මාතෘකාව (ඉංග්‍රීසි)")) })
                    OutlinedTextField(value = titleSi, onValueChange = { titleSi = it }, label = { Text(tr(language, "Title (SI, optional)", "මාතෘකාව (සිංහල, අවශ්‍ය නම්)")) })
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text(tr(language, "Message Body", "දැන්වීමේ විස්තරය")) }, minLines = 3)
                }
            },
            confirmButton = { Button(onClick = { onCreate(title, titleSi, body, ""); showAdd = false }) { Text(tr(language, "Draft", "සුරකින්න")) } },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(language, "Cancel", "අවලංගු කරන්න")) } }
        )
    }
}

@Composable
fun ComplaintsScreen(
    language: AppLanguage,
    state: DataState<List<Complaint>>,
    onSubmit: (String, String, String, Boolean) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(tr(language, "Confidential Welfare", "රහස්‍ය පැමිණිලි සහ සුභසාධන"), tr(language, "+ Report", "+ වාර්තා"), { showAdd = true })
        Text(tr(language, "Strictly restricted to you and verified school administrators.", "මෙම වාර්තා ඔබට සහ බලයලත් පරිපාලකවරුන්ට පමණක් සීමා වේ."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        when (state) {
            is DataState.Loading -> LoadingPanel()
            is DataState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is DataState.Success -> {
                if (state.data.isEmpty()) {
                    EmptyModuleState(title = tr(language, "No Complaints", "පැමිණිලි නොමැත"), message = tr(language, "Submit welfare or safety concerns confidentially.", "සුභසාධන හෝ ආරක්ෂක ගැටලු රහස්‍යව යොමු කරන්න."), actionLabel = tr(language, "Submit Report", "වාර්තා කරන්න"), onAction = { showAdd = true })
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.data, key = { it.id }) { c ->
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(c.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${c.category} • ${c.details}", style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                    }
                                    StatusPill(c.status, if (c.status == "RESOLVED") StatusSuccess else StatusError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAdd) {
        var cat by remember { mutableStateOf("Welfare") }
        var subj by remember { mutableStateOf("") }
        var det by remember { mutableStateOf("") }
        var conf by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(language, "Confidential Welfare Report", "රහස්‍ය සුභසාධන වාර්තාව")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text(tr(language, "Category", "වර්ගය")) })
                    OutlinedTextField(value = subj, onValueChange = { subj = it }, label = { Text(tr(language, "Subject", "විෂය")) })
                    OutlinedTextField(value = det, onValueChange = { det = it }, label = { Text(tr(language, "Details", "විස්තර")) }, minLines = 3)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = conf, onCheckedChange = { conf = it })
                        Text(tr(language, "Keep identity strictly confidential", "අනන්‍යතාවය රහසිගතව තබාගන්න"), style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { Button(onClick = { onSubmit(cat, subj, det, conf); showAdd = false }) { Text(tr(language, "Submit", "යොමු කරන්න")) } },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(language, "Cancel", "අවලංගු කරන්න")) } }
        )
    }
}

@Composable
fun EquipmentScreen(
    language: AppLanguage,
    state: DataState<List<EquipmentItem>>,
    onAdd: (String, String, String, String) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(tr(language, "Equipment Inventory", "උපකරණ ලේඛනය"), tr(language, "+ Item", "+ අයිතමය"), { showAdd = true })
        when (state) {
            is DataState.Loading -> LoadingPanel()
            is DataState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is DataState.Success -> {
                if (state.data.isEmpty()) {
                    EmptyModuleState(title = tr(language, "No Equipment Registered", "උපකරණ ලියාපදිංචි කර නැත"), message = tr(language, "Track walkie-talkies, sashes, megaphones & flags with QR/NFC.", "කතා යන්ත්‍ර, පටි සහ ධජ QR/NFC මගින් ලුහුබඳින්න."), actionLabel = tr(language, "Add Equipment", "උපකරණ එක් කරන්න"), onAction = { showAdd = true })
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.data, key = { it.id }) { e ->
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${e.name} (${e.itemCode})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${tr(language, "Assigned", "භාරව")}: ${e.assignedTo.ifBlank { tr(language, "Store Room", "ගබඩාව") }} • Token: ${e.opaqueQrToken}", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                                    }
                                    StatusPill(e.condition, if (e.condition == "GOOD") StatusSuccess else StatusWarning)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var cond by remember { mutableStateOf("GOOD") }
        var assigned by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(language, "Register Equipment", "උපකරණය ලියාපදිංචි කරන්න")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr(language, "Item Name", "භාණ්ඩයේ නම")) })
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text(tr(language, "Code (e.g. EQ-01)", "කේතය (උදා: EQ-01)")) })
                    OutlinedTextField(value = assigned, onValueChange = { assigned = it }, label = { Text(tr(language, "Responsible Prefect (optional)", "භාර ශිෂ්‍ය නායක (අවශ්‍ය නම්)")) })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("GOOD" to "හොඳ", "FAIR" to "සාමාන්‍ය", "MISSING" to "නැතිවූ").forEach { (c, si) ->
                            FilterChip(selected = cond == c, onClick = { cond = c }, label = { Text(tr(language, c, si), style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { onAdd(name, code, cond, assigned); showAdd = false }) { Text(tr(language, "Save", "සුරකින්න")) } },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(language, "Cancel", "අවලංගු කරන්න")) } }
        )
    }
}

@Composable
fun ApprovalsScreen(
    language: AppLanguage,
    state: DataState<List<ApprovalRequest>>,
    isAdmin: Boolean,
    onReview: (String, Boolean, String) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(tr(language, "Admin Approval Centre", "පරිපාලක අනුමැති මධ්‍යස්ථානය"))
        when (state) {
            is DataState.Loading -> LoadingPanel()
            is DataState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is DataState.Success -> {
                if (state.data.isEmpty()) {
                    EmptyModuleState(title = tr(language, "No Approval Requests", "අනුමැති ඉල්ලීම් නොමැත"), message = tr(language, "KC Smart AI proposals and user requests appear here for human review.", "AI යෝජනා සහ පරිශීලක ඉල්ලීම් පරිපාලක සමාලෝචනය සඳහා මෙහි දිස්වේ."))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.data, key = { it.id }) { req ->
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                                Column(Modifier.padding(14.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(req.source, if (req.source == "KC_SMART_AI") AntiqueGold else StatusInfo)
                                        StatusPill(req.status, when (req.status) { "APPROVED" -> StatusSuccess; "REJECTED" -> StatusError; else -> StatusWarning })
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(req.summary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(req.details, style = MaterialTheme.typography.bodySmall, maxLines = 4)
                                    if (isAdmin && req.status == "PENDING") {
                                        Spacer(Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { onReview(req.id, true, "Approved via KCSPB") }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)) {
                                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(tr(language, "Approve", "අනුමත කරන්න"))
                                            }
                                            OutlinedButton(onClick = { onReview(req.id, false, "Declined") }) {
                                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(tr(language, "Reject", "ප්‍රතික්ෂේප කරන්න"))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CertificatesScreen(language: AppLanguage) {
    val context = LocalContext.current
    var recipient by remember { mutableStateOf("") }
    var adm by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("Senior Prefect — 2026") }
    var signatory by remember { mutableStateOf("Master-in-Charge") }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(tr(language, "Certificates & Letters (PDF Draft)", "සහතික සහ නිල ලිපි (PDF කෙටුම්පත)"))
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(language, "Generates an A4 landscape draft PDF with blank physical signature lines. Never fabricates official seals or signatures.", "නිල මුද්‍රා හෝ අත්සන් ව්‍යාජ ලෙස නිර්මාණය නොකරන PDF කෙටුම්පතක් සාදයි."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text(tr(language, "Recipient Full Name", "ලබන්නාගේ සම්පූර්ණ නම")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = adm, onValueChange = { adm = it }, label = { Text(tr(language, "Admission Number", "ඇතුළත් අංකය")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(tr(language, "Position / Achievement", "තනතුර / ජයග්‍රහණය")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = signatory, onValueChange = { signatory = it }, label = { Text(tr(language, "Signatory Role Label", "අත්සන් තනතුර")) }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        ExportHelper.exportCertificatePdf(
                            context,
                            recipient.ifBlank { "Student Name" },
                            adm.ifBlank { "KC-XXXX" },
                            title,
                            KcsRepository.todayKey(),
                            signatory
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr(language, "Generate & Share PDF Draft", "PDF සහතික කෙටුම්පත සාදන්න"))
                }
            }
        }
    }
}

@Composable
fun AuditLogsScreen(language: AppLanguage, state: DataState<List<AuditLog>>) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(tr(language, "Immutable Audit Logs", "වෙනස් කළ නොහැකි විගණන සටහන්"))
        when (state) {
            is DataState.Loading -> LoadingPanel()
            is DataState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is DataState.Success -> {
                if (state.data.isEmpty()) {
                    EmptyModuleState(title = tr(language, "No Audit Logs", "විගණන සටහන් නොමැත"), message = tr(language, "Security & operational events are appended here automatically.", "ආරක්ෂක සහ පද්ධති ක්‍රියාකාරකම් ස්වයංක්‍රීයව මෙහි සටහන් වේ."))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.data, key = { it.id }) { log ->
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(log.action, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                                    Text(log.details, style = MaterialTheme.typography.bodySmall)
                                    Text(log.targetPath, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BackupAndWebScreen(
    language: AppLanguage,
    prefects: List<Prefect>,
    students: List<Student>,
    attendance: List<AttendanceRecord>
) {
    val context = LocalContext.current
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            SectionHeaderRow(tr(language, "Web Portal Login & Backups", "Web පිවිසුම සහ උපස්ථ"))
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr(language, "Web Login Companion", "වෙබ් පිවිසුම් සහායකය"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Project ID: planning-with-ai-d7698\nAuth Provider: Google Sign-In (Shared across Android & Web)\nFirestore DB: ai-studio-android-kcspbpre-315e2ffd-0627-4993-a5ee-488d32939095",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AppCopy.WEB_COMPANION_URL))) } catch (_: Exception) {}
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr(language, "Open Web App Login", "Web පිවිසුම් පිටුව විවෘත කරන්න"))
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr(language, "Manual Data Export (Free-Tier Friendly)", "දත්ත අපනයනය සහ උපස්ථ"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        tr(language, "Export live records (${prefects.size} prefects, ${students.size} students, ${attendance.size} attendance logs) safely as JSON or CSV.", "සජීවී දත්ත JSON හෝ CSV ලෙස ආරක්ෂිතව අපනයනය කරන්න."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { ExportHelper.exportBackupJson(context, prefects, students, attendance) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("JSON Backup")
                        }
                        OutlinedButton(
                            onClick = { ExportHelper.exportStudentsCsv(context, students) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Students CSV")
                        }
                    }
                }
            }
        }
    }
}
