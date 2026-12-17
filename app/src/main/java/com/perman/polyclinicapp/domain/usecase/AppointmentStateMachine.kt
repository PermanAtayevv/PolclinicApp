package com.perman.polyclinicapp.domain.usecase

import com.perman.polyclinicapp.core.common.InvalidStatusTransitionException
import com.perman.polyclinicapp.domain.model.AppointmentStatus
import com.perman.polyclinicapp.domain.model.UserRole

object AppointmentStateMachine {

    fun canTransition(
        current: AppointmentStatus,
        target: AppointmentStatus,
        actorRole: UserRole
    ): Boolean {
        if (current == target) return false

        return when (actorRole) {
            UserRole.PATIENT -> {
                // Пациент может только отменить активную или подтвержденную запись
                current in setOf(AppointmentStatus.ACTIVE, AppointmentStatus.CONFIRMED) &&
                        target == AppointmentStatus.CANCELLED
            }
            UserRole.DOCTOR -> {
                // Врач может завершить прием с протоколом осмотра или отменить его
                current in setOf(AppointmentStatus.ACTIVE, AppointmentStatus.CONFIRMED) &&
                        target in setOf(AppointmentStatus.COMPLETED, AppointmentStatus.CANCELLED)
            }
            UserRole.ADMIN -> {
                // Администратор может подтвердить активную или отменить любую незавершенную запись
                when (current) {
                    AppointmentStatus.ACTIVE -> target in setOf(AppointmentStatus.CONFIRMED, AppointmentStatus.CANCELLED)
                    AppointmentStatus.CONFIRMED -> target == AppointmentStatus.CANCELLED
                    AppointmentStatus.COMPLETED, AppointmentStatus.CANCELLED -> false
                }
            }
        }
    }

    fun validateTransition(
        current: AppointmentStatus,
        target: AppointmentStatus,
        actorRole: UserRole
    ) {
        if (!canTransition(current, target, actorRole)) {
            throw InvalidStatusTransitionException(
                "Недопустимый переход статуса талона из «${current.displayTitle}» в «${target.displayTitle}» для роли ${actorRole.value}"
            )
        }
    }
}