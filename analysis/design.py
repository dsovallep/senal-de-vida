"""Choose the thresholds of the rules with the design recordings and save them.

Run from the repository root: python analysis/design.py
Writes analysis/reglas.json and the figures in docs/figuras/design.
"""

import json
from pathlib import Path

import matplotlib.pyplot as plt
import numpy as np
import pandas as pd

import rules
import signals as s
import pilot_figures
from pilot_figures import BLUE, INK, MUTED, ORANGE
from trials import usable_trials

ROOT = Path(__file__).parents[1]
NOTES = ROOT / "data/descartadas.csv"
CORRECTIONS = ROOT / "data/correcciones.csv"
OUT = ROOT / "docs/figuras/design"
# The campaigns used tones from 60 to 80 Hz; the pilot only 70 Hz.
LABELS = {**pilot_figures.LABELS, "vibra_parlante": "Sobre un parlante (60 a 80 Hz)"}

NULL_INSTANTS = 60       # random instants per recording without touches
NULL_PERCENTILE = 99     # k: a random instant reaches it only 1 time in 100
P0_GRID = np.logspace(-3, 1, 161)
F0_GRID = np.arange(1, 100.5, 0.5)
TOLERANCE = 0.01         # thresholds within 1 point of the best balanced accuracy count as good


def null_impulses(trials, rng):
    """Impulse ratio at random instants of the recordings where nobody touched the screen."""
    values = []
    for trial in trials:
        if trial.touches["action"].eq("down").any():
            continue
        t, m = trial.acc["t"].to_numpy(), s.movement(s.axes(trial))
        for x in rng.uniform(rules.TOUCH_MARGIN_S, t[-1] - 0.1, NULL_INSTANTS):
            values.append(s.impulse_ratio(t, m, x))
    return np.array(values)


def balanced_accuracy(win, k, p0, f0):
    human = rules.classify(win, {"k": k, "p0": p0, "f0": f0})["human"]
    return (human[win["truth"]].mean() + (~human[~win["truth"]]).mean()) / 2


def choose_power_and_frequency(win, k):
    """Center of the region of (p0, f0) whose balanced accuracy is close to the best.

    The single best point sits on the edge of some recording, so it would not hold for new ones.
    """
    score = np.array([[balanced_accuracy(win, k, p0, f0) for f0 in F0_GRID] for p0 in P0_GRID])
    good_p, good_f = np.where(score >= score.max() - TOLERANCE)
    p_range = P0_GRID[good_p].min(), P0_GRID[good_p].max()
    f_range = F0_GRID[good_f].min(), F0_GRID[good_f].max()
    p0 = float(np.sqrt(p_range[0] * p_range[1]))  # power spans decades: middle in log scale
    f0 = float(np.round((f_range[0] + f_range[1]) / 2 * 2) / 2)
    # The good region may not be a rectangle, so its center could fall outside it.
    if balanced_accuracy(win, k, p0, f0) < score.max() - TOLERANCE:
        raise RuntimeError("the center of the good region is not good: choose the thresholds by hand")
    return p0, f0, score.max(), p_range, f_range


def figure_power_frequency(win, th):
    OUT.mkdir(parents=True, exist_ok=True)
    fig, ax = plt.subplots(figsize=(10, 5.2))
    markers = {"quieto_mesa": "s", "vibra_celular": "^", "vibra_parlante": "v",
               "mano_toques": "o", "mano_sin_toques": "D", "mesa_toques": "P",
               "bolsillo_caminando": "X"}
    for name, group in win.groupby("scenario"):
        color = ORANGE if rules.HUMAN[name] else BLUE  # same colors as the app and the slides
        ax.scatter(group["freq"], group["power"], s=18, marker=markers[name], color=color,
                   alpha=0.6, label=LABELS[name])
    ax.axhline(th["p0"], color=INK, lw=1)
    ax.axvline(th["f0"], color=INK, lw=1)
    ax.text(1.1, 0.0019, "R2: poca potencia → nadie", color=MUTED, va="top")
    ax.text(1.1, 40, "R3: potencia y frecuencia baja → persona", color=MUTED)
    ax.text(th["f0"] + 1, 40, "R4: potencia y\nfrecuencia alta → nadie", color=MUTED)
    ax.set(xscale="log", yscale="log", xlabel="Frecuencia dominante (Hz)",
           ylabel="Potencia de la ventana (m²/s⁴)", ylim=(1e-3, 100),
           title="Cada punto es una ventana de 2 s (naranja: con persona; azul: sin persona)")
    ax.legend(loc="center left", bbox_to_anchor=(1, 0.5), fontsize=9)
    fig.savefig(OUT / "1_energia_y_frecuencia.png", dpi=150)
    plt.close(fig)


