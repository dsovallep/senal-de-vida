"""Draw the figures of the slides, from the same recordings as the article.

Run from the repository root: python docs/presentacion/figuras.py
Colors as in the app: orange = a person (and each touch), blue = nobody (and the movement).
"""

import json
import sys
from pathlib import Path

import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
from PIL import Image, ImageDraw

ROOT = Path(__file__).parents[2]
sys.path.insert(0, str(ROOT / "analysis"))
import rules  # noqa: E402
import signals as s  # noqa: E402
from design import CORRECTIONS, NOTES  # noqa: E402
from trials import timing_report, usable_trials  # noqa: E402

OUT = Path(__file__).parent / "fig"
NAVY, BLUE, ORANGE, GREY = "#04204b", "#2a80e2", "#e86a12", "#5b6b85"
plt.rcParams.update({"font.size": 17, "font.family": "Arial", "axes.grid": False, "text.color": NAVY,
                     "axes.labelcolor": GREY, "xtick.color": GREY, "ytick.color": GREY,
                     "axes.edgecolor": "#b8c4d6", "figure.constrained_layout.use": True})


def save(fig, name):
    fig.savefig(OUT / f"{name}.png", dpi=200)
    plt.close(fig)


def of(trials, scenario):
    return [tr for tr in trials if tr.meta["scenario"] == scenario]


def touch(trials):
    """Every touch on the table lined up at 0 ms: the jump is there every time."""
    lags = np.arange(-0.4, 0.4001, 0.005)
    rows = np.vstack([s.around_touches(tr.acc["t"].to_numpy(), s.movement(s.axes(tr)),
                                       s.touch_times(tr), lags) for tr in of(trials, "mesa_toques")])
    fig, ax = plt.subplots(figsize=(8.6, 5))
    ax.plot(lags * 1e3, np.median(rows, axis=0), color=BLUE, lw=4)
    ax.fill_between(lags * 1e3, *np.percentile(rows, [25, 75], axis=0), color=BLUE, alpha=0.2, lw=0)
    ax.axvline(0, color=ORANGE, lw=3)
    top = np.percentile(rows, 75, axis=0).max() * 1.12
    ax.text(14, top * 0.93, "el toque", color=ORANGE, weight="bold")
    ax.text(-390, top * 0.16, "el movimiento", color=BLUE, weight="bold")
    ax.set(xlabel="Tiempo desde el toque (milisegundos)", ylabel="Movimiento (m/s²)",
           xlim=(-400, 400), ylim=(0, top))
    save(fig, "toque")
    print(f"toque: mediana y mitad central de {len(rows)} toques en la mesa (evaluación)")


