"""Draw the pilot figures. Run from the repository root: python analysis/pilot_figures.py"""

from pathlib import Path

import matplotlib.pyplot as plt
import numpy as np

import signals as s
from trials import load_trial, timing_report, trial_status

ROOT = Path(__file__).parents[1]
PILOT = ROOT / "data/raw/pilot"
NOTES = ROOT / "data/descartadas.csv"
OUT = ROOT / "docs/figuras/piloto"

BLUE, ORANGE, INK, MUTED, GRID = "#257de0", "#f47230", "#191919", "#666666", "#e7e7e7"
LABELS = {
    "quieto_mesa": "Quieto en la mesa",
    "vibra_celular": "Junto a otro celular vibrando",
    "vibra_parlante": "Sobre un parlante (70 Hz)",
    "mano_toques": "En la mano, tocando",
    "mano_sin_toques": "En la mano, sin tocar",
    "mesa_toques": "En la mesa, tocando",
    "bolsillo_caminando": "En el bolsillo, caminando",
}
TOUCHED = ["mesa_toques", "mano_toques"]
MOVEMENT = "Movimiento (m/s²)"

plt.rcParams.update({
    "font.size": 10, "text.color": INK, "axes.labelcolor": MUTED, "xtick.color": MUTED,
    "ytick.color": MUTED, "axes.edgecolor": "#c2c2c2", "axes.spines.top": False,
    "axes.spines.right": False, "axes.grid": True, "grid.color": GRID, "axes.axisbelow": True,
    "axes.titlelocation": "left", "axes.titlesize": 11, "lines.linewidth": 1.5,
    "legend.frameon": False, "figure.constrained_layout.use": True,
})


def load_pilot():
    trials = {}
    for folder in sorted(PILOT.glob("pilot_*")):
        if trial_status(folder, NOTES) == "descartada":
            continue
        trial = load_trial(folder)
        scenario = trial.meta["scenario"]
        if scenario in trials:
            raise ValueError(f"more than one usable pilot trial for {scenario}")
        trials[scenario] = trial
    return trials


def save(fig, name):
    OUT.mkdir(parents=True, exist_ok=True)
    fig.savefig(OUT / f"{name}.png", dpi=150)
    plt.close(fig)


def sampling(trials):
    trial = trials["mesa_toques"]
    t, m = trial.acc["t"].to_numpy(), s.movement(s.axes(trial))
    touch = s.touch_times(trial)[0]
    near = (t > touch - 0.1) & (t < touch + 0.1)
    fig, (left, right) = plt.subplots(1, 2, figsize=(10, 3.4))
    left.plot((t[near] - touch) * 1e3, m[near], "-o", color=BLUE, markersize=5)
    left.axvline(0, color=ORANGE)
    left.annotate("hora del toque", (0, m[near].max()), (4, 0), textcoords="offset points",
                  color=INK)
    left.set(title="Un golpe real: cada punto es una muestra", xlabel="Tiempo (ms)", ylabel=MOVEMENT)

    fs = timing_report(trial)["mean_hz"]
    false_hz = 50.0  # strongest peak next to the vibrating phone
    real_hz = fs - false_hz
    samples, fine = np.arange(13) / fs, np.linspace(0, 12 / fs, 1000)
    # At this rate both waves go through exactly the same points when their phases are opposite.
    right.plot(fine * 1e3, np.sin(2 * np.pi * real_hz * fine), color=ORANGE, lw=1,
               label=f"{real_hz:.1f} Hz".replace(".", ","))
    right.plot(fine * 1e3, -np.sin(2 * np.pi * false_hz * fine), color=BLUE,
               label=f"{false_hz:.1f} Hz".replace(".", ","))
    right.plot(samples * 1e3, np.sin(2 * np.pi * real_hz * samples), "o", color=INK,
               label="Muestras", markersize=6)
    right.set(title="Dos ondas distintas, las mismas muestras", xlabel="Tiempo (ms)",
              ylabel="Amplitud", ylim=(-1.1, 1.6))
    right.legend(loc="upper center", ncols=3)
    save(fig, "0_muestreo")


def signal_with_touches(trials):
    names = ["quieto_mesa"] + TOUCHED
    fig, axs = plt.subplots(3, 1, figsize=(10, 6.2), sharex=True, sharey=True)
    for ax, name in zip(axs, names):
        trial = trials[name]
        ax.plot(trial.acc["t"], s.movement(s.axes(trial)), color=BLUE, lw=0.9)
        down = trial.touches.loc[trial.touches["action"] == "down", "t"]
        ax.plot(down, np.full(len(down), 0.01), "|", color=ORANGE, markersize=14,
                markeredgewidth=2, label="Toque")
        ax.set(title=f"{LABELS[name]} ({len(down)} toques)", ylabel=MOVEMENT, yscale="log")
    axs[1].legend(loc="upper right", bbox_to_anchor=(1, 1.22))
    axs[-1].set(xlabel="Tiempo (s)", xlim=(0, 30))
    save(fig, "1_senal_y_toques")


