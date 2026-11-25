package com.dsovallep.senaldevida.capture

/** The controlled test conditions. [id] is used in file names, so do not rename it. */
enum class Scenario(
    val id: String,
    val label: String,
    val manipulated: Boolean,
    val instruction: String,
    val showTargets: Boolean = false,
    val countdownS: Int = 5,
) {
    QUIET_TABLE("quieto_mesa", "Quieto sobre la mesa", false, "Déjalo en la mesa y no toques nada"),
    VIBRATION_PHONE("vibra_celular", "Junto a otro celular vibrando", false,
        "El otro celular ya debe estar vibrando", countdownS = 10),
    VIBRATION_SPEAKER("vibra_parlante", "Sobre un parlante (60–80 Hz)", false,
        "El tono ya debe estar sonando", countdownS = 10),
    HAND_TOUCH("mano_toques", "En la mano, tocando", true,
        "Sostenlo en la mano y toca cada círculo", showTargets = true),
    HAND_IDLE("mano_sin_toques", "En la mano, sin tocar", true, "Sostenlo en la mano sin tocar la pantalla"),
    TABLE_TOUCH("mesa_toques", "En la mesa, tocando", true,
        "Déjalo en la mesa y toca cada círculo", showTargets = true),
    POCKET_WALK("bolsillo_caminando", "En el bolsillo, caminando", true,
        "Guárdalo en el bolsillo y camina sin parar", countdownS = 15),
}

/** Design recordings build the rules; evaluation recordings are only used once they are frozen. */
enum class Phase(val id: String, val label: String) {
    PILOT("pilot", "Piloto"),
    DESIGN("design", "Diseño"),
    EVAL("eval", "Evaluación"),
}
