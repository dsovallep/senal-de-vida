import json
import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).parents[1]))
from trials import load_trial, timing_report, trial_status

T0 = 1_683_366_833_969_069  # realistic size: more than 19 days in nanoseconds
OFFSET = 900_000_000_000_000


@pytest.fixture
def folder(tmp_path):
    rows = [f"{T0 + i * 5_000_000},{T0 + i * 5_000_000 + 2_000_000},0.0,0.0,9.8" for i in range(201)]
    (tmp_path / "acc.csv").write_text("sensor_ns,arrival_ns,x,y,z\n" + "\n".join(rows))
    touch = T0 - OFFSET + 500_000_000  # half a second in, on the touch clock
    (tmp_path / "touch.csv").write_text(
        "event_ns,arrival_ns,action,pointer_id,x,y,pressure,size\n"
        f"{touch},{touch + 8_000_000},down,0,1,1,1,1\n"
    )
    (tmp_path / "meta.json").write_text(json.dumps(
        {"dropped": 0, "clock_offset_start_ns": OFFSET, "clock_offset_end_ns": OFFSET + 1000}))
    return tmp_path


def test_touch_lands_on_the_sensor_clock(folder):
    assert load_trial(folder).touches["t"].iloc[0] == pytest.approx(0.5, abs=1e-9)


def test_timing_report(folder):
    r = timing_report(load_trial(folder))
    assert r["mean_hz"] == pytest.approx(200, abs=1e-6)
    assert r["acc_delay_median_ms"] == pytest.approx(2, abs=1e-6)
    assert r["touch_delay_median_ms"] == pytest.approx(8, abs=1e-6)
    assert r["touches_down"] == 1


def test_a_trial_without_touches_still_works(folder):
    p = folder / "touch.csv"
    p.write_text(p.read_text().splitlines()[0] + "\n")
    assert timing_report(load_trial(folder))["touches_down"] == 0


def test_a_recording_that_is_too_short_is_rejected(folder):
    p = folder / "acc.csv"
    p.write_text("\n".join(p.read_text().splitlines()[:2]) + "\n")
    with pytest.raises(ValueError, match="not enough"):
        load_trial(folder)


@pytest.fixture
def notes(tmp_path_factory):
    p = tmp_path_factory.mktemp("notes") / "descartadas.csv"
    p.write_text("id,estado,motivo\n")
    return p


def test_status_comes_from_the_app(folder, notes):
    assert trial_status(folder, notes) == "sin revisar"
    (folder / "review.json").write_text('{"verdict": "good"}')
    assert trial_status(folder, notes) == "buena"
    (folder / "review.json").write_text('{"verdict": "discarded", "reason": "cable", "note": ""}')
    assert trial_status(folder, notes) == "descartada"


def test_a_later_note_wins_over_the_app(folder, notes):
    (folder / "review.json").write_text('{"verdict": "good"}')
    notes.write_text(f'id,estado,motivo\n{folder.name},parcial,"Se detuvo, casi al final"\n')
    assert trial_status(folder, notes) == "parcial"
