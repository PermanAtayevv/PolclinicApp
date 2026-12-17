package com.perman.polyclinicapp.domain.usecase

import com.perman.polyclinicapp.domain.model.DoctorSchedule
import com.perman.polyclinicapp.domain.model.TimeSlot
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class ScheduleSlotGenerator(
    private val zoneId: ZoneId = ZoneId.systemDefault()
) {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE // yyyy-MM-dd
    private val compactDateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val compactTimeFormatter = DateTimeFormatter.ofPattern("HHmm")

    fun buildSlotId(doctorId: String, date: LocalDate, time: LocalTime): String {
        return "${doctorId}_${date.format(compactDateFormatter)}_${time.format(compactTimeFormatter)}"
    }

    fun generateSlots(
        schedule: DoctorSchedule,
        date: LocalDate,
        bookedTimeSlots: Set<String>,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): List<TimeSlot> {
        val dateKey = date.format(dateFormatter)

        // Проверка рабочего дня недели и списка исключений (отпуск / праздник)
        if (date.dayOfWeek.value !in schedule.workDays || dateKey in schedule.exceptions) {
            return emptyList()
        }

        val stepMinutes = schedule.slotDurationMinutes.coerceAtLeast(5).toLong()
        val shiftStart = LocalTime.parse(schedule.shiftStart, timeFormatter)
        val shiftEnd = LocalTime.parse(schedule.shiftEnd, timeFormatter)
        val breakStart = schedule.breakStart?.takeIf { it.isNotBlank() }?.let { LocalTime.parse(it, timeFormatter) }
        val breakEnd = schedule.breakEnd?.takeIf { it.isNotBlank() }?.let { LocalTime.parse(it, timeFormatter) }

        val slots = mutableListOf<TimeSlot>()
        var current = shiftStart

        while (!current.plusMinutes(stepMinutes).isAfter(shiftEnd)) {
            val slotEnd = current.plusMinutes(stepMinutes)

            val overlapsBreak = if (breakStart != null && breakEnd != null) {
                current.isBefore(breakEnd) && slotEnd.isAfter(breakStart)
            } else {
                false
            }

            if (!overlapsBreak) {
                val timeText = current.format(timeFormatter)
                val slotEpochMillis = LocalDateTime.of(date, current)
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()

                slots.add(
                    TimeSlot(
                        slotId = buildSlotId(schedule.doctorId, date, current),
                        timeText = timeText,
                        startEpochMillis = slotEpochMillis,
                        isBooked = timeText in bookedTimeSlots,
                        isPast = slotEpochMillis <= nowEpochMillis
                    )
                )
            }
            current = current.plusMinutes(stepMinutes)
        }

        return slots
    }
}