def touch_average(trials):
    lags = np.arange(-0.5, 0.5001, 0.005)
    fig, axs = plt.subplots(1, 2, figsize=(10, 3.4))
    for ax, name in zip(axs, TOUCHED):
        trial = trials[name]
        t, m = trial.acc["t"].to_numpy(), s.movement(s.axes(trial))
        rows = s.around_touches(t, m, s.touch_times(trial), lags)
        ax.plot(lags * 1e3, rows.T, color="#c2c2c2", lw=0.6)
        ax.plot([], [], color="#c2c2c2", lw=0.6, label="Cada toque")
        ax.plot(lags * 1e3, rows.mean(axis=0), color=BLUE, lw=2, label="Promedio")
        ax.axvline(0, color=ORANGE, label="Hora del toque")
        ax.set(title=f"{LABELS[name]} (n = {len(rows)})", xlabel="Tiempo desde el toque (ms)",
               ylabel=MOVEMENT)
        ax.legend()
    save(fig, "2_promedio_por_toque")


def lag_curve(trials, step=0.01, max_s=1.0):
    max_lag = round(max_s / step)
    lags = np.arange(-max_lag, max_lag + 1) * step
    rng = np.random.default_rng(0)
    fig, axs = plt.subplots(1, 2, figsize=(10, 3.4), sharey=True)
    for ax, name in zip(axs, TOUCHED):
        trial = trials[name]
        t, m = trial.acc["t"].to_numpy(), s.movement(s.axes(trial))
        touched, mean = s.bin_series(t, m, s.touch_times(trial), step)
        r = s.lag_correlation(touched, mean, max_lag)
        control = s.shifted_control(touched, mean, max_lag, rng)
        ax.axhspan(-1, np.percentile(control, 99), color=GRID, lw=0)
        ax.annotate("99 % de los controles\nquedan debajo", (-0.97, np.percentile(control, 99)), (0, 3),
                    textcoords="offset points", color=MUTED, fontsize=9)
        ax.plot(lags, r, color=BLUE, lw=2)
        best = r.argmax()
        ax.plot(lags[best], r[best], "o", color=BLUE, markersize=8, markeredgecolor="white")
        ax.annotate(f"r = {r[best]:.2f} a {lags[best] * 1e3:.0f} ms".replace(".", ","),
                    (lags[best], r[best]), (10, -2), textcoords="offset points")
        ax.set(title=LABELS[name], xlabel="Desfase (s)", xlim=(-max_s, max_s), ylim=(-0.3, 0.75))
        print(f"{name}: r={r[best]:.3f} lag={lags[best] * 1e3:.0f} ms "
              f"control p99={np.percentile(control, 99):.3f} max={control.max():.3f}")
    axs[0].set_ylabel("Correlación (r)")
    save(fig, "3_curva_de_desfase")


def spectra(trials):
    fig, axs = plt.subplots(2, 4, figsize=(13, 5.6), sharex=True, sharey=True)
    for ax, (name, label) in zip(axs.flat, LABELS.items()):
        trial = trials[name]
        fs = timing_report(trial)["mean_hz"]
        w = s.windows(s.axes(trial), fs)
        f, p = s.spectrum(w, fs)
        mean = p.mean(axis=0)
        human = trial.meta["manipulated"]
        shown = f >= s.MIN_HZ
        ax.plot(f[shown], mean[shown], color=BLUE if human else ORANGE)
        ax.set(title=label, yscale="log", xlim=(0, fs / 2))
        print(f"{name}: power median={np.median(s.power(w)):.4f} min={s.power(w).min():.4f} "
              f"max={s.power(w).max():.4f} dominant {np.sort(s.dominant_hz(f, p)).round(1)}")
    last = axs.flat[-1]
    last.axis("off")
    last.plot([], [], color=BLUE, label="Con manipulación")
    last.plot([], [], color=ORANGE, label="Sin manipulación")
    last.legend(loc="center")
    axs[0, 3].tick_params(labelbottom=True)
    fig.supxlabel("Frecuencia (Hz)", color=MUTED, fontsize=10)
    fig.supylabel("Densidad de potencia ((m/s²)²/Hz)", color=MUTED, fontsize=10)
    save(fig, "4_espectros")


if __name__ == "__main__":
    pilot = load_pilot()
    for figure in (sampling, signal_with_touches, touch_average, lag_curve, spectra):
        figure(pilot)
