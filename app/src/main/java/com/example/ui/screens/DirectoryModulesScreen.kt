package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceRecord
import com.example.data.model.Duty
import com.example.data.model.MeritRecord
import com.example.data.model.Prefect
import com.example.data.model.Student
import com.example.data.repository.KcsRepository
import com.example.hardware.NfcManager
import com.example.i18n.AppLanguage
import com.example.i18n.DEFAULT_PREFECT_POSITIONS
import com.example.i18n.tr
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.LoadingPanel
import com.example.ui.components.OpaqueIdentityBadgeCard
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
fun PrefectDirectoryScreen(
    language: AppLanguage,
    state: DataState<List<Prefect>>,
    onAddPrefect: (String, String, String, String, String, String, String) -> Unit,
    onNotify: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var badgePrefect by remember { mutableStateOf<Prefect?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(
            title = tr(language, "Prefect Directory", "ශිෂ්‍ය නායක නාමාවලිය"),
            actionLabel = tr(language, "+ Register", "+ එක් කරන්න"),
            onAction = { showAddDialog = true }
        )
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text(tr(language, "Search name, position, admission no...", "නම, තනතුර, ඇතුළත් අංකය සොයන්න...")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        when (state) {
            is DataState.Loading -> LoadingPanel()
            is DataState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is DataState.Success -> {
                val filtered = state.data.filter {
                    search.isBlank() ||
                        it.fullName.contains(search, true) ||
                        it.admissionNumber.contains(search, true) ||
                        it.positionEn.contains(search, true) ||
                        it.positionSi.contains(search, true)
                }
                if (filtered.isEmpty()) {
                    EmptyModuleState(
                        icon = Icons.Filled.Shield,
                        title = tr(language, "No Prefects Found", "ශිෂ්‍ය නායකයින් හමු නොවීය"),
                        message = tr(language, "Register board members with Sinhala/English positions and NFC/QR badges.", "සිංහල/ඉංග්‍රීසි තනතුරු සහ QR/NFC හැඳුනුම්පත් සමඟ නායකයින් ලියාපදිංචි කරන්න."),
                        actionLabel = tr(language, "Register Prefect", "නායකයෙකු එක් කරන්න"),
                        onAction = { showAddDialog = true }
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filtered, key = { it.id }) { p ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(p.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                if (language == AppLanguage.SI) "${p.positionSi} (${p.positionEn})"
                                                else "${p.positionEn} • ${p.positionSi}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = EmeraldPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        StatusPill(p.activeState, StatusSuccess)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        "Adm: ${p.admissionNumber} • Grade ${p.gradeClass} • Term ${p.term}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { badgePrefect = p }) {
                                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(tr(language, "QR / NFC Badge", "QR / NFC හැඳුනුම්පත"))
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

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var adm by remember { mutableStateOf("") }
        var grade by remember { mutableStateOf("13-A") }
        var selectedPos by remember { mutableStateOf(DEFAULT_PREFECT_POSITIONS.first()) }
        var customPosEn by remember { mutableStateOf("") }
        var customPosSi by remember { mutableStateOf("") }
        var term by remember { mutableStateOf("2026") }
        var nfcUid by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(tr(language, "Register Prefect", "ශිෂ්‍ය නායක ලියාපදිංචිය")) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr(language, "Full Name", "සම්පූර්ණ නම")) }, singleLine = true) }
                    item { OutlinedTextField(value = adm, onValueChange = { adm = it }, label = { Text(tr(language, "Admission Number (e.g. KC2024)", "ඇතුළත් අංකය (උදා: KC2024)")) }, singleLine = true) }
                    item { OutlinedTextField(value = grade, onValueChange = { grade = it }, label = { Text(tr(language, "Grade & Class", "ශ්‍රේණිය සහ පන්තිය")) }, singleLine = true) }
                    item {
                        Text(tr(language, "Default Position", "පෙරනිමි තනතුර"), style = MaterialTheme.typography.labelMedium)
                        DEFAULT_PREFECT_POSITIONS.forEach { pos ->
                            FilterChip(
                                selected = selectedPos.key == pos.key && customPosEn.isBlank(),
                                onClick = { selectedPos = pos; customPosEn = ""; customPosSi = "" },
                                label = { Text("${pos.positionSi} / ${pos.positionEn}", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    item { OutlinedTextField(value = customPosEn, onValueChange = { customPosEn = it }, label = { Text(tr(language, "Custom Position (EN, optional)", "වෙනත් තනතුර (ඉංග්‍රීසි, අවශ්‍ය නම්)")) }, singleLine = true) }
                    item { OutlinedTextField(value = customPosSi, onValueChange = { customPosSi = it }, label = { Text(tr(language, "Custom Position (SI, optional)", "වෙනත් තනතුර (සිංහල, අවශ්‍ය නම්)")) }, singleLine = true) }
                    item { OutlinedTextField(value = term, onValueChange = { term = it }, label = { Text(tr(language, "Term", "කාලසීමාව / වර්ෂය")) }, singleLine = true) }
                    item { OutlinedTextField(value = nfcUid, onValueChange = { nfcUid = it }, label = { Text(tr(language, "NFC Tag UID (optional)", "NFC ටැග් අංකය (අවශ්‍ය නම්)")) }, singleLine = true) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val posEn = customPosEn.ifBlank { selectedPos.positionEn }
                        val posSi = customPosSi.ifBlank { selectedPos.positionSi }
                        onAddPrefect(name, adm, grade, posEn, posSi, term, nfcUid)
                        showAddDialog = false
                    },
                    modifier = Modifier.testTag("save_prefect_button")
                ) { Text(tr(language, "Save", "සුරකින්න")) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(tr(language, "Cancel", "අවලංගු කරන්න")) } }
        )
    }

    if (badgePrefect != null) {
        val bp = badgePrefect!!
        AlertDialog(
            onDismissRequest = { badgePrefect = null },
            title = { Text(bp.fullName) },
            text = {
                OpaqueIdentityBadgeCard(
                    name = bp.fullName,
                    subtitle = if (language == AppLanguage.SI) bp.positionSi else bp.positionEn,
                    admissionOrCode = bp.admissionNumber,
                    opaqueToken = bp.opaqueQrToken,
                    nfcTagId = bp.nfcTagId,
                    onQueueWriteNfc = {
                        NfcManager.queueWriteToken(bp.opaqueQrToken)
                        onNotify(tr(language, "Open NFC & QR tab and tap a blank NFC card to encode ${bp.fullName}'s ID.", "NFC & QR පිටුවට ගොස් හිස් NFC කාඩ්පතක් තබා ${bp.fullName} ගේ හැඳුනුම ලියන්න."))
                        badgePrefect = null
                    }
                )
            },
            confirmButton = { TextButton(onClick = { badgePrefect = null }) { Text(tr(language, "Close", "වසන්න")) } }
        )
    }
}

@Composable
fun StudentDirectoryScreen(
    language: AppLanguage,
    state: DataState<List<Student>>,
    onAddStudent: (String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    val students = (state as? DataState.Success)?.data.orEmpty()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(
            title = tr(language, "Student Directory", "ශිෂ්‍ය නාමාවලිය"),
            actionLabel = tr(language, "+ Student", "+ සිසුවෙක්"),
            onAction = { showAdd = true }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(tr(language, "Search admission no or name...", "නම හෝ ඇතුළත් අංකය...")) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = { ExportHelper.exportStudentsCsv(context, students) }) {
                Icon(Icons.Filled.Download, contentDescription = "Export CSV", modifier = Modifier.size(18.dp))
            }
        }
        when (state) {
            is DataState.Loading -> LoadingPanel()
            is DataState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is DataState.Success -> {
                val filtered = students.filter {
                    search.isBlank() || it.fullName.contains(search, true) || it.admissionNumber.contains(search, true)
                }
                if (filtered.isEmpty()) {
                    EmptyModuleState(
                        title = tr(language, "No Students Yet", "තවමත් සිසුන් නොමැත"),
                        message = tr(language, "Admission numbers are duplicate-protected by Firestore doc IDs.", "ඇතුළත් අංක ද්විත්ව ලියාපදිංචි වීම Firestore මගින් වළක්වයි."),
                        actionLabel = tr(language, "Register Student", "සිසුවෙකු එක් කරන්න"),
                        onAction = { showAdd = true }
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filtered, key = { it.id }) { s ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${s.admissionNumber} • Grade ${s.gradeClass} • NFC: ${s.nfcTagId.ifBlank { "—" }}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(s.studentStatus, StatusInfo)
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
        var adm by remember { mutableStateOf("") }
        var grade by remember { mutableStateOf("10-A") }
        var nfc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(language, "Register Student", "ශිෂ්‍ය ලියාපදිංචිය")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr(language, "Full Name", "සම්පූර්ණ නම")) }, singleLine = true)
                    OutlinedTextField(value = adm, onValueChange = { adm = it }, label = { Text(tr(language, "Admission Number", "ඇතුළත් අංකය")) }, singleLine = true)
                    OutlinedTextField(value = grade, onValueChange = { grade = it }, label = { Text(tr(language, "Grade & Class", "ශ්‍රේණිය සහ පන්තිය")) }, singleLine = true)
                    OutlinedTextField(value = nfc, onValueChange = { nfc = it }, label = { Text(tr(language, "NFC Tag UID (optional)", "NFC ටැග් අංකය (අවශ්‍ය නම්)")) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = { onAddStudent(name, adm, grade, nfc); showAdd = false }) { Text(tr(language, "Save", "සුරකින්න")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(language, "Cancel", "අවලංගු කරන්න")) } }
        )
    }
}

@Composable
fun AttendanceRegisterScreen(
    language: AppLanguage,
    state: DataState<List<AttendanceRecord>>,
    onGoScan: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(
            title = tr(language, "Attendance Register", "පැමිණීමේ ලේඛනය"),
            actionLabel = tr(language, "Scan NFC/QR", "NFC/QR ස්කෑන්"),
            onAction = onGoScan
        )
        when (state) {
            is DataState.Loading -> LoadingPanel()
            is DataState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is DataState.Success -> {
                if (state.data.isEmpty()) {
                    EmptyModuleState(
                        title = tr(language, "No Attendance Records", "පැමිණීමේ වාර්තා නොමැත"),
                        message = tr(language, "Use NFC tap or QR token check-in to record duplicate-protected attendance.", "ද්විත්ව පැමිණීම් වළක්වමින් NFC හෝ QR හරහා පැමිණීම සටහන් කරන්න."),
                        actionLabel = tr(language, "Open Scanner", "ස්කෑනරය විවෘත කරන්න"),
                        onAction = onGoScan
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.data.sortedByDescending { it.dateKey + it.timeLabel }, key = { it.id }) { r ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(r.targetName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${r.dateKey} • ${r.timeLabel} • ${r.mode} via ${r.method} (${r.syncSource})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(r.status, if (r.status == "PRESENT") StatusSuccess else StatusWarning)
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
fun DutiesScreen(
    language: AppLanguage,
    state: DataState<List<Duty>>,
    onCreateDuty: (String, String, String, String, String, String) -> Unit,
    onUpdateStatus: (String, String) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(
            title = tr(language, "Duty Management", "රාජකාරි කළමනාකරණය"),
            actionLabel = tr(language, "+ Duty", "+ රාජකාරි"),
            onAction = { showAdd = true }
        )
        when (state) {
            is DataState.Loading -> LoadingPanel()
            is DataState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is DataState.Success -> {
                if (state.data.isEmpty()) {
                    EmptyModuleState(
                        title = tr(language, "No Duties Scheduled", "රාජකාරි නොමැත"),
                        message = tr(language, "Assign gate, assembly, canteen, or traffic duties.", "ගේට්ටු, රැස්වීම් හා විනය රාජකාරි පවරන්න."),
                        actionLabel = tr(language, "Schedule Duty", "රාජකාරියක් එක් කරන්න"),
                        onAction = { showAdd = true }
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.data, key = { it.id }) { d ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(d.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        StatusPill(
                                            d.status,
                                            when (d.status) {
                                                "COMPLETED" -> StatusSuccess
                                                "MISSED" -> StatusError
                                                else -> AntiqueGold
                                            }
                                        )
                                    }
                                    Text("${d.location} • ${d.dateKey} • ${d.timeSlot}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Assigned: ${d.assignedNames}", style = MaterialTheme.typography.bodySmall)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (d.status != "COMPLETED") {
                                            Button(onClick = { onUpdateStatus(d.id, "COMPLETED") }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)) {
                                                Text(tr(language, "Mark Done", "නිමයි"), style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        if (d.status == "SCHEDULED") {
                                            OutlinedButton(onClick = { onUpdateStatus(d.id, "MISSED") }) {
                                                Text(tr(language, "Missed", "මඟ හැරුණි"), style = MaterialTheme.typography.labelSmall)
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

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var loc by remember { mutableStateOf("Main Gate") }
        var time by remember { mutableStateOf("07:00 - 07:45 AM") }
        var assigned by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(language, "Create Duty", "රාජකාරියක් සාදන්න")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(tr(language, "Duty Title", "රාජකාරි නම")) })
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text(tr(language, "Location", "ස්ථානය")) })
                    OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text(tr(language, "Time Slot", "වේලාව")) })
                    OutlinedTextField(value = assigned, onValueChange = { assigned = it }, label = { Text(tr(language, "Assigned Prefects", "පවරා ඇති ශිෂ්‍ය නායකයින්")) })
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(tr(language, "Notes (optional)", "සටහන් (අවශ්‍ය නම්)")) })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateDuty(title, loc, KcsRepository.todayKey(), time, assigned, notes)
                    showAdd = false
                }) { Text(tr(language, "Save", "සුරකින්න")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(language, "Cancel", "අවලංගු කරන්න")) } }
        )
    }
}

@Composable
fun MeritsScreen(
    language: AppLanguage,
    state: DataState<List<MeritRecord>>,
    onSubmitMerit: (String, String, String, Int, String) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(
            title = tr(language, "Merits & Demerits", "කුසලතා සහ අවකුසලතා"),
            actionLabel = tr(language, "+ Propose", "+ යෝජනාව"),
            onAction = { showAdd = true }
        )
        Text(
            tr(language, "All merit/demerit entries start PENDING and require human Admin review. AI cannot award points.", "සියලු ලකුණු යෝජනා පරිපාලක අනුමැතියට යටත් වේ."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        when (state) {
            is DataState.Loading -> LoadingPanel()
            is DataState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is DataState.Success -> {
                if (state.data.isEmpty()) {
                    EmptyModuleState(
                        title = tr(language, "No Merit Records", "කුසලතා වාර්තා නොමැත"),
                        message = tr(language, "Submit transparent merit or demerit proposals for review.", "කුසලතා හෝ අවකුසලතා යෝජනා ඉදිරිපත් කරන්න."),
                        actionLabel = tr(language, "Add Proposal", "යෝජනාවක් එක් කරන්න"),
                        onAction = { showAdd = true }
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.data, key = { it.id }) { m ->
                            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${m.targetName} (${if (m.kind == "MERIT") "+" else "-"}${m.points} pts)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(m.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(m.status, if (m.kind == "MERIT") StatusSuccess else StatusError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var targetName by remember { mutableStateOf("") }
        var targetId by remember { mutableStateOf("") }
        var kind by remember { mutableStateOf("MERIT") }
        var pointsText by remember { mutableStateOf("5") }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(language, "Propose Merit / Demerit", "කුසලතා / අවකුසලතා යෝජනාව")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = kind == "MERIT", onClick = { kind = "MERIT" }, label = { Text(tr(language, "MERIT", "කුසලතා")) })
                        FilterChip(selected = kind == "DEMERIT", onClick = { kind = "DEMERIT" }, label = { Text(tr(language, "DEMERIT", "අවකුසලතා")) })
                    }
                    OutlinedTextField(value = targetName, onValueChange = { targetName = it }, label = { Text(tr(language, "Student / Prefect Name", "සිසුවාගේ / නායකයාගේ නම")) })
                    OutlinedTextField(value = targetId, onValueChange = { targetId = it }, label = { Text(tr(language, "Admission No / ID", "ඇතුළත් අංකය / ID")) })
                    OutlinedTextField(value = pointsText, onValueChange = { pointsText = it.filter(Char::isDigit) }, label = { Text(tr(language, "Points (1-50)", "ලකුණු (1-50)")) })
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text(tr(language, "Reason", "හේතුව")) })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitMerit(targetId.ifBlank { targetName }, targetName, kind, pointsText.toIntOrNull()?.coerceIn(1, 50) ?: 5, reason)
                    showAdd = false
                }) { Text(tr(language, "Submit", "ඉදිරිපත් කරන්න")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(language, "Cancel", "අවලංගු කරන්න")) } }
        )
    }
}
