package com.serhiizbarazkyi.mutate.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserPreferencesTest {

    @Test
    fun disabledQuietHours_alwaysReturnsFalse() {
        val prefs = UserPreferences(
            quietHoursEnabled = false,
            quietStartHour = 23,
            quietEndHour = 7
        )

        assertFalse(prefs.isQuietHoursActive(0))
        assertFalse(prefs.isQuietHoursActive(23))
        assertFalse(prefs.isQuietHoursActive(12))
    }

    @Test
    fun equalStartAndEndHours_returnsFalse() {
        val prefs = UserPreferences(
            quietHoursEnabled = true,
            quietStartHour = 9,
            quietEndHour = 9
        )

        assertFalse(prefs.isQuietHoursActive(9))
        assertFalse(prefs.isQuietHoursActive(0))
    }

    @Test
    fun overnightRange_handlesMidnightCrossingAndBoundaries() {
        val prefs = UserPreferences(
            quietHoursEnabled = true,
            quietStartHour = 23,
            quietEndHour = 7
        )

        assertTrue(prefs.isQuietHoursActive(23))
        assertTrue(prefs.isQuietHoursActive(0))
        assertTrue(prefs.isQuietHoursActive(3))
        assertTrue(prefs.isQuietHoursActive(6))
        assertFalse(prefs.isQuietHoursActive(7))
        assertFalse(prefs.isQuietHoursActive(15))
        assertFalse(prefs.isQuietHoursActive(22))
    }

    @Test
    fun sameDayRange_handlesInclusiveStartAndExclusiveEnd() {
        val prefs = UserPreferences(
            quietHoursEnabled = true,
            quietStartHour = 13,
            quietEndHour = 15
        )

        assertFalse(prefs.isQuietHoursActive(12))
        assertTrue(prefs.isQuietHoursActive(13))
        assertTrue(prefs.isQuietHoursActive(14))
        assertFalse(prefs.isQuietHoursActive(15))
        assertFalse(prefs.isQuietHoursActive(23))
    }

    @Test
    fun addSiteDraft_treatsGeneralCategoryAsEmptyContent() {
        assertFalse(AddSiteDraft(category = "General").hasAnyContent())
        assertFalse(AddSiteDraft(category = "general").hasAnyContent())
        assertTrue(AddSiteDraft(category = "Shopping").hasAnyContent())
    }
}