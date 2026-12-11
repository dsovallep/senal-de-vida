import sys
from pathlib import Path

import numpy as np
import pandas as pd
import pytest

sys.path.insert(0, str(Path(__file__).parents[1]))
import rules
import signals as s
from evaluate import wilson
from test_campaign import trial

TH = {"k": 6.0, "p0": 0.01, "f0": 36.0}


def windows(**columns):
    return pd.DataFrame(columns)


def test_each_rule_decides_its_case():
    win = rules.classify(windows(impulse=[20.0, 0.0, 0.0, 0.0], power=[0.001, 0.001, 5.0, 5.0],
                                 freq=[70.0, 5.0, 5.0, 70.0]), TH)
    assert win["rule"].tolist() == ["R1", "R2", "R3", "R4"]
    assert win["human"].tolist() == [True, False, True, False]


def test_a_touch_without_impulse_is_not_enough():
    win = rules.classify(windows(impulse=[3.0], power=[0.001], freq=[70.0]), TH)
    assert win["rule"].tolist() == ["R2"]


def test_a_recording_is_human_from_half_of_its_windows():
    assert rules.verdict(pd.DataFrame({"human": [True, False]}))
    assert not rules.verdict(pd.DataFrame({"human": [True, False, False]}))


def test_features_find_the_touch_impulse_and_the_window():
    tr = trial("mesa_toques", touches=0)
    tr.acc["x"] = 0.01 * np.random.default_rng(0).standard_normal(len(tr.acc))
    tr.acc.loc[tr.acc["t"].between(5.0, 5.004), "x"] += 2.0  # a tap at 5 s
    tr.touches = pd.DataFrame({"t": [5.0], "arrival_t": [5.0], "action": ["down"]})
    win = rules.features(tr)
    assert len(win) == 15
    assert win.loc[2, "touches"] == 1 and win["touches"].sum() == 1
    assert win.loc[2, "impulse"] > 10 and win.drop(index=2)["impulse"].eq(0).all()


def test_mutual_information():
    x = np.array([0, 0, 1, 1] * 25)
    assert s.mutual_information(x, x) == pytest.approx(1.0)
    assert s.mutual_information(x, np.array([0, 1] * 50)) == pytest.approx(0.0)
    assert s.mutual_information(x, 1 - x) == pytest.approx(1.0)


def test_impulse_bins_mark_the_touch_and_the_hit():
    t = np.arange(0, 10, 0.005)
    m = np.full(len(t), 0.05)
    m[(t >= 4.08) & (t < 4.09)] = 2.0  # mid-bin, away from float edges
    touched, hit = s.impulse_bins(t, m, np.array([4.1]), 0.2, k=6)
    assert touched.sum() == 1 and hit.sum() == 1
    assert touched.argmax() == hit.argmax()


def test_wilson_interval():
    low, high = wilson(5, 5)
    assert low == pytest.approx(0.566, abs=1e-3) and high == 1.0
    low, high = wilson(0, 10)
    assert low == 0.0 and high == pytest.approx(0.278, abs=1e-3)
