"""Apply the frozen rules to a campaign and measure how well they do.

Run from the repository root: python analysis/evaluate.py design|eval
Writes docs/resultados-<phase>.md and the figures in docs/figuras/<phase>.
On "design" the numbers are optimistic: the thresholds were chosen with those same recordings.
"""

import sys
from pathlib import Path

import matplotlib.pyplot as plt
import numpy as np
import pandas as pd

import rules
import signals as s
from design import LABELS
from pilot_figures import BLUE, MOVEMENT, ORANGE
from trials import usable_trials

ROOT = Path(__file__).parents[1]
NOTES = ROOT / "data/descartadas.csv"
CORRECTIONS = ROOT / "data/correcciones.csv"
TOUCHED = ["mesa_toques", "mano_toques"]
LAG_STEP_S, MAX_LAG_S = 0.01, 1.0   # lag curve: 10 ms steps up to 1 s, fixed before the campaign
MI_STEP_S = 0.2                     # bins for the 2x2 table: the width of the ±100 ms impulse test
SHIFTS = 1000                       # rounds of the shifted-touch control


def wilson(hits, n, z=1.96):
    """95 % interval for a proportion. Unlike p ± 2·error, it stays inside 0..1 with few trials."""
    if n == 0:
        return float("nan"), float("nan")
    p = hits / n
    center = (p + z * z / (2 * n)) / (1 + z * z / n)
    half = z * np.sqrt(p * (1 - p) / n + z * z / (4 * n * n)) / (1 + z * z / n)
    return max(0.0, center - half), min(1.0, center + half)


def share(hits, n):
    low, high = wilson(hits, n)
    return f"{hits}/{n} = {hits / n:.0%} (IC 95 %: {low:.0%} a {high:.0%})"


def confusion(truth, said):
    """Markdown 2x2 table: rows are the truth, columns what the detector said."""
    t = pd.crosstab(pd.Series(truth, name="truth"), pd.Series(said, name="said"))
    t = t.reindex(index=[True, False], columns=[True, False], fill_value=0)
    return ("| Realidad \\ Detector | Persona | Nadie |\n|---|---|---|\n"
            f"| Persona | {t.loc[True, True]} | {t.loc[True, False]} |\n"
            f"| Nadie | {t.loc[False, True]} | {t.loc[False, False]} |")


def detection(trials, th):
    win = pd.concat([rules.classify(rules.features(tr), th).assign(
        id=tr.meta["id"], scenario=tr.meta["scenario"], truth=rules.HUMAN[tr.meta["scenario"]])
        for tr in trials], ignore_index=True)
    rec = win.groupby(["id", "scenario"], sort=False).apply(
        lambda w: pd.Series({"truth": w["truth"].iloc[0], "said": rules.verdict(w),
                             "human_share": w["human"].mean()}), include_groups=False).reset_index()
    return win, rec


def detection_report(win, rec, th):
    out = []
    for name, data, said in (("ventana de 2 s", win, "human"), ("grabación", rec, "said")):
        hit = data[said] == data["truth"]
        sens, spec = hit[data["truth"]], hit[~data["truth"]]
        out += [f"### Por {name}", "", confusion(data["truth"], data[said]), "",
                f"- Sensibilidad (con persona, dijo persona): {share(sens.sum(), len(sens))}",
                f"- Especificidad (sin persona, dijo nadie): {share(spec.sum(), len(spec))}",
                f"- Exactitud balanceada: {(sens.mean() + spec.mean()) / 2:.1%}", ""]
    out += ["### Por escenario", "",
            "| Escenario | Persona | Ventanas acertadas | Grabaciones acertadas | R1 | R2 | R3 | R4 |",
            "|---|---|---|---|---|---|---|---|"]
    for name in rules.HUMAN:
        w, r = win[win["scenario"] == name], rec[rec["scenario"] == name]
        if w.empty:
            continue
        rule = w["rule"].value_counts()
        ok_w = int((w["human"] == w["truth"]).sum())
        ok_r = int((r["said"] == r["truth"]).sum())
        out.append(f"| {LABELS[name]} | {'sí' if rules.HUMAN[name] else 'no'} | {share(ok_w, len(w))} "
                   f"| {share(ok_r, len(r))} | "
                   + " | ".join(str(rule.get(x, 0)) for x in ("R1", "R2", "R3", "R4")) + " |")
    # What the touch-impulse rule adds: windows R1 called human that the other rules would miss.
    without_r1 = rules.classify(win.assign(impulse=0.0), th)
    rescued = win["rule"].eq("R1") & ~without_r1["human"]
    where = ", ".join(f"{LABELS[n]}: {c}" for n, c in win[rescued].groupby("scenario").size().items())
    out += ["", f"Ventanas que solo R1 (toque con golpe) reconoce como persona: {rescued.sum()} "
            f"de {win['rule'].eq('R1').sum()} decididas por R1" + (f" ({where})." if where else ".")]
    return out