def measures(trials):
    """One small drawing per measure, each from a real recording."""
    def piece(name, start, length):
        tr = of(trials, name)[0]
        t = tr.acc["t"].to_numpy()
        inside = (t >= start) & (t < start + length)
        return t[inside] - start, s.axes(tr)[inside], s.movement(s.axes(tr))[inside]

    def strongest(a):
        a = a - a.mean(axis=0)
        return a[:, a.var(axis=0).argmax()]

    def panel(name, draw):
        fig, ax = plt.subplots(figsize=(4.6, 2.5))
        draw(ax)
        ax.axis("off")
        save(fig, name)

    def force(ax):
        for scenario, color, shift in (("bolsillo_caminando", ORANGE, 0), ("quieto_mesa", BLUE, -22)):
            t, a, _ = piece(scenario, 10, 2)
            ax.plot(t, strongest(a) + shift, color=color, lw=2.5)
        ax.text(0, 14, "caminando", color=ORANGE, weight="bold")
        ax.text(0, -19, "quieto", color=BLUE, weight="bold")
        ax.set_ylim(-25, 19)

    def speed(ax):
        """Left: the movement. Right: the towers that Fourier makes with it (up to 90 Hz)."""
        for scenario, color, shift in (("mano_sin_toques", ORANGE, 0), ("vibra_parlante", BLUE, -3.2)):
            t, a, _ = piece(scenario, 10, 0.6)
            wave = strongest(a)
            ax.plot(t, wave / np.abs(wave).max() + shift, color=color, lw=2.5)
            fs = timing_report(of(trials, scenario)[0])["mean_hz"]
            freqs, p = s.spectrum(s.windows(piece(scenario, 10, 2.1)[1], fs), fs)
            shown = (freqs >= s.MIN_HZ) & (freqs <= 90)
            ax.bar(0.72 + freqs[shown] / 90 * 0.38, 1.9 * p[0][shown] / p[0][shown].max(), 0.009,
                   bottom=shift - 0.95, color=color)
            ax.plot([0.72, 1.1], [shift - 0.95] * 2, color=GREY, lw=1.5)
        ax.text(0, 1.3, "una mano: lento", color=ORANGE, weight="bold")
        ax.text(0, -1.95, "un parlante: rápido", color=BLUE, weight="bold")
        ax.set_ylim(-4.4, 2)

    def knock(ax):
        tr = of(trials, "mesa_toques")[0]
        t, m = tr.acc["t"].to_numpy(), s.movement(s.axes(tr))
        ratios = [(s.impulse_ratio(t, m, x), x) for x in s.touch_times(tr)]
        x = sorted(ratios)[len(ratios) // 2][1]  # a typical touch, not the best one
        near = (t > x - 0.6) & (t < x + 0.3)
        ax.axvline(0, color=ORANGE, lw=3)
        ax.plot(t[near] - x, m[near], color=BLUE, lw=2.5)
        ax.text(-0.6, m[near].max() * 0.2, "la calma", color=BLUE, weight="bold")
        ax.text(0.03, m[near].max() * 0.9, "la sacudida", color=ORANGE, weight="bold")

    panel("fuerza", force)
    panel("rapidez", speed)
    panel("golpe", knock)


def rule_map(trials):
    """The design windows on the map of power and frequency, with the frozen limits."""
    th = json.loads((ROOT / "analysis/reglas.json").read_text())
    win = pd.concat([rules.features(tr).assign(scenario=tr.meta["scenario"]) for tr in trials])
    fig, ax = plt.subplots(figsize=(8.2, 6))
    # Orange dots among the fast ones are touches on the table: question 1 catches them first.
    for label, names, color, face in (
            ("Nadie", [n for n, human in rules.HUMAN.items() if not human], BLUE, BLUE),
            ("Persona", ["mano_toques", "mano_sin_toques", "bolsillo_caminando"], ORANGE, ORANGE),
            ("Persona tocando en la mesa (pregunta 1)", ["mesa_toques"], ORANGE, "none")):
        group = win[win["scenario"].isin(names)]
        ax.scatter(group["freq"], group["power"], s=42, edgecolors=color, facecolors=face, alpha=0.65, label=label)
    ax.axhline(th["p0"], color=NAVY, lw=2)
    ax.plot([th["f0"]] * 2, [th["p0"], 200], color=NAVY, lw=2)
    for x, y, text in ((1.05, 50, "LENTO → persona"), (39, 50, "RÁPIDO → nadie"), (1.05, 0.0014, "QUIETO → nadie")):
        ax.text(x, y, text, weight="bold", fontsize=16)
    ax.set(xscale="log", yscale="log", xlim=(0.9, 250), ylim=(1e-3, 120),
           xlabel="Rapidez: frecuencia dominante (Hz)", ylabel="Fuerza: potencia")
    ax.set_xticks([1, 10, 36, 100], ["1", "10", "36", "100"])
    ax.minorticks_off()
    fig.legend(loc="outside upper left", ncols=2, fontsize=14, frameon=False, handletextpad=0.2, columnspacing=1)
    save(fig, "mapa")


def screens():
    """App screenshots without the phone's own bars, with round corners."""
    for path in (ROOT / "docs/figuras/app").glob("*.png"):
        shot = Image.open(path).convert("RGBA").crop((0, 84, 1080, 2268))
        mask = Image.new("L", shot.size, 0)
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, shot.width - 1, shot.height - 1), 70, fill=255)
        shot.putalpha(mask)
        shot.save(OUT / f"app_{path.stem}.png")


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True)
    evaluation = usable_trials(ROOT / "data/raw/eval", NOTES, CORRECTIONS)
    touch(evaluation)
    measures(evaluation)
    rule_map(usable_trials(ROOT / "data/raw/design", NOTES, CORRECTIONS))
    screens()
