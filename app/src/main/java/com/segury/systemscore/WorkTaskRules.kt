package com.segury.systemscore

import java.time.LocalDate
import java.time.format.DateTimeParseException

internal fun isValidDueDate(value: String): Boolean {
    val normalized = value.trim()
    if (normalized.isEmpty()) return true
    return try {
        LocalDate.parse(normalized).toString() == normalized
    } catch (_: DateTimeParseException) {
        false
    }
}

internal fun isTaskOverdue(dueDate: String, status: String, today: LocalDate = LocalDate.now()): Boolean {
    if (status == "completada" || dueDate.isBlank()) return false
    return try {
        LocalDate.parse(dueDate).isBefore(today)
    } catch (_: DateTimeParseException) {
        false
    }
}
