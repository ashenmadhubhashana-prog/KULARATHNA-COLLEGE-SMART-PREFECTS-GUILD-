package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.hardware.NfcHardwareStatus
import com.example.hardware.NfcManager
import com.example.i18n.AppCopy
import com.example.i18n.AppLanguage
import com.example.i18n.DEFAULT_PREFECT_POSITIONS
import com.example.i18n.LoginPortal
import com.example.i18n.tr
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.StatusPill
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@Composable
fun PublicAuthPortalScreen(
    language: AppLanguage,
    selectedPortal: LoginPortal,
    onSelectPortal: (LoginPortal) -> Unit,
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val nfcStatus = remember { NfcManager.checkStatus(context) }

    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_school_hero) else null
    val previewMark = if (LocalInspectionMode.current) painterResource(R.drawable.ic_kcspb_mark) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Header Card (Campus architecture + neutral crest placeholder)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                ) {
                    AsyncImage(
                        model = R.drawable.img_school_hero,
                        contentDescription = AppCopy.SCHOOL_NAME_EN,
                        placeholder = previewHero,
                        error = previewHero,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        EmeraldDeep.copy(alpha = 0.55f),
                                        EmeraldDeep.copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AsyncImage(
                                    model = R.drawable.ic_kcspb_mark,
                                    contentDescription = "KCSPB Mark",
                                    placeholder = previewMark,
                                    error = previewMark,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Text(
                                    text = AppCopy.APP_ACRONYM,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AntiqueGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LanguageToggleChip(language = language, onToggle = onToggleLanguage)
                        }

                        Column {
                            Text(
                                text = tr(language, AppCopy.APP_BRAND, AppCopy.APP_BRAND_SI),
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${tr(language, AppCopy.SCHOOL_NAME_EN, AppCopy.SCHOOL_NAME_SI)} • ${tr(language, AppCopy.SCHOOL_LOCATION_EN, AppCopy.SCHOOL_LOCATION_SI)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AntiqueGold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(
                                    label = when (nfcStatus) {
                                        NfcHardwareStatus.SUPPORTED_ENABLED -> tr(language, "NFC Ready", "NFC සූදානම්")
                                        NfcHardwareStatus.SUPPORTED_DISABLED -> tr(language, "NFC Off", "NFC අක්‍රියයි")
                                        NfcHardwareStatus.NOT_SUPPORTED -> tr(language, "QR + Manual", "QR + අතින්")
                                    },
                                    color = if (nfcStatus == NfcHardwareStatus.SUPPORTED_ENABLED) Color(0xFF8EF0C6) else AntiqueGold
                                )
                                StatusPill(
                                    label = tr(language, "Firebase Live Sync", "Firebase සජීවී සමමුහුර්ත"),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Separate Login Portals Selector (User explicitly requested separate portals!)
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = tr(language, "Choose Your Separate Login Portal", "ඔබට අදාළ වෙනම පිවිසුම තෝරන්න"),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tr(
                            language,
                            "Each user group signs in securely with Google via its dedicated portal. Head Prefects do NOT automatically receive Administrator privileges.",
                            "සෑම පරිශීලක කාණ්ඩයක්ම තමන්ට වෙන්වූ පිවිසුම හරහා ආරක්ෂිතව Google ගිණුමෙන් පිවිසේ. ප්‍රධාන ශිෂ්‍ය නායකත්වය මගින් පරිපාලන අවසරය ස්වයංක්‍රීයව නොලැබේ."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    LoginPortal.entries.forEach { portal ->
                        val isSelected = portal == selectedPortal
                        PortalSelectionCard(
                            portal = portal,
                            language = language,
                            isSelected = isSelected,
                            onClick = { onSelectPortal(portal) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }

            // Primary Sign-In Action Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, EmeraldPrimary.copy(alpha = 0.25f))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = tr(
                                language,
                                "Sign in to ${selectedPortal.titleEn}",
                                "${selectedPortal.titleSi} වෙත පිවිසෙන්න"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tr(language, selectedPortal.roleHintEn, selectedPortal.roleHintSi),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (authError != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = authError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                authError = null
                                isLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        authError = msg
                                    },
                                    onAuthCancelled = {
                                        isLoading = false
                                    }
                                )
                            },
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("google_sign_in_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = "Google Sign-In", modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = tr(
                                        language,
                                        "Sign in with Google • ${selectedPortal.titleEn}",
                                        "Google ගිණුමෙන් පිවිසෙන්න • ${selectedPortal.titleSi}"
                                    ),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // Web Portal Login Companion Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.OpenInBrowser, contentDescription = "Web Login", tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Text(
                                text = tr(language, "Web Portal Login Companion", "වෙබ් පිවිසුම් සහායකය (Web Login)"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = tr(
                                language,
                                "The exact same Firebase Authentication & Firestore database (planning-with-ai-d7698) powers both Android and Web login. Administrators can access the same records from laptops/desktops.",
                                "Android සහ Web පිවිසුම් දෙකම එකම Firebase Authentication සහ Firestore දත්ත සමුදාය හරහා ක්‍රියාත්මක වේ. පරිගණක හරහාද එකම ගිණුමෙන් පිවිසිය හැක."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AppCopy.WEB_COMPANION_URL)))
                                } catch (_: Exception) {
                                }
                            },
                            modifier = Modifier.testTag("open_web_portal_button")
                        ) {
                            Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(language, "Open Web Portal Companion", "Web පිවිසුම් පිටුව විවෘත කරන්න"))
                        }
                    }
                }
            }

            // Public Preview: Default Sinhala Prefect Positions & Core Capabilities
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = tr(language, "Prefect Board Structure", "ශිෂ්‍ය නායක මණ්ඩල ව්‍යුහය"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DEFAULT_PREFECT_POSITIONS.forEachIndexed { idx, pos ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${if (language == AppLanguage.SI) pos.positionSi else pos.positionEn}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (language == AppLanguage.SI) pos.positionEn else pos.positionSi,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PublicFeatureMini(
                            icon = Icons.Filled.Nfc,
                            label = tr(language, "NFC Tap ID", "NFC කාඩ්"),
                            color = StatusSuccess,
                            modifier = Modifier.weight(1f)
                        )
                        PublicFeatureMini(
                            icon = Icons.Outlined.QrCodeScanner,
                            label = tr(language, "Secure QR", "ආරක්ෂිත QR"),
                            color = StatusInfo,
                            modifier = Modifier.weight(1f)
                        )
                        PublicFeatureMini(
                            icon = Icons.Outlined.AutoAwesome,
                            label = "KC Smart AI",
                            color = StatusWarning,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PortalSelectionCard(
    portal: LoginPortal,
    language: AppLanguage,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val icon: ImageVector = when (portal) {
        LoginPortal.ADMIN_PORTAL -> Icons.Filled.AdminPanelSettings
        LoginPortal.PREFECT_PORTAL -> Icons.Filled.Security
        LoginPortal.TEACHER_PORTAL -> Icons.Filled.School
        LoginPortal.STUDENT_PORTAL -> Icons.Filled.Badge
        LoginPortal.PARENT_PORTAL -> Icons.Filled.FamilyRestroom
    }
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("portal_card_${portal.id.lowercase()}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = portal.titleEn,
                    tint = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(language, portal.titleEn, portal.titleSi),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr(language, portal.subtitleEn, portal.subtitleSi),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isSelected) {
                StatusPill(label = tr(language, "Selected", "තෝරාගත්"), color = EmeraldPrimary)
            }
        }
    }
}

@Composable
private fun PublicFeatureMini(
    icon: ImageVector,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}
