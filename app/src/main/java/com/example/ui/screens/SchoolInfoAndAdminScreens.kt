package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AiFeedback
import com.example.data.model.AiServiceRequest
import com.example.data.model.SchoolInfoItem
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.i18n.AppCopy
import com.example.i18n.AppLanguage
import com.example.i18n.SCHOOL_INFO_CATEGORIES
import com.example.i18n.tr
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.LoadingPanel
import com.example.ui.components.StatusPill
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.DataState

/**
 * Dedicated School Information Box feeding KC Smart AI with bilingual school facts & web URLs.
 */
@Composable
fun SchoolInfoBoxScreen(
    language: AppLanguage,
    state: DataState<List<SchoolInfoItem>>,
    isAdmin: Boolean,
    currentUid: String,
    onAddInfo: (
        category: String,
        titleEn: String,
        titleSi: String,
        contentEn: String,
        contentSi: String,
        referenceUrl: String,
        markVerified: Boolean
    ) -> Unit,
    onVerify: (infoId: String, verify: Boolean) -> Unit,
    onDelete: (infoId: String) -> Unit,
    onOpenAi: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Emerald Info Banner
            Surface(
                color = EmeraldPrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.School, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(22.dp))
                            Text(
                                tr(language, "School Info Box (AI Source)", "පාසල් තොරතුරු කොටුව (AI මූලාශ්‍රය)"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Surface(
                            onClick = onOpenAi,
                            shape = RoundedCornerShape(50),
                            color = AntiqueGold
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(14.dp))
                                Text(
                                    tr(language, "Ask AI", "AI වෙතින් අසන්න"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Text(
                        tr(
                            language,
                            "Add official details about ${AppCopy.SCHOOL_NAME_EN} (history, staff, rules, achievements, official web/contact links such as gpdes1986). KC Smart AI uses these details first when answering.",
                            "${AppCopy.SCHOOL_NAME_SI} පිළිබඳ නිල තොරතුරු (ඉතිහාසය, ගුරු මණ්ඩලය, නීති රීති, ජයග්‍රහණ, gpdes1986 වැනි වෙබ් සබැඳි) මෙහි එක් කරන්න. KC Smart AI පිළිතුරු සඳහා මුලින්ම භාවිතා කරන්නේ මෙම තොරතුරුයි."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            // Category Filter Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == "ALL",
                    onClick = { selectedCategory = "ALL" },
                    label = { Text(tr(language, "All", "සියල්ල"), style = MaterialTheme.typography.labelSmall) }
                )
                SCHOOL_INFO_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat.key,
                        onClick = { selectedCategory = cat.key },
                        label = { Text(tr(language, cat.labelEn, cat.labelSi), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            when (state) {
                is DataState.Loading -> LoadingPanel(tr(language, "Loading school info...", "පාසල් තොරතුරු ලබා ගනිමින්..."))
                is DataState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                is DataState.Success -> {
                    val filtered = if (selectedCategory == "ALL") state.data
                    else state.data.filter { it.category == selectedCategory }

                    if (filtered.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            EmptyModuleState(
                                icon = Icons.Filled.Info,
                                title = tr(language, "No School Info Added Yet", "තවමත් පාසල් තොරතුරු එක් කර නොමැත"),
                                message = tr(
                                    language,
                                    "Tap '+' to add verified details in Sinhala and/or English. Saved entries immediately power KC Smart AI answers.",
                                    "සිංහල හෝ ඉංග්‍රීසියෙන් නිල පාසල් තොරතුරු එක් කිරීමට '+' ඔබන්න. එය KC Smart AI පිළිතුරු සඳහා සෘජුවම භාවිතා වේ."
                                ),
                                actionLabel = tr(language, "Add First Info", "පළමු තොරතුර එක් කරන්න"),
                                onAction = { showAddDialog = true }
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id }) { item ->
                                val isVerified = item.verificationStatus == "VERIFIED"
                                val catObj = SCHOOL_INFO_CATEGORIES.firstOrNull { it.key == item.category }
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, if (isVerified) StatusSuccess.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusPill(
                                                label = catObj?.let { tr(language, it.labelEn, it.labelSi) } ?: item.category,
                                                color = StatusInfo
                                            )
                                            StatusPill(
                                                label = if (isVerified) tr(language, "Verified", "තහවුරු කළ")
                                                else tr(language, "Pending Verify", "තහවුරු කළ යුතු"),
                                                color = if (isVerified) StatusSuccess else StatusWarning
                                            )
                                        }
                                        val primaryTitle = if (language == AppLanguage.SI && item.titleSi.isNotBlank()) item.titleSi else item.titleEn
                                        val secondaryTitle = if (language == AppLanguage.SI && item.titleSi.isNotBlank() && item.titleEn != item.titleSi) item.titleEn
                                        else if (language == AppLanguage.EN && item.titleSi.isNotBlank() && item.titleSi != item.titleEn) item.titleSi else ""
                                        Text(primaryTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (secondaryTitle.isNotBlank()) {
                                            Text(secondaryTitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        }
                                        val primaryBody = if (language == AppLanguage.SI && item.contentSi.isNotBlank()) item.contentSi else item.contentEn
                                        Text(primaryBody, style = MaterialTheme.typography.bodySmall)
                                        if (language == AppLanguage.EN && item.contentSi.isNotBlank() && item.contentSi != item.contentEn) {
                                            Text(item.contentSi, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (item.referenceUrl.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Filled.Link, contentDescription = null, tint = StatusInfo, modifier = Modifier.size(14.dp))
                                                Text(item.referenceUrl, style = MaterialTheme.typography.labelSmall, color = StatusInfo)
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (isAdmin) {
                                                TextButton(onClick = { onVerify(item.id, !isVerified) }) {
                                                    Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        if (isVerified) tr(language, "Unverify", "අවලංගු කරන්න")
                                                        else tr(language, "Verify", "තහවුරු කරන්න"),
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            }
                                            if (isAdmin || item.authorUid == currentUid) {
                                                IconButton(onClick = { onDelete(item.id) }) {
                                                    Icon(
                                                        Icons.Filled.Delete,
                                                        contentDescription = tr(language, "Delete", "මකන්න"),
                                                        tint = StatusError,
                                                        modifier = Modifier.size(18.dp)
                                                    )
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

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = EmeraldPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_school_info_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = tr(language, "Add School Info", "පාසල් තොරතුරු එක් කරන්න"))
        }
    }

    if (showAddDialog) {
        var category by remember { mutableStateOf(SCHOOL_INFO_CATEGORIES.first().key) }
        var titleSi by remember { mutableStateOf("") }
        var titleEn by remember { mutableStateOf("") }
        var contentSi by remember { mutableStateOf("") }
        var contentEn by remember { mutableStateOf("") }
        var refUrl by remember { mutableStateOf("") }
        var markVerified by remember { mutableStateOf(isAdmin) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(tr(language, "Add School Information", "පාසල් තොරතුරු එක් කරන්න")) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Text(
                            tr(language, "Category / වර්ගය", "වර්ගය / Category"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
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
                    }
                    item {
                        OutlinedTextField(
                            value = titleSi,
                            onValueChange = { titleSi = it },
                            label = { Text(tr(language, "Title (Sinhala)", "මාතෘකාව (සිංහල)")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("school_info_title_si")
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = titleEn,
                            onValueChange = { titleEn = it },
                            label = { Text(tr(language, "Title (English)", "මාතෘකාව (ඉංග්‍රීසි)")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("school_info_title_en")
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = contentSi,
                            onValueChange = { contentSi = it },
                            label = { Text(tr(language, "Details (Sinhala)", "විස්තරය (සිංහල)")) },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("school_info_content_si")
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = contentEn,
                            onValueChange = { contentEn = it },
                            label = { Text(tr(language, "Details (English)", "විස්තරය (ඉංග්‍රීසි)")) },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("school_info_content_en")
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = refUrl,
                            onValueChange = { refUrl = it },
                            label = { Text(tr(language, "Reference Web URL (Optional)", "වෙබ් සබැඳිය / Reference URL (අවශ්‍ය නම්)")) },
                            placeholder = { Text("https://...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (isAdmin) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = markVerified, onCheckedChange = { markVerified = it })
                                Text(
                                    tr(language, "Mark as Verified School Record", "තහවුරු කළ නිල පාසල් තොරතුරක් ලෙස සලකුණු කරන්න"),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddInfo(category, titleEn, titleSi, contentEn, contentSi, refUrl, markVerified)
                        showAddDialog = false
                    },
                    modifier = Modifier.testTag("school_info_save_button")
                ) {
                    Text(tr(language, "Save for AI", "AI සඳහා සුරකින්න"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(tr(language, "Cancel", "අවලංගු කරන්න"))
                }
            }
        )
    }
}

/**
 * Super Admin / Authorized Admin User & Role Management Screen.
 */
@Composable
fun UserRoleManagementScreen(
    language: AppLanguage,
    state: DataState<List<UserProfile>>,
    isAdmin: Boolean,
    onUpdateRole: (uid: String, name: String, email: String, role: UserRole, verified: Boolean) -> Unit
) {
    var editingUser by remember { mutableStateOf<UserProfile?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = EmeraldPrimary, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.ManageAccounts, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(22.dp))
                    Text(
                        tr(language, "Users & Role Management", "පරිශීලක සහ තනතුරු කළමනාකරණය"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Text(
                    tr(
                        language,
                        "Support 3–4 authorized Administrators. Head Prefect does NOT automatically receive Admin privileges.",
                        "බලයලත් පරිපාලකවරුන් 3–4 දෙනෙකු කළමනාකරණය කළ හැක. ප්‍රධාන ශිෂ්‍ය නායකට ස්වයංක්‍රීයව පරිපාලක අවසර නොලැබේ."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = AntiqueGold
                )
            }
        }

        when (state) {
            is DataState.Loading -> LoadingPanel(tr(language, "Loading accounts...", "ගිණුම් ලබා ගනිමින්..."))
            is DataState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            is DataState.Success -> {
                val users = state.data
                val adminCount = users.count { it.parsedRole.isAdminRole }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    tr(language, "Authorized Admins: $adminCount (Recommended: 3–4)", "බලයලත් පරිපාලකවරුන්: $adminCount (නිර්දේශය: 3–4)"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusPill(
                                    label = if (isAdmin) tr(language, "Admin View", "පරිපාලක") else tr(language, "Own Profile", "මගේ ගිණුම"),
                                    color = if (isAdmin) StatusSuccess else StatusInfo
                                )
                            }
                        }
                    }

                    if (users.isEmpty()) {
                        item {
                            EmptyModuleState(
                                icon = Icons.Filled.AdminPanelSettings,
                                title = tr(language, "No user accounts found", "පරිශීලක ගිණුම් හමු නොවීය"),
                                message = tr(language, "Accounts appear here after signing in with Google.", "Google හරහා පිවිසීමෙන් පසු ගිණුම් මෙහි දිස්වේ.")
                            )
                        }
                    } else {
                        items(users, key = { it.id }) { user ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (user.parsedRole.isAdminRole) AntiqueGold.copy(alpha = 0.22f)
                                                else MaterialTheme.colorScheme.primaryContainer
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (user.parsedRole.isAdminRole) Icons.Filled.Security else Icons.Filled.ManageAccounts,
                                            contentDescription = null,
                                            tint = if (user.parsedRole.isAdminRole) AntiqueGold else EmeraldPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(user.displayName.ifBlank { user.email }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (user.email.isNotBlank()) {
                                            Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(tr(language, user.parsedRole.labelEn, user.parsedRole.labelSi), if (user.parsedRole.isAdminRole) AntiqueGold else StatusInfo)
                                            StatusPill(
                                                if (user.verified) tr(language, "Verified", "තහවුරුයි") else tr(language, "Pending", "පොරොත්තු"),
                                                if (user.verified) StatusSuccess else StatusWarning
                                            )
                                        }
                                    }
                                    if (isAdmin) {
                                        OutlinedButton(onClick = { editingUser = user }) {
                                            Text(tr(language, "Role", "තනතුර"), style = MaterialTheme.typography.labelSmall)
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

    editingUser?.let { target ->
        var selectedRole by remember(target.id) { mutableStateOf(target.parsedRole) }
        var verified by remember(target.id) { mutableStateOf(target.verified) }
        AlertDialog(
            onDismissRequest = { editingUser = null },
            title = { Text(tr(language, "Update Role — ${target.displayName}", "තනතුර වෙනස් කරන්න — ${target.displayName}")) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        Text(
                            tr(
                                language,
                                "Reminder: Head Prefect does not get Admin access unless explicitly assigned Administrator/Super Admin.",
                                "සිහිකැඳවීම: ප්‍රධාන ශිෂ්‍ය නායකට පරිපාලක බලතල වෙනම ලබා නොදෙන්නේ නම් පරිපාලක අවසර නොලැබේ."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusWarning
                        )
                    }
                    items(UserRole.entries.toList()) { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = { selectedRole = role },
                            label = { Text("${role.labelEn} / ${role.labelSi}", style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = verified, onCheckedChange = { verified = it })
                            Text(tr(language, "Account Verified / Active", "ගිණුම තහවුරු කර සක්‍රීය කරන්න"), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateRole(target.id, target.displayName, target.email, selectedRole, verified)
                    editingUser = null
                }) { Text(tr(language, "Save Role", "සුරකින්න")) }
            },
            dismissButton = {
                TextButton(onClick = { editingUser = null }) { Text(tr(language, "Cancel", "අවලංගු කරන්න")) }
            }
        )
    }
}

/**
 * AI Admin Dashboard & Teacher AI Service Request Centre.
 */
@Composable
fun AiAdminDashboardScreen(
    language: AppLanguage,
    requestsState: DataState<List<AiServiceRequest>>,
    feedbackState: DataState<List<AiFeedback>>,
    schoolInfoCount: Int,
    defaultRequesterName: String,
    isAdmin: Boolean,
    onSubmitRequest: (requesterName: String, serviceName: String, description: String) -> Unit,
    onReviewRequest: (reqId: String, approve: Boolean, activate: Boolean) -> Unit
) {
    var showRequestDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldPrimary)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(22.dp))
                            Text(
                                tr(language, "KC Smart AI Admin Dashboard", "KC Smart AI පාලන පුවරුව"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Text(
                            tr(
                                language,
                                "Model: Gemini via Firebase AI Logic (Free tier App Check). School Info records powering AI: $schoolInfoCount",
                                "මාදිලිය: Firebase AI Logic (App Check ආරක්ෂාව). AI සඳහා සුරැකි පාසල් තොරතුරු: $schoolInfoCount"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = AntiqueGold
                        )
                    }
                }
            }

            // Section 1: Teacher / User AI Service Requests
            item {
                Text(
                    tr(language, "AI Service Requests", "AI සේවා ඉල්ලීම්"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            when (requestsState) {
                is DataState.Loading -> item { LoadingPanel(tr(language, "Loading requests...", "ඉල්ලීම් ලබා ගනිමින්...")) }
                is DataState.Error -> item { Text(requestsState.message, color = MaterialTheme.colorScheme.error) }
                is DataState.Success -> {
                    if (requestsState.data.isEmpty()) {
                        item {
                            EmptyModuleState(
                                icon = Icons.Filled.CheckCircle,
                                title = tr(language, "No AI Service Requests", "AI සේවා ඉල්ලීම් නොමැත"),
                                message = tr(
                                    language,
                                    "Teachers can request new AI helpers (e.g., exam schedules, house reports). Admins approve and activate safely.",
                                    "ගුරුවරුන්ට නව AI සේවාවන් ඉල්ලා සිටිය හැක. පරිපාලකයන් අනුමත කර සක්‍රීය කරයි."
                                )
                            )
                        }
                    } else {
                        items(requestsState.data, key = { it.id }) { req ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(req.serviceName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        StatusPill(
                                            "${req.approvalStatus} / ${req.activationStatus}",
                                            when {
                                                req.activationStatus == "ACTIVE" -> StatusSuccess
                                                req.approvalStatus == "REJECTED" -> StatusError
                                                else -> StatusWarning
                                            }
                                        )
                                    }
                                    Text(tr(language, "By: ${req.requesterName}", "ඉල්ලීම: ${req.requesterName}"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(req.description, style = MaterialTheme.typography.bodySmall)
                                    if (isAdmin) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onReviewRequest(req.id, true, req.activationStatus != "ACTIVE") },
                                                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess)
                                            ) {
                                                Text(
                                                    if (req.activationStatus == "ACTIVE") tr(language, "Disable", "අක්‍රීය කරන්න")
                                                    else tr(language, "Approve & Activate", "අනුමත කර සක්‍රීය කරන්න"),
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                            OutlinedButton(onClick = { onReviewRequest(req.id, false, false) }) {
                                                Text(tr(language, "Reject", "ප්‍රතික්ෂේප කරන්න"), style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 2: Reported Incorrect AI Answers
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    tr(language, "Reported AI Answers", "වාර්තා කළ වැරදි AI පිළිතුරු"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            when (feedbackState) {
                is DataState.Loading -> item { LoadingPanel(tr(language, "Loading reports...", "වාර්තා ලබා ගනිමින්...")) }
                is DataState.Error -> item { Text(feedbackState.message, color = MaterialTheme.colorScheme.error) }
                is DataState.Success -> {
                    if (feedbackState.data.isEmpty()) {
                        item {
                            EmptyModuleState(
                                icon = Icons.Filled.Flag,
                                title = tr(language, "No Reports Yet", "තවමත් වාර්තා නොමැත"),
                                message = tr(
                                    language,
                                    "Users can flag any questionable AI answer directly inside KC Smart AI chat for review.",
                                    "KC Smart AI සංවාදයේදී සැකසහිත පිළිතුරු පරිපාලක සමාලෝචනයට වාර්තා කළ හැක."
                                )
                            )
                        }
                    } else {
                        items(feedbackState.data, key = { it.id }) { fb ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        StatusPill(fb.sourceCategory, StatusWarning)
                                        StatusPill(fb.reviewStatus, StatusInfo)
                                    }
                                    Text(fb.issueNote, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(fb.aiAnswerSnippet, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4)
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showRequestDialog = true },
            containerColor = EmeraldPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_ai_service_request_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = tr(language, "Request AI Service", "AI සේවාවක් ඉල්ලන්න"))
        }
    }

    if (showRequestDialog) {
        var reqName by remember { mutableStateOf(defaultRequesterName) }
        var serviceName by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRequestDialog = false },
            title = { Text(tr(language, "Request New AI Service", "නව AI සේවාවක් ඉල්ලන්න")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reqName,
                        onValueChange = { reqName = it },
                        label = { Text(tr(language, "Your Name / ඔබේ නම", "ඔබේ නම / Your Name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = serviceName,
                        onValueChange = { serviceName = it },
                        label = { Text(tr(language, "Service Name / සේවාවේ නම", "සේවාවේ නම / Service Name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(tr(language, "Purpose & Details / අරමුණ සහ විස්තර", "අරමුණ සහ විස්තර")) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitRequest(reqName, serviceName, description)
                    showRequestDialog = false
                }) { Text(tr(language, "Submit Request", "ඉල්ලීම යවන්න")) }
            },
            dismissButton = {
                TextButton(onClick = { showRequestDialog = false }) { Text(tr(language, "Cancel", "අවලංගු කරන්න")) }
            }
        )
    }
}
