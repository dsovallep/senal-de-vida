import sys
from pathlib import Path

import numpy as np
import pandas as pd
import pytest

sys.path.insert(0, str(Path(__file__).parents[1]))
from campaign import warnings
from trials import Trial


def trial(scenario="quieto_mesa", touches=0, seconds=30, hz=200, dropped=0):
    t = np.arange(0, seconds, 1 / hz)
    acc = pd.DataFrame({"t": t, "arrival_t": t, "x": 0.0, "y": 0.0, "z": 9.8})
    at = np.linspace(1, 20, touches)
    touch = pd.DataFrame({"t": at, "arrival_t": at, "action": ["down"] * touches})
    meta = {"scenario": scenario, "duration_s": 30, "dropped": dropped,
            "clock_offset_start_ns": 0, "clock_offset_end_ns": 0}
    return Trial(meta, acc, touch)


def test_a_clean_trial_has_no_warnings():
    assert warnings(trial()) == []
    assert warnings(trial("mesa_toques", touches=18)) == []


@pytest.mark.parametrize("bad, text", [
    (dict(touches=1), "no deberían"),
    (dict(scenario="mano_toques", touches=3), "solo 3 toques"),
    (dict(seconds=20), "solo dura"),
    (dict(hz=100), "frecuencia"),
    (dict(dropped=2), "perdidas"),
])
def test_each_mistake_is_reported(bad, text):
    assert text in " ".join(warnings(trial(**bad)))


def test_a_gap_is_reported():
    tr = trial()
    tr.acc = tr.acc.drop(index=range(1000, 1004))
    assert "hueco" in " ".join(warnings(tr))