def figure_impulses(touch_ratios, null, k):
    fig, ax = plt.subplots(figsize=(10, 3.6))
    bins = np.logspace(0, np.log10(300), 40)
    share = lambda x: np.full(len(x), 1 / len(x))  # each group adds up to 1, whatever its size
    ax.hist(null, bins, weights=share(null), color=BLUE, alpha=0.5,
            label=f"Instantes al azar, sin toques (n = {len(null)})")
    for name, color in (("mano_toques", ORANGE), ("mesa_toques", INK)):
        x = touch_ratios[name]
        ax.hist(x, bins, weights=share(x), histtype="step", lw=2, color=color,
                label=f"Toques: {LABELS[name].lower()} (n = {len(x)})")
    ax.axvline(k, color=INK, ls="--", lw=1)
    ax.annotate(f"k = {k:.1f}".replace(".", ","), (k, ax.get_ylim()[1] * 0.9), (4, 0),
                textcoords="offset points")
    ax.set(xscale="log", xlabel="Sacudida: pico en ±100 ms / mediana de los 500 ms previos",
           ylabel="Fracción de cada grupo", title="La sacudida del toque frente a instantes cualquiera")
    ax.legend()
    fig.savefig(OUT / "2_golpe_del_toque.png", dpi=150)
    plt.close(fig)


def main():
    trials = usable_trials(ROOT / "data/raw/design", NOTES, CORRECTIONS)
    rng = np.random.default_rng(0)
    null = null_impulses(trials, rng)
    k = float(np.percentile(null, NULL_PERCENTILE))

    frames, touch_ratios = [], {"mano_toques": [], "mesa_toques": []}
    for trial in trials:
        win = rules.features(trial)
        name = trial.meta["scenario"]
        frames.append(win.assign(id=trial.meta["id"], scenario=name, truth=rules.HUMAN[name]))
        if name in touch_ratios:
            t, m = trial.acc["t"].to_numpy(), s.movement(s.axes(trial))
            touch_ratios[name] += [s.impulse_ratio(t, m, x)
                                   for x in s.touch_times(trial, rules.TOUCH_MARGIN_S)]
    win = pd.concat(frames, ignore_index=True)

    p0, f0, best, p_range, f_range = choose_power_and_frequency(win, k)
    th = {"k": k, "p0": p0, "f0": f0}
    chosen = balanced_accuracy(win, k, p0, f0)
    rules.THRESHOLDS.write_text(json.dumps({
        **th,
        "how": {
            "recordings": len(trials), "windows": len(win),
            "k": f"percentil {NULL_PERCENTILE} del golpe en {len(null)} instantes al azar "
                 "de las grabaciones sin toques",
            "p0_f0": f"centro de la región con exactitud balanceada >= máxima - {TOLERANCE}",
            "best_balanced_accuracy": round(best, 4),
            "chosen_balanced_accuracy": round(chosen, 4),
            "p0_range": [round(x, 5) for x in p_range], "f0_range": list(f_range),
        },
    }, indent=2, ensure_ascii=False) + "\n")

    figure_power_frequency(win, th)
    figure_impulses(touch_ratios, null, k)
    print(f"{len(trials)} grabaciones, {len(win)} ventanas")
    print(f"k  = {k:.2f}  (golpes por encima: mano {np.mean(np.array(touch_ratios['mano_toques']) >= k):.0%}, "
          f"mesa {np.mean(np.array(touch_ratios['mesa_toques']) >= k):.0%})")
    print(f"p0 = {p0:.4f} m²/s⁴ (buenos de {p_range[0]:.4f} a {p_range[1]:.4f})")
    print(f"f0 = {f0:.1f} Hz (buenos de {f_range[0]} a {f_range[1]})")
    print(f"exactitud balanceada por ventana: {chosen:.3f} (mejor posible {best:.3f})")


if __name__ == "__main__":
    main()
