package com.perman.polyclinicapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.messaging.FirebaseMessaging
import com.perman.polyclinicapp.core.navigation.AdaptiveAppScaffold
import com.perman.polyclinicapp.core.navigation.NavDestinationItem
import com.perman.polyclinicapp.data.repository.FirebaseAppointmentRepository
import com.perman.polyclinicapp.data.repository.FirebaseAuthRepository
import com.perman.polyclinicapp.data.repository.FirebaseDoctorRepository
import com.perman.polyclinicapp.data.repository.VertexAiConsultantRepository
import com.perman.polyclinicapp.domain.model.UserProfile
import com.perman.polyclinicapp.domain.model.UserRole
import com.perman.polyclinicapp.ui.components.ProfileBottomSheet
import com.perman.polyclinicapp.ui.screens.admin.AdminAppointmentsTab
import com.perman.polyclinicapp.ui.screens.admin.AdminDoctorsTab
import com.perman.polyclinicapp.ui.screens.admin.AdminViewModel
import com.perman.polyclinicapp.ui.screens.auth.AuthScreen
import com.perman.polyclinicapp.ui.screens.auth.AuthViewModel
import com.perman.polyclinicapp.ui.screens.doctor.DoctorDashboardScreen
import com.perman.polyclinicapp.ui.screens.doctor.DoctorViewModel
import com.perman.polyclinicapp.ui.screens.patient.AiConsultantScreen
import com.perman.polyclinicapp.ui.screens.patient.AiConsultantViewModel
import com.perman.polyclinicapp.ui.screens.patient.BookingScreen
import com.perman.polyclinicapp.ui.screens.patient.DoctorsCatalogScreen
import com.perman.polyclinicapp.ui.screens.patient.MyAppointmentsScreen
import com.perman.polyclinicapp.ui.screens.patient.PatientViewModel
import com.perman.polyclinicapp.ui.theme.PolyclinicTheme

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Разрешение обработано */ }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()

        val authRepo = FirebaseAuthRepository()
        val doctorRepo = FirebaseDoctorRepository()
        val appointmentRepo = FirebaseAppointmentRepository()
        val aiRepo = VertexAiConsultantRepository()

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val authViewModel = remember { AuthViewModel(authRepo) }
            val authState by authViewModel.uiState.collectAsStateWithLifecycle()

            PolyclinicTheme {
                val currentUser = authState.currentUser

                if (currentUser == null) {
                    AuthScreen(
                        state = authState,
                        onLogin = authViewModel::login,
                        onRegister = authViewModel::registerPatient,
                        onClearError = authViewModel::clearError
                    )
                } else {
                    // Сохраняем актуальный FCM-токен устройства в профиль пользователя
                    LaunchedEffect(currentUser.uid) {
                        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                            authViewModel.updateFcmToken(token)
                        }
                    }

                    RoleBasedAppHost(
                        user = currentUser,
                        widthSizeClass = windowSizeClass.widthSizeClass,
                        doctorRepo = doctorRepo,
                        appointmentRepo = appointmentRepo,
                        aiRepo = aiRepo,
                        onSaveProfile = authViewModel::updateProfile,
                        onLogout = authViewModel::logout
                    )
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoleBasedAppHost(
    user: UserProfile,
    widthSizeClass: WindowWidthSizeClass,
    doctorRepo: FirebaseDoctorRepository,
    appointmentRepo: FirebaseAppointmentRepository,
    aiRepo: VertexAiConsultantRepository,
    onSaveProfile: (String, String?) -> Unit,
    onLogout: () -> Unit
) {
    var showProfileSheet by remember { mutableStateOf(false) }

    when (user.role) {
        UserRole.PATIENT -> {
            val patientVm = remember(user.uid) { PatientViewModel(user, doctorRepo, appointmentRepo) }
            val aiVm = remember(user.uid) { AiConsultantViewModel(aiRepo) }
            val patientState by patientVm.uiState.collectAsStateWithLifecycle()
            val aiState by aiVm.uiState.collectAsStateWithLifecycle()

            var currentTab by rememberSaveable { mutableStateOf("doctors") }
            var inBookingMode by rememberSaveable { mutableStateOf(false) }

            val destinations = listOf(
                NavDestinationItem("doctors", "Врачи", Icons.Filled.LocalHospital, Icons.Outlined.LocalHospital),
                NavDestinationItem("appointments", "Талоны", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
                NavDestinationItem("ai_chat", "ИИ-помощник", Icons.Filled.SmartToy, Icons.Outlined.SmartToy)
            )

            if (inBookingMode && patientState.selectedDoctor != null) {
                BookingScreen(
                    state = patientState,
                    onBack = { inBookingMode = false },
                    onDateSelect = patientVm::selectBookingDate,
                    onSlotSelect = patientVm::selectTimeSlot,
                    onConfirmBooking = patientVm::confirmBooking,
                    onBookingCompleted = {
                        inBookingMode = false
                        currentTab = "appointments"
                    },
                    onConsumeMessage = patientVm::consumeMessages
                )
            } else {
                AdaptiveAppScaffold(
                    widthSizeClass = widthSizeClass,
                    destinations = destinations,
                    currentRoute = currentTab,
                    onNavigate = { currentTab = it },
                    topBar = {
                        TopAppBar(
                            title = { Text("PolyclinicApp", style = MaterialTheme.typography.titleLarge) },
                            actions = {
                                IconButton(onClick = { showProfileSheet = true }) {
                                    Icon(Icons.Default.AccountCircle, contentDescription = "Профиль")
                                }
                            }
                        )
                    }
                ) {
                    when (currentTab) {
                        "doctors" -> DoctorsCatalogScreen(
                            state = patientState,
                            onSearchQueryChange = patientVm::updateSearchQuery,
                            onSpecialtySelect = patientVm::selectSpecialtyFilter,
                            onDoctorClick = { doc ->
                                patientVm.startBookingForDoctor(doc)
                                inBookingMode = true
                            }
                        )
                        "appointments" -> MyAppointmentsScreen(
                            appointments = patientState.appointments,
                            onCancelAppointment = patientVm::cancelAppointment
                        )
                        "ai_chat" -> AiConsultantScreen(
                            state = aiState,
                            availableSpecialties = patientState.specialties,
                            onSendMessage = { text -> aiVm.sendMessage(text, patientState.specialties) },
                            onNavigateToSpecialty = { specialty ->
                                if (patientState.selectedSpecialty != specialty) {
                                    patientVm.selectSpecialtyFilter(specialty)
                                }
                                currentTab = "doctors"
                            }
                        )
                    }
                }
            }
        }

        UserRole.DOCTOR -> {
            val doctorId = user.doctorId ?: user.uid
            val doctorVm = remember(doctorId) { DoctorViewModel(doctorId, appointmentRepo) }
            val doctorState by doctorVm.uiState.collectAsStateWithLifecycle()

            AdaptiveAppScaffold(
                widthSizeClass = widthSizeClass,
                destinations = emptyList(),
                currentRoute = "doctor_schedule",
                onNavigate = {},
                topBar = {
                    TopAppBar(
                        title = { Text("Кабинет врача", style = MaterialTheme.typography.titleLarge) },
                        actions = {
                            IconButton(onClick = { showProfileSheet = true }) {
                                Icon(Icons.Default.AccountCircle, contentDescription = "Профиль")
                            }
                        }
                    )
                }
            ) {
                DoctorDashboardScreen(
                    state = doctorState,
                    onDateSelect = doctorVm::selectDate,
                    onCompleteAppointment = doctorVm::completeAppointment,
                    onCancelAppointment = doctorVm::cancelAppointment
                )
            }
        }

        UserRole.ADMIN -> {
            val adminVm = remember(user.uid) { AdminViewModel(doctorRepo, appointmentRepo) }
            val adminState by adminVm.uiState.collectAsStateWithLifecycle()
            var currentTab by rememberSaveable { mutableStateOf("admin_appointments") }

            val destinations = listOf(
                NavDestinationItem(
                    "admin_appointments",
                    "Записи",
                    Icons.AutoMirrored.Filled.Assignment,
                    Icons.AutoMirrored.Outlined.Assignment
                ),
                NavDestinationItem("admin_doctors", "Врачи", Icons.Filled.ManageAccounts, Icons.Outlined.ManageAccounts)
            )

            AdaptiveAppScaffold(
                widthSizeClass = widthSizeClass,
                destinations = destinations,
                currentRoute = currentTab,
                onNavigate = { currentTab = it },
                topBar = {
                    TopAppBar(
                        title = { Text("Панель регистратора", style = MaterialTheme.typography.titleLarge) },
                        actions = {
                            IconButton(onClick = { showProfileSheet = true }) {
                                Icon(Icons.Default.AccountCircle, contentDescription = "Профиль")
                            }
                        }
                    )
                }
            ) {
                when (currentTab) {
                    "admin_appointments" -> AdminAppointmentsTab(
                        appointments = adminState.allAppointments,
                        onConfirm = adminVm::confirmAppointment,
                        onCancel = adminVm::cancelAppointment
                    )
                    "admin_doctors" -> AdminDoctorsTab(
                        doctors = adminState.allDoctors,
                        onToggleActive = adminVm::toggleDoctorActive,
                        onSaveDoctor = adminVm::saveDoctorWithSchedule
                    )
                }
            }
        }
    }

    if (showProfileSheet) {
        ProfileBottomSheet(
            user = user,
            onDismiss = { showProfileSheet = false },
            onSaveProfile = onSaveProfile,
            onLogout = onLogout
        )
    }
}