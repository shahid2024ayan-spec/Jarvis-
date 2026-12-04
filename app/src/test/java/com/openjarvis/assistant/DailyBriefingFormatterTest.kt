package com.openjarvis.assistant

import com.openjarvis.assistant.device.DailyBriefingFormatter
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyBriefingFormatterTest {
    @Test fun includesTaskCountsAndBattery() {
        val result = DailyBriefingFormatter.format(
            date = "Monday", time = "8:00 AM", batteryPercent = 75,
            charging = true,
            tasks = listOf(
                JarvisTask(1, "Study physics", "", false),
                JarvisTask(2, "Submit assignment", "", true)
            ),
            nowMillis = 1_000L
        )
        assertTrue(result.contains("75%"))
        assertTrue(result.contains("1 pending"))
        assertTrue(result.contains("1 completed"))
        assertTrue(result.contains("Study physics"))
    }

    @Test fun reportsEmptyTaskList() {
        val result = DailyBriefingFormatter.format("Monday", "8:00 AM", -1, false, emptyList(), 1_000L)
        assertTrue(result.contains("Battery: unavailable"))
        assertTrue(result.contains("tamam tasks complete"))
    }
}