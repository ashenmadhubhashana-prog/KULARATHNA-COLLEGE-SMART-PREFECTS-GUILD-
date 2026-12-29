package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PendingSyncOpEntity
import com.example.data.model.EquipmentItem
import com.example.data.model.Prefect
import com.example.data.model.Student
import com.example.hardware.NfcHardwareStatus
import com.example.hardware.NfcManager
import com.example.hardware.NfcScanResult
import com.example.i18n.AppLanguage
import com.example.i18n.tr
import com.example.ui.components.OpaqueIdentityBadgeCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.DataState

@Composable
fun NfcQrHubScreen(
    language: AppLanguage,
    isOnline: Boolean,
    prefectsState: DataState<List<Prefect>>,
    studentsState: DataState<List<Student>>,
    equipmentState: DataState<List<EquipmentItem>>,
    offlineQueue: List<PendingSyncOpEntity>,
    onRecordAttendance: (targetId: String, targetName: String, targetType: String, mode: String, method: String, status: String) -> Unit,
    onBindNfcToPrefect: (prefectId: String, nfcUid: String) -> Unit,
    onSyncNow: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val nfcStatus = remember { NfcManager.checkStatus(context) }
    val pendingWriteToken by NfcManager.pendingWritePayload.collectAsStateWithLifecycle()

    var attendanceMode by remember { mutableStateOf("PREFECT") }
    var attendanceStatus by remember { mutableStateOf("PRESENT") }
    var manualTokenInput by remember { mutableStateOf("") }
    var lastScanResult by remember { mutableStateOf<NfcScanResult?>(null) }
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPerm = granted
        onNotify(
            if (granted) tr(language, "Camera permission granted for QR checks.", "QR ස්කෑන් සඳහා කැමරා අවසරය ලැබුණි.")
            else tr(language, "Camera denied — use NFC or token lookup.", "කැමරා අවසරය ප්‍රතික්ෂේප විය — NFC හෝ ID භාවිතා කරන්න.")
        )
    }

    val prefects = (prefectsState as? DataState.Success)?.data.orEmpty()
    val students = (studentsState as? DataState.Success)?.data.orEmpty()
    val equipment = (equipmentState as? DataState.Success)?.data.orEmpty()

    fun matchAndProcess(rawTokenOrUid: String, method: String) {
        val clean = rawTokenOrUid.removePrefix("kcspb://id/").trim()
        if (clean.isBlank()) return
        val matchedPrefect = prefects.firstOrNull {
            it.opaqueQrToken.equals(clean, true) ||
                it.nfcTagId.equals(clean, true) ||
                it.admissionNumber.equals(clean, true)
        }
        val matchedStudent = students.firstOrNull {
            it.opaqueQrToken.equals(clean, true) ||
                it.nfcTagId.equals(clean, true) ||
                it.admissionNumber.equals(clean, true)
        }
        val matchedEquip = equipment.firstOrNull {
            it.opaqueQrToken.equals(clean, true) ||
                it.nfcTagId.equals(clean, true) ||
                it.itemCode.equals(clean, true)
        }
        when {
            matchedPrefect != null -> {
                onRecordAttendance(matchedPrefect.id, matchedPrefect.fullName, "PREFECT", attendanceMode, method, attendanceStatus)
            }
            matchedStudent != null -> {
                onRecordAttendance(matchedStudent.id, matchedStudent.fullName, "STUDENT", attendanceMode, method, attendanceStatus)
            }
            matchedEquip != null -> {
                onNotify("Equipment verified: ${matchedEquip.name} (${matchedEquip.condition})")
            }
            else -> {
                onNotify("Tag/Token '$clean' not linked yet. Select a Prefect below to bind this NFC UID.")
            }
        }
    }

    LaunchedEffect(Unit) {
        NfcManager.lastScan.collect { result ->
            lastScanResult = result
            val key = result.payloadText.ifBlank { result.uidHex }
            matchAndProcess(key, "NFC")
        }
    }

    LaunchedEffect(Unit) {
        NfcManager.writeStatus.collect { res ->
            onNotify(
                res.fold(
                    onSuccess = { "NFC card programmed securely with $it" },
                    onFailure = { "NFC write failed: ${it.localizedMessage}" }
                )
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // NFC Hardware Status Header
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldPrimary)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(AntiqueGold.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Nfc, contentDescription = "NFC", tint = AntiqueGold, modifier = Modifier.size(24.dp))
                            }
                            Column {
                                Text(
                                    tr(language, "NFC & QR Smart Terminal", "NFC සහ QR ස්මාර්ට් පද්ධතිය"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    when (nfcStatus) {
                                        NfcHardwareStatus.SUPPORTED_ENABLED -> tr(language, "NFC Ready — Tap student/prefect card", "NFC සූදානම් — කාඩ්පත දුරකථනයට ළං කරන්න")
                                        NfcHardwareStatus.SUPPORTED_DISABLED -> tr(language, "NFC is turned off in Settings", "NFC සැකසුම් වල අක්‍රිය කර ඇත")
                                        NfcHardwareStatus.NOT_SUPPORTED -> tr(language, "No NFC hardware — Use QR / Manual ID", "NFC නොමැත — QR හෝ Admission No භාවිතා කරන්න")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    if (pendingWriteToken != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = AntiqueGold,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tr(language, "WRITE MODE ACTIVE", "ලිවීමේ ප්‍රකාරය සක්‍රීයයි"), style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                                    Text(tr(language, "Hold blank NFC card to write token:\n$pendingWriteToken", "හිස් NFC කාඩ්පතක් ළං කරන්න:\n$pendingWriteToken"), style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary)
                                }
                                OutlinedButton(onClick = { NfcManager.cancelWrite() }) {
                                    Text(tr(language, "Cancel", "අවලංගු"), color = EmeraldPrimary)
                                }
                            }
                        }
                    }

                    if (nfcStatus == NfcHardwareStatus.SUPPORTED_DISABLED) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { NfcManager.openNfcSettings(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = EmeraldPrimary)
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(language, "Enable NFC Settings", "NFC සක්‍රිය කරන්න"))
                        }
                    }

                    if (lastScanResult != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(tr(language, "Last NFC Tap:", "අවසන් NFC ස්කෑනය:"), style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
                                Text(
                                    text = "UID: ${lastScanResult!!.uidHex.ifBlank { "N/A" }} | Data: ${lastScanResult!!.payloadText.ifBlank { "(UID only)" }}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // Attendance Mode & Status Selectors
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr(language, "Check-In Session Mode", "පැමිණීමේ වර්ගය"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("PREFECT", "DAILY", "DUTY", "MEETING", "EVENT").forEach { mode ->
                            FilterChip(
                                selected = attendanceMode == mode,
                                onClick = { attendanceMode = mode },
                                label = { Text(mode, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("PRESENT", "LATE", "EXCUSED").forEach { st ->
                            FilterChip(
                                selected = attendanceStatus == st,
                                onClick = { attendanceStatus = st },
                                label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = manualTokenInput,
                        onValueChange = { manualTokenInput = it },
                        label = { Text(tr(language, "Admission No / QR Token / NFC UID", "ඇතුළත් අංකය / QR ටෝකනය / NFC UID")) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_token_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { matchAndProcess(manualTokenInput, "QR") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("verify_qr_token_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(language, "Verify & Check In", "සනාථ කරන්න"))
                        }
                        OutlinedButton(
                            onClick = {
                                if (!hasCameraPerm) cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                else onNotify("Camera permission active. Use QR token entry or NFC tap.")
                            }
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = "Camera", modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = if (isOnline) tr(language, "Online: Duplicate scans blocked by deterministic server ID.", "සබැඳි: ද්විත්ව පැමිණීම් ස්වයංක්‍රීයව වළක්වයි.")
                        else tr(language, "Offline: Scans are safely saved to local Room sync queue.", "නොබැඳි: ස්කෑන් Room දේශීය ගබඩාවේ සුරැකේ."),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOnline) StatusSuccess else StatusWarning
                    )
                }
            }
        }

        // Offline Pending Queue Card
        if (offlineQueue.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    title = tr(language, "Offline Sync Queue (${offlineQueue.size})", "නොබැඳි පෝලිම (${offlineQueue.size})"),
                    actionLabel = tr(language, "Sync Now", "දැන් සමමුහුර්ත"),
                    onAction = onSyncNow
                )
            }
            items(offlineQueue, key = { it.dedupKey }) { op ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = StatusWarning.copy(alpha = 0.1f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${op.targetName} (${op.method})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${op.mode} • ${op.status} • ${op.timeLabel}", style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Filled.CloudUpload, contentDescription = "Queued", tint = StatusWarning)
                    }
                }
            }
        }

        // Sample Opaque Digital ID Badge for first registered prefect (for instant NFC writing!)
        if (prefects.isNotEmpty()) {
            val first = prefects.first()
            item {
                SectionHeaderRow(title = tr(language, "Quick Badge & NFC Writer", "ඉක්මන් හැඳුනුම්පත සහ NFC ලේඛකය"))
                Spacer(modifier = Modifier.height(6.dp))
                OpaqueIdentityBadgeCard(
                    name = first.fullName,
                    subtitle = if (language == AppLanguage.SI) first.positionSi else first.positionEn,
                    admissionOrCode = first.admissionNumber,
                    opaqueToken = first.opaqueQrToken,
                    nfcTagId = first.nfcTagId,
                    onQueueWriteNfc = {
                        NfcManager.queueWriteToken(first.opaqueQrToken)
                        onNotify("Hold an NDEF writable NFC tag near the device to write ${first.fullName}'s token.")
                    }
                )
            }
            if (lastScanResult != null && lastScanResult!!.uidHex.isNotBlank()) {
                item {
                    OutlinedButton(
                        onClick = { onBindNfcToPrefect(first.id, lastScanResult!!.uidHex) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr(language, "Bind Last NFC UID (${lastScanResult!!.uidHex}) to ${first.fullName}", "අවසන් NFC UID (${lastScanResult!!.uidHex}) ${first.fullName} වෙත සම්බන්ධ කරන්න"))
                    }
                }
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(
                        tr(
                            language,
                            "Register a Prefect or Student first to generate their opaque QR badge and write NFC cards.",
                            "QR හැඳුනුම්පත් සහ NFC කාඩ්පත් නිර්මාණය කිරීමට පළමුව ශිෂ්‍ය නායකයෙකු හෝ සිසුවෙකු ලියාපදිංචි කරන්න."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}
