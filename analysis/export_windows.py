"""Write what the Python detector computes for every window of every usable recording.

The phone's live detector (android/.../detector) must give the same answers. Its parity test reads
this file, recomputes each window from the raw recordings and compares.

Run from senal-de-vida: python analysis/export_windows.py
"""

from pathlib import Path

import pandas as pd

import rules
from trials import timing_report, usable_trials

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "data/ventanas_python.csv"


def main():
    th = rules.load_thresholds()
    tables = []
    for phase in ("design", "eval"):
        for trial in usable_trials(ROOT / f"data/raw/{phase}", ROOT / "data/descartadas.csv",
                                   ROOT / "data/correcciones.csv"):
            win = rules.classify(rules.features(trial), th)
            win.insert(0, "id", trial.meta["id"])
            win.insert(1, "fs", timing_report(trial)["mean_hz"])
            tables.append(win[["id", "fs", "window", "start_s", "touches", "impulse", "power",
                               "freq", "rule"]])
    out = pd.concat(tables)
    out.to_csv(OUT, index=False, float_format="%.10g")
    print(f"{len(out)} windows from {out['id'].nunique()} recordings -> {OUT.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
