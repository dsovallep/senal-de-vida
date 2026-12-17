package com.dsovallep.senaldevida.detector

/**
 * The frozen thresholds. They are copied from analysis/reglas.json (git tag reglas-v1) and must
 * never be tuned here: RulesTest fails if they differ from that file.
 */
data class Thresholds(val k: Double, val p0: Double, val f0: Double) {
    companion object {
        val FROZEN = Thresholds(k = 5.81001503723554, p0 = 0.006493816315762114, f0 = 36.0)
    }
}

/** The four rules, in the order they are asked. The first one that holds decides the window. */
enum class Rule(val human: Boolean, val reason: String) {
    R1(true, "Tu toque produjo una sacudida: los dos sensores coinciden"),
    R2(false, "Casi no se mueve"),
    R3(true, "Se mueve lento, como una mano o un paso"),
    R4(false, "Vibra rápido, como una máquina"),
}

/** Same as classify() in analysis/rules.py. */
fun classify(impulse: Double, power: Double, freqHz: Double, th: Thresholds = Thresholds.FROZEN) = when {
    impulse >= th.k -> Rule.R1
    power < th.p0 -> Rule.R2
    freqHz < th.f0 -> Rule.R3
    else -> Rule.R4
}
