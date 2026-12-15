package com.shaawing.betterthannothing.units

/**
 * Display units. Data is always stored in canonical metric (kg, kJ, cm, km)
 * and only converted for display / input, so switching units never rewrites data.
 */
enum class WeightUnit(val symbol: String) {
    KG("kg"),
    LB("lb");

    fun fromKg(kg: Double): Double = when (this) {
        KG -> kg
        LB -> kg * LB_PER_KG
    }

    fun toKg(value: Double): Double = when (this) {
        KG -> value
        LB -> value / LB_PER_KG
    }
}

enum class EnergyUnit(val symbol: String) {
    KJ("kJ"),
    KCAL("kcal");

    fun fromKj(kj: Double): Double = when (this) {
        KJ -> kj
        KCAL -> kj / KJ_PER_KCAL
    }

    fun toKj(value: Double): Double = when (this) {
        KJ -> value
        KCAL -> value * KJ_PER_KCAL
    }
}

enum class HeightUnit(val symbol: String) {
    CM("cm"),
    FT_IN("ft/in"),
}

enum class DistanceUnit(val symbol: String) {
    KM("km"),
    MI("mi");

    fun fromKm(km: Double): Double = when (this) {
        KM -> km
        MI -> km / KM_PER_MI
    }
}

/** Defaults are Australian standard: kg, kJ, cm, km. */
data class UnitPreferences(
    val weight: WeightUnit = WeightUnit.KG,
    val energy: EnergyUnit = EnergyUnit.KJ,
    val height: HeightUnit = HeightUnit.CM,
    val distance: DistanceUnit = DistanceUnit.KM,
) {
    companion object {
        val AustralianDefault = UnitPreferences()
    }
}

const val KJ_PER_KCAL = 4.184
const val LB_PER_KG = 2.20462262185
const val KM_PER_MI = 1.609344
