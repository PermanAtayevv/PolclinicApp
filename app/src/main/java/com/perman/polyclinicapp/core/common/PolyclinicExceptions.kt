package com.perman.polyclinicapp.core.common

class SlotAlreadyTakenException(
    message: String = "Выбранное время только что занял другой пациент. Пожалуйста, выберите другой слот."
) : Exception(message)

class InvalidStatusTransitionException(
    message: String
) : Exception(message)