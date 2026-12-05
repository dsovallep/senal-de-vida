# Señal de vida

Detección de manipulación humana de un teléfono Android mediante la correlación entre el acelerómetro y la pantalla táctil.

- `android/`: app de captura y detector (Kotlin)
- `analysis/`: análisis de las grabaciones (Python)
- `data/raw/design`: grabaciones para diseñar las reglas
- `data/raw/eval`: grabaciones para evaluarlas (no se miran antes de congelar las reglas)
- `docs/`: artículo, presentación y figuras; reglas congeladas en `docs/reglas.md`

Análisis (desde esta carpeta): `python analysis/design.py` elige los umbrales con los datos de diseño; `python analysis/evaluate.py design|eval` aplica las reglas y mide los resultados.
