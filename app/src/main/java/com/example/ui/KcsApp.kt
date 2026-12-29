package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutSafely
import com.example.data.local.AppPreferences
import com.example.data.repository.AiAssistantViewModel
import com.example.data.repository.KcsRepository
import com.example.hardware.NetworkMonitor
import com.example.i18n.AppCopy
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LoginPortal
import com.example.i18n.tr
import com.example.ui.components.ConnectivityBadge
import com.example.ui.components.LanguageToggleChip
import com.example.ui.screens.AiAdminDashboardScreen
import com.example.ui.screens.AllModulesMenuScreen
import com.example.ui.screens.AnnouncementsScreen
import com.example.ui.screens.ApprovalsScreen
import com.example.ui.screens.AttendanceRegisterScreen
import com.example.ui.screens.AuditLogsScreen
import com.example.ui.screens.BackupAndWebScreen
import com.example.ui.screens.CertificatesScreen
import com.example.ui.screens.ComplaintsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DutiesScreen
import com.example.ui.screens.EquipmentScreen
import com.example.ui.screens.EventsCalendarScreen
import com.example.ui.screens.KcsModuleRoute
import com.example.ui.screens.KcSmartAiScreen
import com.example.ui.screens.LeaveRequestsScreen
import com.example.ui.screens.MeritsScreen
import com.example.ui.screens.NfcQrHubScreen
import com.example.ui.screens.PrefectDirectoryScreen
import com.example.ui.screens.PublicAuthPortalScreen
import com.example.ui.screens.SchoolInfoBoxScreen
import com.example.ui.screens.StudentDirectoryScreen
import com.example.ui.screens.UserRoleManagementScreen
import com.example.ui.theme.KcsTheme
import com.example.ui.viewmodel.DataState
import com.example.ui.viewmodel.KcsViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun KcsApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { AppPreferences(context.applicationContext) }
    val credentialManager = remember { CredentialManager.create(context) }

    val language by prefs.language.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)
    val selectedPortal by prefs.selectedPortal.collectAsStateWithLifecycle(initialValue = LoginPortal.PREFECT_PORTAL)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {}
        )
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    CompositionLocalProvider(LocalAppLanguage provides language) {
        KcsTheme(isSinhala = language == AppLanguage.SI) {
            if (currentUser == null) {
                PublicAuthPortalScreen(
                    language = language,
                    selectedPortal = selectedPortal,
                    onSelectPortal = { portal -> scope.launch { prefs.setSelectedPortal(portal) } },
                    onToggleLanguage = {
                        val next = if (language == AppLanguage.EN) AppLanguage.SI else AppLanguage.EN
                        scope.launch { prefs.setLanguage(next) }
                    },
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            } else {
                val uid = currentUser!!.uid
                key(uid) {
                    AuthenticatedWorkspace(
                        uid = uid,
                        language = language,
                        selectedPortal = selectedPortal,
                        onToggleLanguage = {
                            val next = if (language == AppLanguage.EN) AppLanguage.SI else AppLanguage.EN
                            scope.launch { prefs.setLanguage(next) }
                        },
                        onSignOut = {
                            signOutSafely(credentialManager, scope) {
                                currentUser = null
                            }
                        }
                    )
                }
            }
        }
    }
}

