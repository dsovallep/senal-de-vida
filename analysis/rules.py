"""The detector: four rules for each 2 s window, and one verdict for each recording.

The thresholds are chosen with the design recordings (analysis/design.py writes them to
analysis/reglas.json) and frozen with the git tag reglas-v1 before the evaluation recordings are
looked at. This file only applies them.
"""

import json
from pathlib import Path

import numpy as np
import pandas as pd

import signals as s
from trials import timing_report

THRESHOLDS = Path(__file__).with_name("reglas.json")
# Ground truth: is a person handling the phone in this scenario?
HUMAN = {
    "quieto_mesa": False, "vibra_celular": False, "vibra_parlante": False,
    "mano_toques": True, "mano_sin_toques": True, "mesa_toques": True, "bolsillo_caminando": True,
}
TOUCH_MARGIN_S = 0.6     # impulse_ratio looks 0.6 s back and 0.1 s ahead of the touch
MIN_HUMAN_SHARE = 0.5    # a recording is "human" when at least half of its windows are


def load_thresholds():
    return json.loads(THRESHOLDS.read_text())


def features(trial):
    """One row per 2 s window: power, dominant frequency, touches and their strongest impulse."""
    fs = timing_report(trial)["mean_hz"]
    a = s.axes(trial)
    w = s.windows(a, fs)
    freqs, p = s.spectrum(w, fs)
    t, m = trial.acc["t"].to_numpy(), s.movement(a)
    touches = s.touch_times(trial, TOUCH_MARGIN_S)
    impulses = np.array([s.impulse_ratio(t, m, x) for x in touches])

    n = w.shape[1]
    starts = t[::n][:len(w)]
    ends = np.append(starts[1:], t[len(w) * n - 1])
    rows = []
    for i, (start, end) in enumerate(zip(starts, ends)):
        inside = (touches >= start) & (touches < end)
        rows.append({"window": i, "start_s": start, "touches": int(inside.sum()),
                     "impulse": impulses[inside].max() if inside.any() else 0.0})
    win = pd.DataFrame(rows)
    win["power"] = s.power(w)
    win["freq"] = s.dominant_hz(freqs, p)
    return win


def classify(win, th):
    """Apply the rules in order. The first one that holds decides the window.

    R1 a touch with a clear impulse: a person (confirmed by both sensors)
    R4 low power: nobody (the phone is still)
    R2 high power at low frequency: a person (probable: hands and steps are slow)
    R3 high power at high frequency: a machine vibrating, not a person
    """
    rule = np.select(
        [win["impulse"] >= th["k"], win["power"] < th["p0"], win["freq"] < th["f0"]],
        ["R1", "R4", "R2"], "R3")
    return win.assign(rule=rule, human=np.isin(rule, ["R1", "R2"]))


def verdict(win):
    """True when the recording counts as handled by a person."""
    return win["human"].mean() >= MIN_HUMAN_SHARE
