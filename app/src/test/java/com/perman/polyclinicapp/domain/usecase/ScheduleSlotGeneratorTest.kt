package com.perman.polyclinicapp.domain.usecase

import com.perman.polyclinicapp.domain.model.DoctorSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

class ScheduleSlotGeneratorTest {

    private val utcZone = ZoneOffset.UTC
    private val generator = ScheduleSlotGenerator(zoneId = utcZone)

    private val baseSchedule = DoctorSchedule(
        doctorId = "doc_101",
        workDays = listOf(1, 2, 3, 4, 5), // Пн–Пт
        shiftStart = "09:00",
        shiftEnd = "12:00",
        slotDurationMinutes = 30,
        breakStart = "10:00",
        breakEnd = "10:30",
        exceptions = listOf("2026-11-25")
    )

    @Test
    fun `buildSlotId formats doctorId date and time correctly`() {
        val slotId = generator.buildSlotId(
            doctorId = "doc_101",
            date = LocalDate.of(2026, 11, 23),
            time = LocalTime.of(9, 30)
        )
        assertEquals("doc_101_20261123_0930", slotId)
    }

    @Test
    fun `generateSlots excludes lunch break and marks booked and past slots`() {
        val monday = LocalDate.of(2026, 11, 23) // Понедельник
        val nowMillis = LocalDateTime.of(monday, LocalTime.of(9, 15))
            .atZone(utcZone)
            .toInstant()
            .toEpochMilli()

        val slots = generator.generateSlots(
            schedule = baseSchedule,
            date = monday,
            bookedTimeSlots = setOf("11:00"),
            nowEpochMillis = nowMillis
        )

        // Из интервала 09:00–12:00 с шагом 30 мин исключается обед 10:00–10:30 -> остаётся 5 слотов
        assertEquals(listOf("09:00", "09:30", "10:30", "11:00", "11:30"), slots.map { it.timeText })

        // 09:00 уже в прошлом относительно 09:15
        assertTrue(slots[0].isPast)
        assertFalse(slots[1].isPast)

        // 11:00 отмечен как занятый
        assertTrue(slots.first { it.timeText == "11:00" }.isBooked)
        assertFalse(slots.first { it.timeText == "11:30" }.isBooked)
    }

    @Test
    fun `generateSlots returns empty list on weekend`() {
        val sunday = LocalDate.of(2026, 11, 22) // Воскресенье
        val slots = generator.generateSlots(
            schedule = baseSchedule,
            date = sunday,
            bookedTimeSlots = emptySet(),
            nowEpochMillis = 0L
        )
        assertTrue(slots.isEmpty())
    }

    @Test
    fun `generateSlots returns empty list on exception date`() {
        val holiday = LocalDate.of(2026, 11, 25) // Дата в списке исключений
        val slots = generator.generateSlots(
            schedule = baseSchedule,
            date = holiday,
            bookedTimeSlots = emptySet(),
            nowEpochMillis = 0L
        )
        assertTrue(slots.isEmpty())
    }
}