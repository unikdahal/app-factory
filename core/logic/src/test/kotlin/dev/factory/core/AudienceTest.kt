package dev.factory.core

import java.time.LocalDate
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudienceTest {
    private val today = LocalDate.of(2026, 12, 22)

    private fun band(d: Int?, m: Int?, y: Int?, on: LocalDate = today) = ageBand(d, m, y, on)

    @Test fun `an unknown age is a child, and no ad may load yet`() {
        assertEquals(AdTreatment.CHILD, adTreatment(AudienceProfile.MIXED_AUDIENCE, null))
        assertTrue(needsAge(AudienceProfile.MIXED_AUDIENCE, null))
        AgeBand.entries.forEach { assertFalse(needsAge(AudienceProfile.MIXED_AUDIENCE, it)) }
    }

    @Test fun `only mixed apps ask for an age`() {
        assertFalse(needsAge(AudienceProfile.GENERAL, null))
        assertFalse(needsAge(AudienceProfile.CHILD_DIRECTED, null))
    }

    @Test fun `a child app never leaves child treatment, whatever is stored`() {
        (AgeBand.entries + null).forEach {
            assertEquals(AdTreatment.CHILD, adTreatment(AudienceProfile.CHILD_DIRECTED, it))
            assertEquals(AdTreatment.STANDARD, adTreatment(AudienceProfile.GENERAL, it))
        }
    }

    @Test fun `mixed apps follow the age`() {
        assertEquals(AdTreatment.CHILD, adTreatment(AudienceProfile.MIXED_AUDIENCE, AgeBand.CHILD))
        assertEquals(AdTreatment.TEEN, adTreatment(AudienceProfile.MIXED_AUDIENCE, AgeBand.TEEN))
        assertEquals(AdTreatment.FAMILY_ADULT, adTreatment(AudienceProfile.MIXED_AUDIENCE, AgeBand.ADULT))
    }

    @Test fun `consent is never asked of a minor`() {
        assertTrue(AdTreatment.CHILD.underAgeOfConsent)
        assertTrue(AdTreatment.TEEN.underAgeOfConsent)
        assertFalse(AdTreatment.FAMILY_ADULT.underAgeOfConsent)
        assertFalse(AdTreatment.STANDARD.underAgeOfConsent)
    }

    @Test fun `bands change on the birthday, not the day before`() {
        assertEquals(AgeBand.CHILD, band(23, 12, 2013))
        assertEquals(AgeBand.TEEN, band(22, 12, 2013))
        assertEquals(AgeBand.TEEN, band(23, 12, 2008))
        assertEquals(AgeBand.ADULT, band(22, 12, 2008))
        assertEquals(AgeBand.CHILD, band(22, 12, 2026))
    }

    @Test fun `someone born on a leap day turns 13 in March`() {
        assertEquals(AgeBand.CHILD, band(29, 2, 2012, LocalDate.of(2025, 2, 28)))
        assertEquals(AgeBand.TEEN, band(29, 2, 2012, LocalDate.of(2025, 3, 1)))
    }

    @Test fun `impossible dates have no band`() {
        assertNull(band(null, 5, 2000))
        assertNull(band(31, 2, 2000))
        assertNull(band(0, 1, 2000))
        assertNull(band(1, 13, 2000))
        assertNull(band(23, 12, 2026))
        assertNull(band(1, 1, 1850))
        assertNull(band(1, 1, 99))
        assertNull(band(1, 1, Int.MAX_VALUE))
    }

    @Test fun `the grown-up question takes only the right answer`() {
        val q = ParentalQuestion(7, 13)
        assertTrue(q.accepts(" 91 "))
        listOf("", "90", "-91", "ninety", "99999999999999").forEach { assertFalse(q.accepts(it)) }
        repeat(200) {
            val next = ParentalQuestion.next(Random(it))
            assertTrue(next.left in 6..9 && next.right in 12..19)
            assertTrue(next.accepts((next.left * next.right).toString()))
        }
    }
}
