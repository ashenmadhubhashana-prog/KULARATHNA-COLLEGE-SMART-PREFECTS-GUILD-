package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.KnowledgeEntry
import com.example.data.model.SchoolInfoItem
import com.example.data.repository.AiAssistantViewModel
import com.example.data.repository.AiChatMessage
import com.example.data.repository.AiUiState
import com.example.i18n.AppLanguage
import com.example.i18n.SCHOOL_INFO_CATEGORIES
import com.example.i18n.tr
import com.example.ui.components.StatusPill
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusGeneralBg
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusUnverifiedBg
import com.example.ui.theme.StatusVerifiedBg
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.DataState
import java.util.Locale

@Composable
fun KcSmartAiScreen(
    language: AppLanguage,
    aiViewModel: AiAssistantViewModel,
    schoolInfoState: DataState<List<SchoolInfoItem>>,
    knowledgeBaseState: DataState<List<KnowledgeEntry>>,
    isAdmin: Boolean,
    onAddKnowledge: (title: String, content: String, status: String) -> Unit,
    onAddQuickSchoolInfo: (
        category: String,
        titleEn: String,
        titleSi: String,
        contentEn: String,
        contentSi: String,
        referenceUrl: String,
        markVerified: Boolean
    ) -> Unit,
    onOpenSchoolInfo: () -> Unit,
    onOpenAiAdmin: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val messages by aiViewModel.messages.collectAsStateWithLifecycle()
    val uiState by aiViewModel.uiState.collectAsStateWithLifecycle()
    val proposalStatus by aiViewModel.proposalStatus.collectAsStateWithLifecycle()

    val schoolInfoList = (schoolInfoState as? DataState.Success)?.data.orEmpty()
    val kbList = (knowledgeBaseState as? DataState.Success)?.data.orEmpty()

    var inputText by remember { mutableStateOf("") }
    var includeGeneralMode by remember { mutableStateOf(true) }
    var showKbDialog by remember { mutableStateOf(false) }
    var showQuickInfoDialog by remember { mutableStateOf(false) }
    var reportingMessage by remember { mutableStateOf<AiChatMessage?>(null) }

    // On-device TextToSpeech for accessibility / voice replies
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        val instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = if (language == AppLanguage.SI) Locale.forLanguageTag("si-LK") else Locale.US
            }
        }
        tts = instance
        onDispose {
            instance.stop()
            instance.shutdown()
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val matches = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) inputText = spoken
        }
    }

    LaunchedEffect(proposalStatus) {
        if (proposalStatus != null) {
            onNotify(proposalStatus!!)
            aiViewModel.clearProposalStatus()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Advisory Safety Banner
        Surface(
            color = EmeraldPrimary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(20.dp))
                        Text(
                            tr(language, "KC SMART AI", "KC SMART AI සහායක"),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = { showKbDialog = true },
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Add, contentDescription = tr(language, "Add Knowledge", "දැනුම එක් කරන්න"), tint = AntiqueGold, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${tr(language, "KB", "දැනුම")} (${kbList.size})", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                        Surface(
                            onClick = onOpenAiAdmin,
                            shape = RoundedCornerShape(50),
                            color = AntiqueGold
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = tr(language, "AI Admin", "AI පාලනය"), tint = EmeraldDeep, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(tr(language, "Admin", "පාලනය"), style = MaterialTheme.typography.labelSmall, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    tr(
                        language,
                        "ADVISORY ONLY — AI never approves leave, awards merits, or changes roles without human Admin approval.",
                        "උපදේශන සඳහා පමණි — පරිපාලක අනුමැතියකින් තොරව AI කිසිදු වෙනසක් සිදු නොකරයි."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = AntiqueGold
                )
            }
        }

        // Dedicated School Information Box Shortcut Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.School, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(22.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        tr(
                            language,
                            "School Info Box (${schoolInfoList.size} items)",
                            "පාසල් තොරතුරු කොටුව (තොරතුරු ${schoolInfoList.size}ක්)"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldDeep
                    )
                    Text(
                        tr(
                            language,
                            "Add school facts & web URLs (e.g. gpdes1986) for AI answers.",
                            "AI පිළිතුරු සඳහා පාසල් තොරතුරු හා වෙබ් සබැඳි මෙහි එක් කරන්න."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = { showQuickInfoDialog = true },
                    modifier = Modifier.testTag("quick_add_school_info_button")
                ) {
                    Text(tr(language, "+ Add", "+ දමන්න"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenSchoolInfo,
                    modifier = Modifier.testTag("open_school_info_box_button")
                ) {
                    Text(tr(language, "Open", "විවෘත"), style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Source Mode & Legend Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = includeGeneralMode,
                onClick = { includeGeneralMode = !includeGeneralMode },
                leadingIcon = { Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = {
                    Text(
                        if (includeGeneralMode) tr(language, "School + General", "පාසල් + සාමාන්‍ය")
                        else tr(language, "School Data Only", "පාසල් දත්ත පමණි"),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            )
            StatusPill(tr(language, "Verified", "සනාථ කළ"), StatusSuccess)
            StatusPill(tr(language, "General AI", "සාමාන්‍ය"), StatusInfo)
            StatusPill(tr(language, "Verify", "තහවුරු කරන්න"), StatusWarning)
        }

        // Conversation Feed
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                tr(language, "Ask KC Smart AI in Sinhala or English", "සිංහල හෝ ඉංග්‍රීසියෙන් KC Smart AI වෙතින් විමසන්න"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            val suggestions = listOf(
                                tr(language, "Summarize saved information about Kularathna College", "කුලරත්න විද්‍යාලය ගැන සුරැකි තොරතුරු සාරාංශ කරන්න"),
                                tr(language, "Draft a morning gate duty roster reminder", "උදෑසන ගේට්ටු රාජකාරි සිහිකැඳවීමක් සකසන්න"),
                                tr(language, "Prepare a prefect leadership meeting agenda", "ශිෂ්‍ය නායක රැස්වීම් න්‍යාය පත්‍රයක් සාදන්න")
                            )
                            suggestions.forEach { suggestion ->
                                OutlinedButton(
                                    onClick = {
                                        aiViewModel.sendPrompt(
                                            suggestion,
                                            schoolInfoList,
                                            kbList,
                                            language == AppLanguage.SI,
                                            includeGeneralMode
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(suggestion, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                if (msg.fromUser) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Surface(
                            color = EmeraldPrimary,
                            shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                            modifier = Modifier.padding(start = 48.dp)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    val (badgeBg, badgeColor, badgeLabel) = when (msg.sourceCategory) {
                        "VERIFIED" -> Triple(StatusVerifiedBg, StatusSuccess, tr(language, "VERIFIED SCHOOL INFO", "සනාථ කළ පාසල් තොරතුරු"))
                        "UNVERIFIED" -> Triple(StatusUnverifiedBg, StatusWarning, tr(language, "UNVERIFIED — CHECK POLICY", "තහවුරු කළ යුතු තොරතුරු"))
                        else -> Triple(StatusGeneralBg, StatusInfo, tr(language, "GENERAL AI KNOWLEDGE", "සාමාන්‍ය AI දැනුම"))
                    }
                    Card(
                        modifier = Modifier.padding(end = 24.dp),
                        shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Box(
                                modifier = Modifier
                                    .background(badgeBg, RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(badgeLabel, style = MaterialTheme.typography.labelSmall, color = badgeColor, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                            if (!msg.isStreaming) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = {
                                        tts?.speak(msg.text, TextToSpeech.QUEUE_FLUSH, null, msg.id)
                                    }) {
                                        Icon(
                                            Icons.Filled.VolumeUp,
                                            contentDescription = tr(language, "Read aloud", "හඬින් කියවන්න"),
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { reportingMessage = msg }) {
                                        Icon(
                                            Icons.Filled.Flag,
                                            contentDescription = tr(language, "Report incorrect answer", "වැරදි පිළිතුර වාර්තා කරන්න"),
                                            tint = StatusError,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    OutlinedButton(onClick = { aiViewModel.proposeForAdminApproval(msg.text) }) {
                                        Icon(Icons.Filled.Approval, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(tr(language, "Send to Approval", "අනුමැතියට යවන්න"), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (uiState is AiUiState.Loading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(tr(language, "KC Smart AI is thinking...", "KC Smart AI සිතමින් පවතී..."), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (uiState is AiUiState.Error) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text((uiState as AiUiState.Error).message, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { aiViewModel.clearError() }) {
                                Text(tr(language, "Dismiss", "ඉවත් කරන්න"))
                            }
                        }
                    }
                }
            }
        }

        // Bottom Input Bar
        Surface(
            tonalElevation = 4.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        try {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (language == AppLanguage.SI) "si-LK" else "en-US")
                            }
                            voiceLauncher.launch(intent)
                        } catch (_: Exception) {
                            onNotify(tr(language, "Voice input unavailable on this device.", "මෙම උපාංගයේ හඬ ආදානය නොමැත."))
                        }
                    }
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = tr(language, "Voice Input", "හඬ ආදානය"), tint = EmeraldPrimary)
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(tr(language, "Ask KCSPB AI...", "KCSPB AI වෙතින් විමසන්න...")) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input")
                )
                IconButton(
                    onClick = {
                        val q = inputText
                        inputText = ""
                        aiViewModel.sendPrompt(q, schoolInfoList, kbList, language == AppLanguage.SI, includeGeneralMode)
                    },
                    modifier = Modifier.testTag("ai_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = tr(language, "Send", "යවන්න"), tint = EmeraldPrimary)
                }
            }
        }
    }

    if (showQuickInfoDialog) {
        var category by remember { mutableStateOf(SCHOOL_INFO_CATEGORIES.first().key) }
        var title by remember { mutableStateOf("") }
        var details by remember { mutableStateOf("") }
        var refUrl by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showQuickInfoDialog = false },
            title = { Text(tr(language, "Quick Add School Info", "ඉක්මන් පාසල් තොරතුරු එක් කරන්න")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SCHOOL_INFO_CATEGORIES.forEach { cat ->
                            FilterChip(
                                selected = category == cat.key,
                                onClick = { category = cat.key },
                                label = { Text(tr(language, cat.labelEn, cat.labelSi), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(tr(language, "Title (Sinhala or English)", "මාතෘකාව (සිංහල හෝ ඉංග්‍රීසි)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text(tr(language, "School Fact / Information", "පාසල පිළිබඳ විස්තරය")) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = refUrl,
                        onValueChange = { refUrl = it },
                        label = { Text(tr(language, "Web URL (Optional)", "වෙබ් සබැඳිය (අවශ්‍ය නම්)")) },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val isSi = language == AppLanguage.SI
                    onAddQuickSchoolInfo(
                        category,
                        if (isSi) "" else title,
                        if (isSi) title else "",
                        if (isSi) "" else details,
                        if (isSi) details else "",
                        refUrl,
                        isAdmin
                    )
                    showQuickInfoDialog = false
                }) { Text(tr(language, "Save for AI", "AI සඳහා සුරකින්න")) }
            },
            dismissButton = {
                TextButton(onClick = { showQuickInfoDialog = false }) { Text(tr(language, "Cancel", "අවලංගු කරන්න")) }
            }
        )
    }

    if (showKbDialog) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var status by remember { mutableStateOf(if (isAdmin) "VERIFIED" else "UNVERIFIED") }
        AlertDialog(
            onDismissRequest = { showKbDialog = false },
            title = { Text(tr(language, "Add Policy Knowledge", "ප්‍රතිපත්ති දැනුම එක් කරන්න")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(tr(language, "Title", "මාතෘකාව")) })
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text(tr(language, "Policy / Fact Details", "විස්තරය")) }, minLines = 3)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("VERIFIED", "GENERAL", "UNVERIFIED").forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                enabled = st != "VERIFIED" || isAdmin,
                                label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddKnowledge(title, content, status)
                    showKbDialog = false
                }) { Text(tr(language, "Save", "සුරකින්න")) }
            },
            dismissButton = { TextButton(onClick = { showKbDialog = false }) { Text(tr(language, "Cancel", "අවලංගු කරන්න")) } }
        )
    }

    reportingMessage?.let { target ->
        var issueNote by remember(target.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportingMessage = null },
            title = { Text(tr(language, "Report Incorrect AI Answer", "වැරදි AI පිළිතුර වාර්තා කරන්න")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        target.text.take(220),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = issueNote,
                        onValueChange = { issueNote = it },
                        label = { Text(tr(language, "What is wrong or needs checking?", "වැරැද්ද හෝ පරීක්ෂා කළ යුතු කරුණ කුමක්ද?")) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    aiViewModel.reportIncorrectAnswer(target.text, issueNote, target.sourceCategory)
                    reportingMessage = null
                }) { Text(tr(language, "Report", "වාර්තා කරන්න")) }
            },
            dismissButton = {
                TextButton(onClick = { reportingMessage = null }) { Text(tr(language, "Cancel", "අවලංගු කරන්න")) }
            }
        )
    }
}
