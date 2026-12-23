package com.segury.systemscore

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkTaskRulesTest {
    @Test fun blankDueDateIsAllowed() {
        assertTrue(isValidDueDate(""))
        assertTrue(isValidDueDate("   "))
    }

    @Test fun acceptsStrictIsoCalendarDates() {
        assertTrue(isValidDueDate("2024-02-29"))
        assertTrue(isValidDueDate("2026-12-23"))
    }

    @Test fun rejectsInvalidOrNonCanonicalDates() {
        assertFalse(isValidDueDate("2025-02-29"))
        assertFalse(isValidDueDate("2026-13-01"))
        assertFalse(isValidDueDate("23-12-2026"))
        assertFalse(isValidDueDate("2026-2-03"))
    }

    @Test fun trimsDateBeforeValidation() {
        assertTrue(isValidDueDate(" 2026-12-23 "))
    }

    @Test fun overdueTasksExcludeCompletedAndToday() {
        val today = LocalDate.of(2026, 12, 23)
        assertTrue(isTaskOverdue("2026-12-22", "pendiente", today))
        assertFalse(isTaskOverdue("2026-12-22", "completada", today))
        assertFalse(isTaskOverdue("2026-12-23", "en curso", today))
        assertFalse(isTaskOverdue("", "pendiente", today))
        assertFalse(isTaskOverdue("fecha-invalida", "pendiente", today))
    }
}
