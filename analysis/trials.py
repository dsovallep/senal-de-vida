"""Load the trials recorded by the app and put every sensor on the same clock."""

import csv
import json
from dataclasses import dataclass
from pathlib import Path

import numpy as np
import pandas as pd


@dataclass
class Trial:
    meta: dict
    acc: pd.DataFrame      # t (s), x, y, z, arrival_t (s)
    touches: pd.DataFrame  # t (s), action, pointer_id, x, y, pressure, size, arrival_t (s)


def load_trial(folder, corrections_csv=None):
    """Read one trial. [corrections_csv] fixes trials saved under the wrong scenario name."""
    folder = Path(folder)
    meta = json.loads((folder / "meta.json").read_text())
    if corrections_csv is not None:
        meta["scenario"] = corrected_scenario(folder.name, meta["scenario"], corrections_csv)
    acc = pd.read_csv(folder / "acc.csv")
    touches = pd.read_csv(folder / "touch.csv")
    if len(acc) < 2:
        raise ValueError(f"{folder.name}: not enough accelerometer samples")

    # Time zero is the first accelerometer sample. Subtract integers first to keep full precision.
    t0 = int(acc["sensor_ns"].iloc[0])
    offset = int(meta["clock_offset_start_ns"])  # moves touch times to the sensor clock
    acc["t"] = (acc["sensor_ns"] - t0) / 1e9
    acc["arrival_t"] = (acc["arrival_ns"] - t0) / 1e9
    touches["t"] = (touches["event_ns"] + offset - t0) / 1e9
    touches["arrival_t"] = (touches["arrival_ns"] + offset - t0) / 1e9
    return Trial(meta, acc, touches)


def corrected_scenario(trial_id, scenario, corrections_csv):
    """The scenario actually recorded. The app's name is kept in meta.json; nothing is edited."""
    with open(corrections_csv, newline="") as f:
        for row in csv.DictReader(f):
            if row["id"] == trial_id:
                return row["escenario"]
    return scenario


def usable_trials(phase_dir, notes_csv, corrections_csv):
    """Every trial of a phase marked "buena", with corrected scenarios, in time order."""
    folders = sorted(Path(phase_dir).glob("*_r*_*"), key=lambda f: f.name.rsplit("_", 1)[1])
    return [load_trial(f, corrections_csv) for f in folders if trial_status(f, notes_csv) == "buena"]


def trial_status(folder, notes_csv):
    """"buena", "parcial", "descartada" or "sin revisar".

    The app saves its verdict in review.json. The notes file holds problems noticed later (or
    recorded before the app could ask), so it wins.
    """
    folder = Path(folder)
    with open(notes_csv, newline="") as f:
        for row in csv.DictReader(f):
            if row["id"] == folder.name:
                return row["estado"]
    review = folder / "review.json"
    if not review.exists():
        return "sin revisar"
    return {"good": "buena", "discarded": "descartada"}[json.loads(review.read_text())["verdict"]]


def timing_report(trial):
    """Numbers that tell whether the recording can be trusted. Times in milliseconds."""
    dt = np.diff(trial.acc["t"]) * 1e3
    acc_delay = (trial.acc["arrival_t"] - trial.acc["t"]) * 1e3
    touch_delay = (trial.touches["arrival_t"] - trial.touches["t"]) * 1e3
    drift = trial.meta["clock_offset_end_ns"] - trial.meta["clock_offset_start_ns"]
    return {
        "samples": len(trial.acc),
        "dropped": trial.meta["dropped"],
        "mean_hz": 1e3 / dt.mean(),
        "dt_std_ms": dt.std(),
        "dt_min_ms": dt.min(),
        "dt_max_ms": dt.max(),
        "acc_delay_median_ms": float(np.median(acc_delay)),
        "acc_delay_min_ms": float(acc_delay.min()),
        "touches_down": int((trial.touches["action"] == "down").sum()),
        "touch_delay_median_ms": float(touch_delay.median()) if len(touch_delay) else float("nan"),
        "clock_drift_ms": drift / 1e6,
    }


if __name__ == "__main__":
    import sys

    for folder in sys.argv[1:]:
        print(folder)
        for key, value in timing_report(load_trial(folder)).items():
            print(f"  {key:24} {value:.3f}" if isinstance(value, float) else f"  {key:24} {value}")
