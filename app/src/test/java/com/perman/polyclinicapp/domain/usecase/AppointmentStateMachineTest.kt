package com.perman.polyclinicapp.domain.usecase

import com.perman.polyclinicapp.core.common.InvalidStatusTransitionException
import com.perman.polyclinicapp.domain.model.AppointmentStatus
import com.perman.polyclinicapp.domain.model.UserRole
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppointmentStateMachineTest {

    @Test
    fun `patient can only cancel active or confirmed appointments`() {
        assertTrue(AppointmentStateMachine.canTransition(AppointmentStatus.ACTIVE, AppointmentStatus.CANCELLED, UserRole.PATIENT))
        assertTrue(AppointmentStateMachine.canTransition(AppointmentStatus.CONFIRMED, AppointmentStatus.CANCELLED, UserRole.PATIENT))

        // Пациент не может подтверждать, завершать или менять завершённый талон
        assertFalse(AppointmentStateMachine.canTransition(AppointmentStatus.ACTIVE, AppointmentStatus.CONFIRMED, UserRole.PATIENT))
        assertFalse(AppointmentStateMachine.canTransition(AppointmentStatus.CONFIRMED, AppointmentStatus.COMPLETED, UserRole.PATIENT))
        assertFalse(AppointmentStateMachine.canTransition(AppointmentStatus.COMPLETED, AppointmentStatus.CANCELLED, UserRole.PATIENT))
    }

    @Test
    fun `admin can confirm active and cancel non-final appointments`() {
        assertTrue(AppointmentStateMachine.canTransition(AppointmentStatus.ACTIVE, AppointmentStatus.CONFIRMED, UserRole.ADMIN))
        assertTrue(AppointmentStateMachine.canTransition(AppointmentStatus.ACTIVE, AppointmentStatus.CANCELLED, UserRole.ADMIN))
        assertTrue(AppointmentStateMachine.canTransition(AppointmentStatus.CONFIRMED, AppointmentStatus.CANCELLED, UserRole.ADMIN))

        // Администратор не может завершать приём с протоколом осмотра
        assertFalse(AppointmentStateMachine.canTransition(AppointmentStatus.CONFIRMED, AppointmentStatus.COMPLETED, UserRole.ADMIN))
        assertFalse(AppointmentStateMachine.canTransition(AppointmentStatus.CANCELLED, AppointmentStatus.ACTIVE, UserRole.ADMIN))
    }

    @Test
    fun `doctor can complete or cancel active and confirmed appointments`() {
        assertTrue(AppointmentStateMachine.canTransition(AppointmentStatus.ACTIVE, AppointmentStatus.COMPLETED, UserRole.DOCTOR))
        assertTrue(AppointmentStateMachine.canTransition(AppointmentStatus.CONFIRMED, AppointmentStatus.COMPLETED, UserRole.DOCTOR))
        assertTrue(AppointmentStateMachine.canTransition(AppointmentStatus.CONFIRMED, AppointmentStatus.CANCELLED, UserRole.DOCTOR))

        // Врач не может повторно изменить завершённую или отменённую запись
        assertFalse(AppointmentStateMachine.canTransition(AppointmentStatus.COMPLETED, AppointmentStatus.CANCELLED, UserRole.DOCTOR))
        assertFalse(AppointmentStateMachine.canTransition(AppointmentStatus.CANCELLED, AppointmentStatus.COMPLETED, UserRole.DOCTOR))
    }

    @Test(expected = InvalidStatusTransitionException::class)
    fun `validateTransition throws exception for forbidden transition`() {
        AppointmentStateMachine.validateTransition(
            current = AppointmentStatus.ACTIVE,
            target = AppointmentStatus.COMPLETED,
            actorRole = UserRole.PATIENT
        )
    }

    @Test
    fun `same status transition is always forbidden`() {
        assertFalse(AppointmentStateMachine.canTransition(AppointmentStatus.ACTIVE, AppointmentStatus.ACTIVE, UserRole.ADMIN))
        assertFalse(AppointmentStateMachine.canTransition(AppointmentStatus.CONFIRMED, AppointmentStatus.CONFIRMED, UserRole.DOCTOR))
    }
}