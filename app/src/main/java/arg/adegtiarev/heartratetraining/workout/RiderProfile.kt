package arg.adegtiarev.heartratetraining.workout

enum class Sex { Male, Female }

data class RiderProfile(val sex: Sex, val ageYears: Int, val weightKg: Double) {
    init {
        require(ageYears >= 18)
        require(weightKg.isFinite() && weightKg > 0)
    }

    // Keytel et al. (2005), model without VO2max. The published rates are in kJ/min.
    fun estimatedKcalPerMinute(bpm: Int): Double? {
        if (bpm <= 0) return null
        val kilojoules = when (sex) {
            Sex.Male -> -55.0969 + 0.6309 * bpm + 0.1988 * weightKg + 0.2017 * ageYears
            Sex.Female -> -20.4022 + 0.4472 * bpm - 0.1263 * weightKg + 0.074 * ageYears
        }
        return (kilojoules / 4.184).takeIf { it > 0.0 }
    }
}
