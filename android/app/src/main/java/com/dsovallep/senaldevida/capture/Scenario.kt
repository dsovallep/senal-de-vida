package com.dsovallep.senaldevida.capture

/** The controlled test conditions. [id] is used in file names, so do not rename it. */
enum class Scenario(
    val id: String,
    val label: String,
    val manipulated: Boolean,
    val showTargets: Boolean = false,
    val countdownS: Int = 5,
) {
    QUIET_TABLE("quieto_mesa", "Quieto sobre la mesa", false),
    VIBRATION_PHONE("vibra_celular", "Junto a otro celular vibrando", false, countdownS = 10),
    VIBRATION_SPEAKER("vibra_parlante", "Sobre un parlante (60–80 Hz)", false, countdownS = 10),
    HAND_TOUCH("mano_toques", "En la mano, tocando", true, showTargets = true),
    HAND_IDLE("mano_sin_toques", "En la mano, sin tocar", true),
    TABLE_TOUCH("mesa_toques", "En la mesa, tocando", true, showTargets = true),
    POCKET_WALK("bolsillo_caminando", "En el bolsillo, caminando", true, countdownS = 15),
}

/** Design recordings build the rules; evaluation recordings are only used once they are frozen. */
enum class Phase(val id: String, val label: String) {
    PILOT("pilot", "Piloto"),
    DESIGN("design", "Diseño"),
    EVAL("eval", "Evaluación"),
}
