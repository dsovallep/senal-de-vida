"""Data for the interactive page docs/explicacion/paso-a-paso.html, from the real recordings.

Run from the repository root: python analysis/steps_data.py
It only reads the frozen thresholds and the recordings; it changes neither.
"""

import json

import numpy as np
import pandas as pd

import rules
import signals as s
from design import CORRECTIONS, NOTES, ROOT, null_impulses
from evaluate import MI_STEP_S, SHIFTS, TOUCHED
from trials import timing_report, usable_trials

OUT = ROOT / "docs/explicacion/paso-a-paso-datos.js"


def rounded(values, digits):
    return [round(float(v), digits) for v in values]


def typical_window(trials, scenario, th):
    """The real 2 s window closest to the median power of its scenario, decided by the usual rule."""
    found = []
    for trial in trials:
        if trial.meta["scenario"] == scenario:
            win = rules.classify(rules.features(trial), th)
            found += [(trial, row) for _, row in win.iterrows()]
    usual = pd.Series([row["rule"] for _, row in found]).mode()[0]
    found = [(trial, row) for trial, row in found if row["rule"] == usual]
    middle = np.median([np.log(row["power"]) for _, row in found])
    trial, row = min(found, key=lambda x: abs(np.log(x[1]["power"]) - middle))

    fs = timing_report(trial)["mean_hz"]
    a = s.axes(trial)
    n = s.windows(a, fs).shape[1]
    raw = a[row["window"] * n:(row["window"] + 1) * n]
    freqs, p = s.spectrum(s.windows(raw, fs), fs)
    heavy = np.abs(raw.mean(axis=0)).argmax()     # the axis that feels gravity the most
    return {
        "raw": rounded(raw[:, heavy] * np.sign(raw[:, heavy].mean()), 3),
        "wave": rounded((raw - raw.mean(axis=0))[:, raw.var(axis=0).argmax()], 3),
        "hz": rounded(freqs[1:181], 1), "spec": rounded(100 * p[0][1:181] / p[0][1:181].max(), 1),
        "power": round(float(row["power"]), 4), "freq": round(float(row["freq"]), 1),
        "impulse": round(float(row["impulse"]), 1), "touches": int(row["touches"]), "rule": row["rule"],
    }


def typical_touch(trials, scenario):
    """The movement around the touch whose jump is the median of its scenario."""
    found = []
    for trial in (tr for tr in trials if tr.meta["scenario"] == scenario):
        t, m = trial.acc["t"].to_numpy(), s.movement(s.axes(trial))
        found += [(s.impulse_ratio(t, m, x), x, t, m) for x in s.touch_times(trial, rules.TOUCH_MARGIN_S)]
    ratio, x, t, m = sorted(found, key=lambda f: f[0])[len(found) // 2]
    near = (t >= x - 0.6) & (t <= x + 0.3)
    return {"t": rounded((t[near] - x) * 1e3, 0), "m": rounded(m[near], 3), "ratio": round(float(ratio), 1)}


def coincidences(trials, scenario, k):
    """Pieces of 200 ms with a touch and with a jump, and how often they match by pure luck."""
    pairs = []
    for trial in (tr for tr in trials if tr.meta["scenario"] == scenario):
        t, m = trial.acc["t"].to_numpy(), s.movement(s.axes(trial))
        touches = trial.touches.loc[trial.touches["action"] == "down", "t"].to_numpy()
        pairs.append(s.impulse_bins(t, m, touches, MI_STEP_S, k))
    rng = np.random.default_rng(0)
    luck = [sum(int((np.roll(a, rng.integers(5, len(a) - 5)) & b).sum()) for a, b in pairs)
            for _ in range(SHIFTS)]
    touched, hit = (np.concatenate([p[i] for p in pairs]) for i in (0, 1))
    result = {"pieces": len(touched), "touched": int(touched.sum()), "hit": int(hit.sum()),
              "both": int((touched & hit).sum()), "luck_median": int(np.median(luck)), "luck_max": max(luck)}
    print(scenario, result)
    return {**result, "rows": [["".join(map(str, x)) for x in pair] for pair in pairs]}


def main():
    th = rules.load_thresholds()
    design = usable_trials(ROOT / "data/raw/design", NOTES, CORRECTIONS)
    evaluation = usable_trials(ROOT / "data/raw/eval", NOTES, CORRECTIONS)

    win = pd.concat([rules.features(tr).assign(scenario=tr.meta["scenario"]) for tr in design])
    ratios = {name: [] for name in TOUCHED}
    for trial in design:
        if trial.meta["scenario"] in ratios:
            t, m = trial.acc["t"].to_numpy(), s.movement(s.axes(trial))
            ratios[trial.meta["scenario"]] += [s.impulse_ratio(t, m, x)
                                               for x in s.touch_times(trial, rules.TOUCH_MARGIN_S)]
    data = {
        "th": {"k": th["k"], "p0": th["p0"], "f0": th["f0"]},
        "windows": {name: typical_window(evaluation, name, th) for name in rules.HUMAN},
        "touch": {name: typical_touch(evaluation, name) for name in TOUCHED},
        # Each design window: frequency, power, person (1/0), already decided by rule 1 (1/0).
        "map": [[round(r.freq, 1), float(f"{r.power:.3g}"), int(rules.HUMAN[r.scenario]),
                 int(r.impulse >= th["k"])] for r in win.itertuples()],
        "null": rounded(sorted(null_impulses(design, np.random.default_rng(0))), 2),
        "jumps": {name: rounded(sorted(x), 2) for name, x in ratios.items()},
        "luck": {name: coincidences(evaluation, name, th["k"]) for name in TOUCHED},
    }
    OUT.write_text("// Written by analysis/steps_data.py\nconst DATA = " + json.dumps(data, separators=(",", ":")) + ";\n")
    print(OUT.stat().st_size, {n: (w["rule"], w["power"], w["freq"], w["impulse"]) for n, w in data["windows"].items()})


if __name__ == "__main__":
    main()
