"""Turn accelerometer samples and touches into the quantities the project compares."""

import numpy as np

WINDOW_S = 2.0
BASELINE_SAMPLES = 51  # about a quarter of a second
MIN_HZ = 0.5           # below this, a 2 s window cannot tell movement from its own mean


def axes(trial):
    return trial.acc[["x", "y", "z"]].to_numpy(float)


def movement(a):
    """Fast movement: size of the acceleration once each axis loses its local average.

    The local average holds gravity and slow tilts, so what is left is mostly bumps.
    """
    half = BASELINE_SAMPLES // 2
    padded = np.pad(a, ((half, half), (0, 0)), mode="edge")
    kernel = np.ones(BASELINE_SAMPLES) / BASELINE_SAMPLES
    baseline = np.column_stack([np.convolve(padded[:, i], kernel, "valid") for i in range(a.shape[1])])
    return np.sqrt(((a - baseline) ** 2).sum(axis=1))


def touch_times(trial, margin_s=1.0):
    """Start of each touch, leaving out those too close to the edges to look around them."""
    t = trial.touches.loc[trial.touches["action"] == "down", "t"].to_numpy()
    return t[(t > margin_s) & (t < trial.acc["t"].iloc[-1] - margin_s)]


def around_touches(t, m, touches, lags):
    """One row per touch: the movement at each lag. Positive lag means after the touch."""
    return np.array([np.interp(touch + lags, t, m) for touch in touches])


def impulse_ratio(t, m, touch):
    """Peak within 100 ms of the touch, compared with the calm of the 500 ms before."""
    peak = m[(t >= touch - 0.1) & (t <= touch + 0.1)].max()
    return peak / np.median(m[(t >= touch - 0.6) & (t < touch - 0.1)])


def lag_correlation(touch, m, max_lag):
    """Pearson correlation between two equally long series for lags -max_lag..max_lag.

    A positive lag means the movement comes after the touch.
    """
    n = len(touch)
    r = []
    for k in range(-max_lag, max_lag + 1):
        a = touch[max(0, -k):n - max(0, k)]
        b = m[max(0, k):n - max(0, -k)]
        r.append(0.0 if a.std() == 0 or b.std() == 0 else np.corrcoef(a, b)[0, 1])
    return np.array(r)


def shifted_control(touch, m, max_lag, rng, rounds=1000):
    """Highest correlation over all lags when the touches are moved to a wrong place in time.

    Each round slides every touch by the same amount (wrapping around the end), which keeps their
    rhythm but breaks any real match. The slide is larger than every lag tried, in both directions.
    """
    shifts = rng.integers(2 * max_lag, len(touch) - 2 * max_lag, rounds)
    return np.array([lag_correlation(np.roll(touch, s), m, max_lag).max() for s in shifts])


def bin_series(t, m, touches, step):
    """Mean movement and whether a touch started (0 or 1) in each time bin of [step] seconds."""
    n = int(t[-1] // step)
    index = (t // step).astype(int)
    keep = index < n
    count = np.bincount(index[keep], minlength=n)
    if (count == 0).any():
        raise ValueError("a time bin has no samples: use longer bins")
    mean = np.bincount(index[keep], weights=m[keep], minlength=n) / count
    touched = np.zeros(n)
    touched[[int(x // step) for x in touches if x // step < n]] = 1
    return touched, mean


def windows(a, fs):
    """Consecutive 2 s windows with the mean of each axis removed."""
    n = int(round(WINDOW_S * fs))
    cut = a[:len(a) // n * n].reshape(-1, n, a.shape[1])
    return cut - cut.mean(axis=1, keepdims=True)


def power(w):
    """Mean power of each window, summed over the axes."""
    return (w ** 2).sum(axis=2).mean(axis=1)


def spectrum(w, fs):
    """Frequencies and power density of each window, summed over the axes ((m/s²)²/Hz)."""
    n = w.shape[1]
    hann = np.hanning(n)
    p = (np.abs(np.fft.rfft(w * hann[None, :, None], axis=1)) ** 2).sum(axis=2)
    p *= 2 / (fs * (hann ** 2).sum())  # the factor 2 counts the mirrored negative frequencies
    p[:, 0] /= 2
    if n % 2 == 0:
        p[:, -1] /= 2
    return np.fft.rfftfreq(n, 1 / fs), p


def dominant_hz(freqs, p):
    allowed = freqs >= MIN_HZ
    return freqs[allowed][p[:, allowed].argmax(axis=1)]


def impulse_bins(t, m, touches, step, k, start=0.6):
    """Cut time into bins of [step] seconds and mark two things in each one (0 or 1).

    touched: a touch started in the bin. hit: the movement peak in the bin is at least [k] times
    the median of the 500 ms before the bin (the same impulse test as impulse_ratio).
    The first bin begins at [start] so that every bin has 500 ms of history.
    """
    edges = np.arange(start, t[-1] - step, step)
    touched = np.array([((touches >= a) & (touches < a + step)).any() for a in edges], int)
    hit = np.array([m[(t >= a) & (t < a + step)].max() >= k * np.median(m[(t >= a - 0.5) & (t < a)])
                    for a in edges], int)
    return touched, hit


def entropy(p):
    """Entropy in bits of a probability table of any shape."""
    p = np.asarray(p, float).ravel()
    p = p[p > 0]
    return float(-(p * np.log2(p)).sum())


def mutual_information(x, y):
    """I(X;Y) in bits for two 0/1 series, from their 2x2 table of frequencies."""
    table = np.histogram2d(x, y, bins=2, range=[[0, 1], [0, 1]])[0] / len(x)
    return entropy(table.sum(axis=1)) + entropy(table.sum(axis=0)) - entropy(table)