private data class NavDestination(
    val route: KcsModuleRoute,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedWorkspace(
    uid: String,
    language: AppLanguage,
    selectedPortal: LoginPortal,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember(uid) { KcsRepository(context.applicationContext) }
    val networkMonitor = remember { NetworkMonitor(context.applicationContext) }
    DisposableEffect(Unit) { onDispose { networkMonitor.unregister() } }
    val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle()

    val kcsVm: KcsViewModel = viewModel(
        key = "kcs_$uid",
        factory = viewModelFactory {
            initializer { KcsViewModel(repository, selectedPortal, language) }
        }
    )
    val aiVm: AiAssistantViewModel = viewModel(
        key = "ai_$uid",
        factory = viewModelFactory {
            initializer { AiAssistantViewModel(repository) }
        }
    )

    val profileState by kcsVm.profileState.collectAsStateWithLifecycle()
    val prefectsState by kcsVm.prefectsState.collectAsStateWithLifecycle()
    val studentsState by kcsVm.studentsState.collectAsStateWithLifecycle()
    val attendanceState by kcsVm.attendanceState.collectAsStateWithLifecycle()
    val dutiesState by kcsVm.dutiesState.collectAsStateWithLifecycle()
    val meritsState by kcsVm.meritsState.collectAsStateWithLifecycle()
    val eventsState by kcsVm.eventsState.collectAsStateWithLifecycle()
    val equipmentState by kcsVm.equipmentState.collectAsStateWithLifecycle()
    val announcementsState by kcsVm.announcementsState.collectAsStateWithLifecycle()
    val kbState by kcsVm.knowledgeBaseState.collectAsStateWithLifecycle()
    val leaveState by kcsVm.leaveState.collectAsStateWithLifecycle()
    val complaintsState by kcsVm.complaintsState.collectAsStateWithLifecycle()
    val approvalsState by kcsVm.approvalsState.collectAsStateWithLifecycle()
    val auditLogsState by kcsVm.auditLogsState.collectAsStateWithLifecycle()
    val schoolInfoState by kcsVm.schoolInfoState.collectAsStateWithLifecycle()
    val allUsersState by kcsVm.allUsersState.collectAsStateWithLifecycle()
    val aiServiceRequestsState by kcsVm.aiServiceRequestsState.collectAsStateWithLifecycle()
    val aiFeedbackState by kcsVm.aiFeedbackState.collectAsStateWithLifecycle()
    val offlineQueue by kcsVm.offlineQueue.collectAsStateWithLifecycle()
    val toastMsg by kcsVm.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMsg) {
        if (toastMsg != null) {
            snackbarHostState.showSnackbar(toastMsg!!)
            kcsVm.clearToast()
        }
    }

    val profile = (profileState as? DataState.Success)?.data
    val isAdmin = kcsVm.isBootstrapAdmin || (profile?.parsedRole?.isAdminRole == true)

    val backStack = remember { mutableStateListOf(KcsModuleRoute.HOME) }
    val currentRoute = backStack.last()

    fun navigateTo(route: KcsModuleRoute) {
        if (route == currentRoute) return
        val topLevel = setOf(KcsModuleRoute.HOME, KcsModuleRoute.NFC_QR, KcsModuleRoute.AI, KcsModuleRoute.MORE)
        if (route in topLevel) {
            backStack.clear()
            backStack.add(KcsModuleRoute.HOME)
            if (route != KcsModuleRoute.HOME) backStack.add(route)
        } else {
            backStack.add(route)
        }
    }

    if (backStack.size > 1) {
        BackHandler {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    val navItems = listOf(
        NavDestination(KcsModuleRoute.HOME, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
        NavDestination(KcsModuleRoute.NFC_QR, Icons.Filled.Nfc, Icons.Outlined.Nfc),
        NavDestination(KcsModuleRoute.AI, Icons.Outlined.AutoAwesome, Icons.Outlined.AutoAwesome),
        NavDestination(KcsModuleRoute.MORE, Icons.Filled.GridView, Icons.Outlined.GridView)
    )
    val isTopLevel = currentRoute in navItems.map { it.route }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    navigationIcon = {
                        if (!isTopLevel) {
                            IconButton(onClick = { backStack.removeAt(backStack.lastIndex) }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(language, "Back", "ආපසු"))
                            }
                        }
                    },
                    title = {
                        Text(
                            text = if (currentRoute == KcsModuleRoute.HOME) tr(language, AppCopy.APP_ACRONYM, "KCSPB මණ්ඩලය")
                            else tr(language, currentRoute.labelEn, currentRoute.labelSi),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    actions = {
                        ConnectivityBadge(
                            isOnline = isOnline,
                            pendingCount = offlineQueue.size,
                            onSyncClick = { kcsVm.syncOfflineQueueNow() },
                            language = language
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        LanguageToggleChip(
                            language = language,
                            onToggle = {
                                val next = if (language == AppLanguage.EN) AppLanguage.SI else AppLanguage.EN
                                onToggleLanguage()
                                kcsVm.syncLanguageToProfile(next)
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.route.labelEn,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = { Text(tr(language, item.route.labelEn, item.route.labelSi), maxLines = 1) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.route.labelEn
                                    )
                                },
                                label = { Text(tr(language, item.route.labelEn, item.route.labelSi)) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentRoute) {
                        KcsModuleRoute.HOME -> DashboardScreen(
                            language = language,
                            profile = profile,
                            prefectsState = prefectsState,
                            studentsState = studentsState,
                            attendanceState = attendanceState,
                            dutiesState = dutiesState,
                            meritsState = meritsState,
                            approvalsState = approvalsState,
                            announcementsState = announcementsState,
                            offlineQueue = offlineQueue,
                            onSyncNow = { kcsVm.syncOfflineQueueNow() },
                            onNavigate = ::navigateTo
                        )
                        KcsModuleRoute.NFC_QR -> NfcQrHubScreen(
                            language = language,
                            isOnline = isOnline,
                            prefectsState = prefectsState,
                            studentsState = studentsState,
                            equipmentState = equipmentState,
                            offlineQueue = offlineQueue,
                            onRecordAttendance = { id, name, type, mode, method, status ->
                                kcsVm.recordAttendance(id, name, type, mode, method, status, isOnline)
                            },
                            onBindNfcToPrefect = kcsVm::bindNfcTag,
                            onSyncNow = { kcsVm.syncOfflineQueueNow() },
                            onNotify = kcsVm::postToast
                        )
                        KcsModuleRoute.AI -> KcSmartAiScreen(
                            language = language,
                            aiViewModel = aiVm,
                            schoolInfoState = schoolInfoState,
                            knowledgeBaseState = kbState,
                            isAdmin = isAdmin,
                            onAddKnowledge = kcsVm::addKnowledge,
                            onAddQuickSchoolInfo = kcsVm::addSchoolInfo,
                            onOpenSchoolInfo = { navigateTo(KcsModuleRoute.SCHOOL_INFO) },
                            onOpenAiAdmin = { navigateTo(KcsModuleRoute.AI_ADMIN) },
                            onNotify = kcsVm::postToast
                        )
                        KcsModuleRoute.MORE -> AllModulesMenuScreen(
                            language = language,
                            onNavigate = ::navigateTo,
                            onSignOut = onSignOut
                        )
                        KcsModuleRoute.PREFECTS -> PrefectDirectoryScreen(
                            language = language,
                            state = prefectsState,
                            onAddPrefect = kcsVm::addPrefect,
                            onNotify = kcsVm::postToast
                        )
                        KcsModuleRoute.STUDENTS -> StudentDirectoryScreen(
                            language = language,
                            state = studentsState,
                            onAddStudent = kcsVm::addStudent
                        )
                        KcsModuleRoute.ATTENDANCE -> AttendanceRegisterScreen(
                            language = language,
                            state = attendanceState,
                            onGoScan = { navigateTo(KcsModuleRoute.NFC_QR) }
                        )
                        KcsModuleRoute.DUTIES -> DutiesScreen(
                            language = language,
                            state = dutiesState,
                            onCreateDuty = kcsVm::createDuty,
                            onUpdateStatus = kcsVm::updateDutyStatus
                        )
                        KcsModuleRoute.MERITS -> MeritsScreen(
                            language = language,
                            state = meritsState,
                            onSubmitMerit = kcsVm::submitMerit
                        )
                        KcsModuleRoute.EVENTS -> EventsCalendarScreen(
                            language = language,
                            state = eventsState,
                            onCreateEvent = kcsVm::createEvent
                        )
                        KcsModuleRoute.LEAVE -> LeaveRequestsScreen(
                            language = language,
                            state = leaveState,
                            defaultName = profile?.displayName.orEmpty(),
                            onSubmitLeave = kcsVm::submitLeave
                        )
                        KcsModuleRoute.ANNOUNCEMENTS -> AnnouncementsScreen(
                            language = language,
                            state = announcementsState,
                            onCreate = kcsVm::createAnnouncement
                        )
                        KcsModuleRoute.COMPLAINTS -> ComplaintsScreen(
                            language = language,
                            state = complaintsState,
                            onSubmit = kcsVm::submitComplaint
                        )
                        KcsModuleRoute.EQUIPMENT -> EquipmentScreen(
                            language = language,
                            state = equipmentState,
                            onAdd = kcsVm::addEquipment
                        )
                        KcsModuleRoute.APPROVALS -> ApprovalsScreen(
                            language = language,
                            state = approvalsState,
                            isAdmin = isAdmin,
                            onReview = kcsVm::reviewApproval
                        )
                        KcsModuleRoute.SCHOOL_INFO -> SchoolInfoBoxScreen(
                            language = language,
                            state = schoolInfoState,
                            isAdmin = isAdmin,
                            currentUid = uid,
                            onAddInfo = kcsVm::addSchoolInfo,
                            onVerify = kcsVm::verifySchoolInfo,
                            onDelete = kcsVm::deleteSchoolInfo,
                            onOpenAi = { navigateTo(KcsModuleRoute.AI) }
                        )
                        KcsModuleRoute.USER_ROLES -> UserRoleManagementScreen(
                            language = language,
                            state = allUsersState,
                            isAdmin = isAdmin,
                            onUpdateRole = kcsVm::updateUserRole
                        )
                        KcsModuleRoute.AI_ADMIN -> AiAdminDashboardScreen(
                            language = language,
                            requestsState = aiServiceRequestsState,
                            feedbackState = aiFeedbackState,
                            schoolInfoCount = (schoolInfoState as? DataState.Success)?.data?.size ?: 0,
                            defaultRequesterName = profile?.displayName.orEmpty(),
                            isAdmin = isAdmin,
                            onSubmitRequest = kcsVm::submitAiServiceRequest,
                            onReviewRequest = kcsVm::reviewAiServiceRequest
                        )
                        KcsModuleRoute.CERTIFICATES -> CertificatesScreen(language = language)
                        KcsModuleRoute.AUDIT_LOGS -> AuditLogsScreen(language = language, state = auditLogsState)
                        KcsModuleRoute.BACKUP_WEB -> BackupAndWebScreen(
                            language = language,
                            prefects = (prefectsState as? DataState.Success)?.data.orEmpty(),
                            students = (studentsState as? DataState.Success)?.data.orEmpty(),
                            attendance = (attendanceState as? DataState.Success)?.data.orEmpty()
                        )
                    }
                }
            }
        }
    }
}
