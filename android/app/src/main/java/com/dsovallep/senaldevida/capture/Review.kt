package com.dsovallep.senaldevida.capture

/**
 * Why a trial is discarded. They are all mistakes made while recording: a trial is never
 * discarded because of what its data looks like. [id] is saved in files, so do not rename it.
 */
enum class DiscardReason(val id: String, val label: String) {
    WRONG_SCENARIO("escenario_equivocado", "Escenario equivocado"),
    INTERRUPTED("interrumpida", "Me interrumpieron o paré antes"),
    UNWANTED_MOVE("movimiento_ajeno", "Golpe o movimiento ajeno"),
    SOURCE_FAILED("fuente_fallo", "La vibración falló o empezó tarde"),
    CABLE("cable", "Tenía el cable conectado"),
    OTHER("otro", "Otro motivo"),
}

sealed interface Verdict {
    data object Good : Verdict
    data class Discarded(val reason: DiscardReason, val note: String = "") : Verdict

    /** "Other" says nothing by itself, so it needs a note. */
    val isComplete: Boolean
        get() = this !is Discarded || reason != DiscardReason.OTHER || note.isNotBlank()
}
