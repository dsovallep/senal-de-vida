# Resultados: campaña de evaluación

Generado con `python analysis/evaluate.py eval`. No editar a mano.

35 grabaciones, 525 ventanas. Umbrales de `analysis/reglas.json`: k = 5.81, p0 = 0.0065 m²/s⁴, f0 = 36.0 Hz.

## Detección

### Por ventana de 2 s

| Realidad \ Detector | Persona | Nadie |
|---|---|---|
| Persona | 291 | 9 |
| Nadie | 43 | 182 |

- Sensibilidad (con persona, dijo persona): 291/300 = 97% (IC 95 %: 94% a 98%)
- Especificidad (sin persona, dijo nadie): 182/225 = 81% (IC 95 %: 75% a 85%)
- Exactitud balanceada: 88.9%

### Por grabación

| Realidad \ Detector | Persona | Nadie |
|---|---|---|
| Persona | 20 | 0 |
| Nadie | 3 | 12 |

- Sensibilidad (con persona, dijo persona): 20/20 = 100% (IC 95 %: 84% a 100%)
- Especificidad (sin persona, dijo nadie): 12/15 = 80% (IC 95 %: 55% a 93%)
- Exactitud balanceada: 90.0%

### Por escenario

| Escenario | Persona | Ventanas acertadas | Grabaciones acertadas | R1 | R2 | R3 | R4 |
|---|---|---|---|---|---|---|---|
| Quieto en la mesa | no | 75/75 = 100% (IC 95 %: 95% a 100%) | 5/5 = 100% (IC 95 %: 57% a 100%) | 0 | 0 | 0 | 75 |
| Junto a otro celular vibrando | no | 32/75 = 43% (IC 95 %: 32% a 54%) | 2/5 = 40% (IC 95 %: 12% a 77%) | 0 | 43 | 29 | 3 |
| Sobre un parlante (60 a 80 Hz) | no | 75/75 = 100% (IC 95 %: 95% a 100%) | 5/5 = 100% (IC 95 %: 57% a 100%) | 0 | 0 | 75 | 0 |
| En la mano, tocando | sí | 75/75 = 100% (IC 95 %: 95% a 100%) | 5/5 = 100% (IC 95 %: 57% a 100%) | 59 | 16 | 0 | 0 |
| En la mano, sin tocar | sí | 75/75 = 100% (IC 95 %: 95% a 100%) | 5/5 = 100% (IC 95 %: 57% a 100%) | 0 | 75 | 0 | 0 |
| En la mesa, tocando | sí | 66/75 = 88% (IC 95 %: 79% a 94%) | 5/5 = 100% (IC 95 %: 57% a 100%) | 66 | 0 | 2 | 7 |
| En el bolsillo, caminando | sí | 75/75 = 100% (IC 95 %: 95% a 100%) | 5/5 = 100% (IC 95 %: 57% a 100%) | 0 | 75 | 0 | 0 |

Ventanas que solo R1 (toque con golpe) reconoce como persona: 45 de 125 decididas por R1 (En la mesa, tocando: 45).

## Correlación entre acelerómetro y toque

| Escenario | Grabada a las | r máxima | Desfase | Control (percentil 99) |
|---|---|---|---|---|
| En la mesa, tocando | 13:19 | 0.29 | 0 ms | 0.14 |
| En la mesa, tocando | 13:28 | 0.31 | 0 ms | 0.11 |
| En la mesa, tocando | 13:42 | 0.22 | -10 ms | 0.15 |
| En la mesa, tocando | 13:47 | 0.25 | -10 ms | 0.13 |
| En la mesa, tocando | 13:55 | 0.30 | 0 ms | 0.18 |
| En la mano, tocando | 13:19 | 0.21 | 0 ms | 0.10 |
| En la mano, tocando | 13:26 | 0.11 | 0 ms | 0.08 |
| En la mano, tocando | 13:34 | 0.20 | 0 ms | 0.08 |
| En la mano, tocando | 13:48 | 0.25 | 0 ms | 0.12 |
| En la mano, tocando | 13:52 | 0.25 | 0 ms | 0.09 |

Información mutua con intervalos de 200 ms (T: empezó un toque; A: hubo golpe, con el mismo k de R1). El control desplaza los toques de cada grabación.

| Escenario | Intervalos | H(T) bits | I(T;A) bits | I/H(T) | Control (percentil 99) |
|---|---|---|---|---|---|
| En la mesa, tocando | 735 | 0.555 | 0.287 | 52% | 2% |
| En la mano, tocando | 735 | 0.574 | 0.137 | 24% | 1% |
