# Resultados: campaña de diseño

Generado con `python analysis/evaluate.py design`. No editar a mano.

35 grabaciones, 525 ventanas. Umbrales de `analysis/reglas.json`: k = 5.81, p0 = 0.0065 m²/s⁴, f0 = 36.0 Hz.

**Optimista:** los umbrales se eligieron con estas mismas grabaciones. El resultado que cuenta es el de evaluación.

## Detección

### Por ventana de 2 s

| Realidad \ Detector | Persona | Nadie |
|---|---|---|
| Persona | 298 | 2 |
| Nadie | 11 | 214 |

- Sensibilidad (con persona, dijo persona): 298/300 = 99% (IC 95 %: 98% a 100%)
- Especificidad (sin persona, dijo nadie): 214/225 = 95% (IC 95 %: 91% a 97%)
- Exactitud balanceada: 97.2%

### Por grabación

| Realidad \ Detector | Persona | Nadie |
|---|---|---|
| Persona | 20 | 0 |
| Nadie | 0 | 15 |

- Sensibilidad (con persona, dijo persona): 20/20 = 100% (IC 95 %: 84% a 100%)
- Especificidad (sin persona, dijo nadie): 15/15 = 100% (IC 95 %: 80% a 100%)
- Exactitud balanceada: 100.0%

### Por escenario

| Escenario | Persona | Ventanas acertadas | Grabaciones acertadas | R1 | R2 | R3 | R4 |
|---|---|---|---|---|---|---|---|
| Quieto en la mesa | no | 75/75 = 100% (IC 95 %: 95% a 100%) | 5/5 = 100% (IC 95 %: 57% a 100%) | 0 | 75 | 0 | 0 |
| Junto a otro celular vibrando | no | 64/75 = 85% (IC 95 %: 76% a 92%) | 5/5 = 100% (IC 95 %: 57% a 100%) | 0 | 0 | 11 | 64 |
| Sobre un parlante (60 a 80 Hz) | no | 75/75 = 100% (IC 95 %: 95% a 100%) | 5/5 = 100% (IC 95 %: 57% a 100%) | 0 | 0 | 0 | 75 |
| En la mano, tocando | sí | 75/75 = 100% (IC 95 %: 95% a 100%) | 5/5 = 100% (IC 95 %: 57% a 100%) | 60 | 0 | 15 | 0 |
| En la mano, sin tocar | sí | 75/75 = 100% (IC 95 %: 95% a 100%) | 5/5 = 100% (IC 95 %: 57% a 100%) | 0 | 0 | 75 | 0 |
| En la mesa, tocando | sí | 73/75 = 97% (IC 95 %: 91% a 99%) | 5/5 = 100% (IC 95 %: 57% a 100%) | 73 | 2 | 0 | 0 |
| En el bolsillo, caminando | sí | 75/75 = 100% (IC 95 %: 95% a 100%) | 5/5 = 100% (IC 95 %: 57% a 100%) | 0 | 0 | 75 | 0 |

Ventanas que solo R1 (toque con golpe) reconoce como persona: 47 de 133 decididas por R1 (En la mesa, tocando: 47).

## Correlación entre acelerómetro y toque

| Escenario | Grabada a las | r máxima | Desfase | Control (percentil 99) |
|---|---|---|---|---|
| En la mesa, tocando | 17:39 | 0.42 | -10 ms | 0.16 |
| En la mesa, tocando | 17:53 | 0.51 | -10 ms | 0.14 |
| En la mesa, tocando | 18:02 | 0.46 | -10 ms | 0.12 |
| En la mesa, tocando | 18:08 | 0.43 | -10 ms | 0.14 |
| En la mesa, tocando | 18:25 | 0.32 | -10 ms | 0.15 |
| En la mano, tocando | 17:31 | 0.17 | -10 ms | 0.07 |
| En la mano, tocando | 17:52 | 0.13 | 0 ms | 0.10 |
| En la mano, tocando | 18:04 | 0.19 | 0 ms | 0.09 |
| En la mano, tocando | 18:12 | 0.18 | 0 ms | 0.09 |
| En la mano, tocando | 18:15 | 0.24 | -10 ms | 0.13 |

Información mutua con intervalos de 200 ms (T: empezó un toque; A: hubo golpe, con el mismo k de R1). El control desplaza los toques de cada grabación.

| Escenario | Intervalos | H(T) bits | I(T;A) bits | I/H(T) | Control (percentil 99) |
|---|---|---|---|---|---|
| En la mesa, tocando | 735 | 0.559 | 0.387 | 69% | 1% |
| En la mano, tocando | 735 | 0.570 | 0.137 | 24% | 1% |
