"""Count the recordings of a campaign and point out the ones worth a second look.

Run from the repository root: python analysis/campaign.py design
"""

import sys
from collections import Counter
from pathlib import Path

from trials import load_trial, timing_report, trial_status

ROOT = Path(__file__).parents[1]
NOTES = ROOT / "data/descartadas.csv"
CORRECTIONS = ROOT / "data/correcciones.csv"
REPETITIONS = 5
WITH_TOUCHES = {"mano_toques", "mesa_toques"}
SCENARIOS = ["quieto_mesa", "vibra_celular", "vibra_parlante", "mano_toques", "mano_sin_toques",
             "mesa_toques", "bolsillo_caminando"]


def warnings(trial):
    """Signs of a recording mistake. A warning never discards a trial: a person decides."""
    r = timing_report(trial)
    found = []
    if r["dropped"]:
        found.append(f"{r['dropped']} muestras perdidas")
    if r["dt_max_ms"] > 10:
        found.append(f"hueco de {r['dt_max_ms']:.1f} ms")
    if not 195 <= r["mean_hz"] <= 203:
        found.append(f"frecuencia de {r['mean_hz']:.1f} Hz")
    if trial.acc["t"].iloc[-1] < trial.meta["duration_s"] - 1:
        found.append(f"solo dura {trial.acc['t'].iloc[-1]:.1f} s")
    expects_touches = trial.meta["scenario"] in WITH_TOUCHES
    if expects_touches and r["touches_down"] < 10:
        found.append(f"solo {r['touches_down']} toques")
    if not expects_touches and r["touches_down"]:
        found.append(f"{r['touches_down']} toques que no deberían estar")
    return found


def main(phase):
    status_count = Counter()
    for folder in sorted((ROOT / "data/raw" / phase).glob(f"{phase}_*")):
        trial = load_trial(folder, CORRECTIONS)
        status = trial_status(folder, NOTES)
        status_count[trial.meta["scenario"], status] += 1
        notes = [] if status == "descartada" else warnings(trial)
        if status == "sin revisar":
            notes.append("sin revisar")
        if notes:
            print(f"REVISAR {folder.name}: {', '.join(notes)}")
    for scenario in SCENARIOS:
        good = status_count[scenario, "buena"]
        discarded = status_count[scenario, "descartada"]
        missing = f", faltan {REPETITIONS - good}" if good < REPETITIONS else ""
        print(f"{scenario:20} {good} buenas, {discarded} descartadas{missing}")


if __name__ == "__main__":
    if len(sys.argv) != 2 or sys.argv[1] not in ("design", "eval"):
        sys.exit("Usage: python analysis/campaign.py design|eval")
    main(sys.argv[1])
