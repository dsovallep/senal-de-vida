"""Export the numbers of docs/explicacion/data.json. Run from the repository root:

python analysis/explainer_data.py docs/explicacion/data.json
"""
import json, sys
from pathlib import Path
import numpy as np
sys.path.insert(0, 'analysis')
import rules, signals as s
from trials import usable_trials
th = rules.load_thresholds()
out = {"th": {k: th[k] for k in ("k", "p0", "f0")}, "win": [], "trace": {}, "imp": {"mano_toques": [], "mesa_toques": [], "azar": []}}
rng = np.random.default_rng(1)
for phase in ("design", "eval"):
    for tr in usable_trials(Path('data/raw') / phase, 'data/descartadas.csv', 'data/correcciones.csv'):
        sc = tr.meta["scenario"]; rid = tr.meta["id"]
        w = rules.classify(rules.features(tr), th)
        for r in w.itertuples():
            out["win"].append([phase[0], rid[-6:] + phase[0], sc, round(float(r.power), 5), round(float(r.freq), 1), round(float(r.impulse), 2)])
        if phase != "eval":
            continue
        t, m = tr.acc["t"].to_numpy(), s.movement(s.axes(tr))
        down = tr.touches.loc[tr.touches["action"] == "down", "t"].to_numpy()
        if sc in out["imp"]:
            out["imp"][sc] += [round(float(s.impulse_ratio(t, m, x)), 2) for x in s.touch_times(tr, rules.TOUCH_MARGIN_S)]
        elif len(down) == 0:
            out["imp"]["azar"] += [round(float(s.impulse_ratio(t, m, x)), 2) for x in rng.uniform(0.6, t[-1] - 0.1, 30)]
        if sc not in out["trace"]:
            # peak of the movement in each 50 ms: enough to see taps, small enough to embed
            idx = (t // 0.05).astype(int); n = 600
            peak = np.zeros(n); np.maximum.at(peak, np.clip(idx, 0, n - 1), m)
            zoom = None
            if sc == "mesa_toques":
                x = s.touch_times(tr, rules.TOUCH_MARGIN_S)[3]
                sel = (t >= x - 0.6) & (t <= x + 0.3)
                zoom = {"t": np.round((t[sel] - x) * 1000).astype(int).tolist(), "m": np.round(m[sel], 4).tolist()}
            out["trace"][sc] = {"id": rid, "peak": np.round(peak, 4).tolist(), "touch": np.round(down, 2).tolist(),
                                 "rule": w["rule"].tolist(), "zoom": zoom}
Path(sys.argv[1]).write_text(json.dumps(out, separators=(",", ":")))
print(len(out["win"]), {k: len(v) for k, v in out["imp"].items()})
