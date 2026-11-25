import sys
from pathlib import Path

import numpy as np
import pytest

sys.path.insert(0, str(Path(__file__).parents[1]))
import signals as s

FS = 200.0
T = np.arange(0, 30, 1 / FS)


def tone(hz, axis=0, amplitude=1.0):
    a = np.zeros((len(T), 3))
    a[:, axis] = amplitude * np.sin(2 * np.pi * hz * T)
    a[:, 2] += 9.8
    return a


def test_movement_ignores_gravity():
    assert s.movement(tone(0)).max() == pytest.approx(0, abs=1e-9)


@pytest.mark.parametrize("axis", [0, 1, 2])
def test_movement_is_seen_on_every_axis(axis):
    a = tone(0)
    a[3000, axis] += 2
    m = s.movement(a)
    assert m.argmax() == 3000
    assert m[3000] == pytest.approx(2 * 50 / 51)


def test_power_of_a_tone():
    assert s.power(s.windows(tone(20), FS)) == pytest.approx(0.5)


@pytest.mark.parametrize("hz", [1, 10, 70])
def test_dominant_frequency(hz):
    f, p = s.spectrum(s.windows(tone(hz), FS), FS)
    assert (s.dominant_hz(f, p) == hz).all()


def test_the_spectrum_adds_up_to_the_power():
    w = s.windows(tone(20, amplitude=3), FS)
    f, p = s.spectrum(w, FS)
    assert p.sum(axis=1) * (f[1] - f[0]) == pytest.approx(s.power(w), rel=1e-6)


def test_a_tone_above_half_the_rate_shows_up_at_a_false_frequency():
    f, p = s.spectrum(s.windows(tone(150), FS), FS)
    assert (s.dominant_hz(f, p) == 50).all()


def test_lag_sign_movement_after_the_touch_is_positive():
    touch = np.zeros(500)
    touch[[100, 230, 310]] = 1
    r = s.lag_correlation(touch, np.roll(touch, 3), 10)
    assert r.argmax() - 10 == 3
    assert r.max() == pytest.approx(1)


def test_shifted_control_stays_below_a_real_match():
    rng = np.random.default_rng(0)
    touch = (rng.random(1500) < 0.02).astype(float)
    control = s.shifted_control(touch, touch + rng.normal(0, 0.1, 1500), 50, rng, rounds=50)
    assert control.max() < 0.5


def test_bins_count_touches_and_average_movement():
    touched, mean = s.bin_series(T, np.full(len(T), 2.0), [0.05, 1.01], 0.02)
    assert list(np.flatnonzero(touched)) == [2, 50]
    assert mean == pytest.approx(2)


def test_impulse_ratio():
    m = np.ones(len(T))
    m[(T > 9.99) & (T < 10.01)] = 8
    assert s.impulse_ratio(T, m, 10.0) == pytest.approx(8)
