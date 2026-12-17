package com.perman.polyclinicapp.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.perman.polyclinicapp.domain.model.AppointmentStatus
import com.perman.polyclinicapp.domain.model.UserProfile
import com.perman.polyclinicapp.ui.theme.PolyclinicTheme

@Composable
fun AppointmentStatusBadge(
    status: AppointmentStatus,
    modifier: Modifier = Modifier
) {
    val extended = PolyclinicTheme.extendedColors
    val targetPair = when (status) {
        AppointmentStatus.ACTIVE -> extended.statusActive
        AppointmentStatus.CONFIRMED -> extended.statusConfirmed
        AppointmentStatus.COMPLETED -> extended.statusCompleted
        AppointmentStatus.CANCELLED -> extended.statusCancelled
    }

    // Плавная анимация смены цвета при обновлении статуса талона в реальном времени
    val animatedContainerColor by animateColorAsState(
        targetValue = targetPair.container,
        animationSpec = tween(durationMillis = 350),
        label = "statusContainerColor"
    )
    val animatedContentColor by animateColorAsState(
        targetValue = targetPair.content,
        animationSpec = tween(durationMillis = 350),
        label = "statusContentColor"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = animatedContainerColor
    ) {
        Text(
            text = status.displayTitle,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
            color = animatedContentColor
        )
    }
}

@Composable
fun DoctorSpecialtyAvatar(
    specialty: String,
    modifier: Modifier = Modifier
) {
    val initials = specialty.trim().take(2).uppercase().ifEmpty { "ВР" }
    Box(
        modifier = modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.MedicalServices,
            contentDescription = initials,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(26.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileBottomSheet(
    user: UserProfile,
    onDismiss: () -> Unit,
    onSaveProfile: (fullName: String, phone: String?) -> Unit,
    onLogout: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fullName by remember(user.fullName) { mutableStateOf(user.fullName) }
    var phone by remember(user.phone) { mutableStateOf(user.phone.orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Column {
                    Text(
                        text = user.fullName.ifBlank { "Пользователь" },
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${user.email} • Роль: ${user.role.value}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("ФИО") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Контактный телефон") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (fullName.isNotBlank()) {
                        onSaveProfile(fullName, phone.ifBlank { null })
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Сохранить изменения")
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onLogout()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text("Выйти из аккаунта")
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}