def correlation(trials, th, out_dir):
    """The three levels of accelerometer–touch correlation, each against shifted touches."""
    rng = np.random.default_rng(0)
    max_lag = round(MAX_LAG_S / LAG_STEP_S)
    lags = np.arange(-max_lag, max_lag + 1) * LAG_STEP_S
    around = np.arange(-0.5, 0.5001, 0.005)
    fig, axs = plt.subplots(2, 2, figsize=(10, 6.4))
    out = ["| Escenario | Grabada a las | r máxima | Desfase | Control (percentil 99) |",
           "|---|---|---|---|---|"]
    mi_lines = []
    for col, name in enumerate(TOUCHED):
        rows, touched_all, hit_all = [], [], []
        for tr in (tr for tr in trials if tr.meta["scenario"] == name):
            t, m = tr.acc["t"].to_numpy(), s.movement(s.axes(tr))
            # Edge touches cannot be averaged around, but they must still count as touches in the
            # series: otherwise their impulse would look like movement without a touch.
            every_touch = tr.touches.loc[tr.touches["action"] == "down", "t"].to_numpy()
            rows.append(s.around_touches(t, m, s.touch_times(tr, rules.TOUCH_MARGIN_S), around))
            touched, mean = s.bin_series(t, m, every_touch, LAG_STEP_S)
            r = s.lag_correlation(touched, mean, max_lag)
            control = np.percentile(s.shifted_control(touched, mean, max_lag, rng, SHIFTS), 99)
            best = r.argmax()
            out.append(f"| {LABELS[name]} | {tr.meta['saved_at'][11:16]} | {r[best]:.2f} "
                       f"| {lags[best] * 1e3:.0f} ms | {control:.2f} |")
            axs[1, col].plot(lags, r, color=BLUE, lw=1, alpha=0.7)
            axs[1, col].plot(lags, np.full(len(lags), control), color=ORANGE, lw=0.8, alpha=0.7)
            touched_bins, hit_bins = s.impulse_bins(t, m, every_touch, MI_STEP_S, th["k"])
            touched_all.append(touched_bins)
            hit_all.append(hit_bins)
        rows = np.vstack(rows)
        axs[0, col].plot(around * 1e3, rows.T, color="#c2c2c2", lw=0.4)
        axs[0, col].plot(around * 1e3, np.median(rows, axis=0), color=BLUE, lw=2, label="Mediana")
        axs[0, col].axvline(0, color=ORANGE, label="Hora del toque")
        axs[0, col].set(title=f"{LABELS[name]} (n = {len(rows)} toques)", yscale="log",
                        xlabel="Tiempo desde el toque (ms)", ylabel=MOVEMENT)
        axs[0, col].legend(loc="upper right")
        axs[1, col].plot([], [], color=BLUE, label="Cada grabación")
        axs[1, col].plot([], [], color=ORANGE, label="Su control (percentil 99)")
        axs[1, col].set(xlabel="Desfase (s)", ylabel="Correlación (r)", xlim=(-MAX_LAG_S, MAX_LAG_S))
        axs[1, col].legend(loc="upper right")

        hit = np.concatenate(hit_all)
        touched = np.concatenate(touched_all)
        h = s.entropy(np.bincount(touched, minlength=2) / len(touched))
        i = s.mutual_information(touched, hit)
        shifted = [s.mutual_information(np.concatenate(
            [np.roll(x, rng.integers(5, len(x) - 5)) for x in touched_all]), hit) for _ in range(SHIFTS)]
        mi_lines.append(f"| {LABELS[name]} | {len(touched)} | {h:.3f} | {i:.3f} | {i / h:.0%} "
                        f"| {np.percentile(shifted, 99) / h:.0%} |")
    out_dir.mkdir(parents=True, exist_ok=True)
    fig.savefig(out_dir / "correlacion.png", dpi=150)
    plt.close(fig)
    return out + ["", f"Información mutua con intervalos de {MI_STEP_S * 1e3:.0f} ms (T: empezó un "
                  "toque; A: hubo golpe, con el mismo k de R1). El control desplaza los toques de "
                  "cada grabación.", "",
                  "| Escenario | Intervalos | H(T) bits | I(T;A) bits | I/H(T) | Control (percentil 99) |",
                  "|---|---|---|---|---|---|"] + mi_lines


def main(phase):
    th = rules.load_thresholds()
    trials = usable_trials(ROOT / "data/raw" / phase, NOTES, CORRECTIONS)
    win, rec = detection(trials, th)
    lines = [f"# Resultados: campaña de {'diseño' if phase == 'design' else 'evaluación'}", "",
             "Generado con `python analysis/evaluate.py " + phase + "`. No editar a mano.", "",
             f"{len(trials)} grabaciones, {len(win)} ventanas. Umbrales de `analysis/reglas.json`: "
             f"k = {th['k']:.2f}, p0 = {th['p0']:.4f} m²/s⁴, f0 = {th['f0']:.1f} Hz.", ""]
    if phase == "design":
        lines += ["**Optimista:** los umbrales se eligieron con estas mismas grabaciones. "
                  "El resultado que cuenta es el de evaluación.", ""]
    lines += ["## Detección", ""] + detection_report(win, rec, th)
    lines += ["", "## Correlación entre acelerómetro y toque", ""]
    lines += correlation(trials, th, ROOT / "docs/figuras" / phase)
    (ROOT / f"docs/resultados-{phase}.md").write_text("\n".join(lines) + "\n")
    print("\n".join(lines))


if __name__ == "__main__":
    if len(sys.argv) != 2 or sys.argv[1] not in ("design", "eval"):
        sys.exit("Usage: python analysis/evaluate.py design|eval")
    main(sys.argv[1])
