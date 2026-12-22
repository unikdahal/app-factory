package dev.factory.core

import java.time.DateTimeException
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.random.Random

/** Who the app was made for. It decides how ads are asked for, see docs/PUBLISH.md. */
enum class AudienceProfile {
    /** Nobody under 13 is in the target audience. */
    GENERAL,

    /** Children and older people. The app has to ask for a birth date before the first ad. */
    MIXED_AUDIENCE,

    /** Only children. Every ad request is a child's, and there is no age question. */
    CHILD_DIRECTED,
}

enum class AgeBand { CHILD, TEEN, ADULT }

/** What goes with every ad request. */
enum class AdTreatment(val underAgeOfConsent: Boolean) {
    /** Child age treatment and ads rated G. No personalised ads and no advertising ID. */
    CHILD(underAgeOfConsent = true),

    /** Teen age treatment and ads rated G. The age of consent goes up to 16 in some countries. */
    TEEN(underAgeOfConsent = true),

    /** An adult in a family app: no age treatment, but still nothing rated above PG. */
    FAMILY_ADULT(underAgeOfConsent = false),

    /** An app for older people: nothing set, AdMob's own settings apply. */
    STANDARD(underAgeOfConsent = false),
}

/** Someone who hasn't answered yet ([band] is null) is treated as a child. */
fun adTreatment(audience: AudienceProfile, band: AgeBand?): AdTreatment = when (audience) {
    AudienceProfile.GENERAL -> AdTreatment.STANDARD
    AudienceProfile.CHILD_DIRECTED -> AdTreatment.CHILD
    AudienceProfile.MIXED_AUDIENCE -> when (band) {
        null, AgeBand.CHILD -> AdTreatment.CHILD
        AgeBand.TEEN -> AdTreatment.TEEN
        AgeBand.ADULT -> AdTreatment.FAMILY_ADULT
    }
}

/** True until the birth date question is answered in an app for mixed ages. No ad may load before that. */
fun needsAge(audience: AudienceProfile, band: AgeBand?): Boolean =
    audience == AudienceProfile.MIXED_AUDIENCE && band == null

/** The age band for a typed birth date, or null when that date can't be a living person's. */
fun ageBand(day: Int?, month: Int?, year: Int?, today: LocalDate): AgeBand? {
    if (day == null || month == null || year == null) return null
    val born = try {
        LocalDate.of(year, month, day)
    } catch (_: DateTimeException) {
        return null
    }
    if (born.isAfter(today)) return null
    return when (ChronoUnit.YEARS.between(born, today)) {
        in 0..12 -> AgeBand.CHILD
        in 13..17 -> AgeBand.TEEN
        in 18..125 -> AgeBand.ADULT
        else -> null
    }
}

/** A sum that keeps young children from leaving the app by accident. */
data class ParentalQuestion(val left: Int, val right: Int) {
    fun accepts(answer: String): Boolean = answer.trim().toIntOrNull() == left * right

    companion object {
        fun next(random: Random = Random.Default) = ParentalQuestion(random.nextInt(6, 10), random.nextInt(12, 20))
    }
}
