# Piloto del 2026-11-24

Tres grabaciones de 30 s (una por escenario) con el A14, en `data/raw/pilot`. Sirven para comprobar el método, no como resultado final.

| Escenario | Muestras | Frecuencia real | Intervalo máx. | Muestras perdidas | Toques |
|---|---|---|---|---|---|
| Quieto en la mesa | 5987 | 198,83 Hz | 5,25 ms | 0 | 0 |
| En la mesa, tocando | 5982 | 198,84 Hz | 5,04 ms | 0 | 18 |
| En la mano, tocando | 5985 | 198,84 Hz | 5,07 ms | 0 | 22 |

- El desfase entre los relojes cambió menos de 0,01 ms en cada grabación.
- El promedio alrededor del toque tiene su pico 10 a 20 ms **antes** de la hora del toque (mano: -10 ms; mesa: -20 ms, en pasos de 10 ms).
- Control: desplazando los toques en el tiempo 1000 veces, ninguna versión desplazada igualó a la real (en los dos escenarios con toques).
- Duración de los toques en pasos de unos 8,3 ms: indica que la pantalla se lee a unos 120 Hz (por confirmar).

| Pico en ±100 ms dividido por la mediana de los 500 ms previos | Mesa | Mano |
|---|---|---|
| Junto a un toque (mediana) | 15,3 (n = 17) | 25,3 (n = 21) |
| Lejos de los toques (mediana) | 2,0 | 1,1 |
| Lejos de los toques (percentil 99) | 3,7 | 18,5 |
| Toques por encima de ese percentil 99 | 17 de 17 | 15 de 21 |

Son 17 y 21 porque se descartan los toques en el primer y último segundo.

## Segunda parte: casos difíciles y trampas

Ventanas de 2 s, promedio restado por eje, potencia media sumada en los tres ejes (m²/s⁴). Frecuencia dominante desde 0,5 Hz, con ventana de Hann y resolución de 0,5 Hz.

| Grabación | Potencia mediana | Mínimo a máximo | Frecuencia dominante |
|---|---|---|---|
| Quieto en la mesa | 0,0027 | 0,0024 a 0,0030 | Sin valor estable (ruido) |
| En la mano, sin tocar (r02) | 0,0118 | 0,0084 a 0,34 | 6 a 11,5 Hz |
| En la mano, sin tocar (r01) | 0,050 | 0,0092 a 16,8 | 0,5 a 11,5 Hz |
| En el bolsillo, caminando | 5,50 | 0,022 a 21,9 | 0,5 a 4,5 Hz |
| Junto a otro celular vibrando | 0,0094 | 0,0039 a 0,11 | 11 a 54,6 Hz; 49,6 a 50,6 Hz en 4 de las 5 ventanas más fuertes |
| Sobre un parlante (tono de 70 Hz) | 15,1 | 0,0054 a 57,2 | 70,1 Hz en 14 de 15 ventanas |

Todas con 198,8 a 198,9 Hz, 0 muestras perdidas y 0 toques.

Observaciones:
- Parlante: la primera ventana no tiene tono (0,0054). Hay que esperar a que suene antes de grabar.
- Celular vibrando: no vibró de forma continua. Los 49,6 Hz pueden ser un alias: 198,83 - 49,6 = 149,2 Hz también se vería así. Por confirmar.
- Bolsillo: entre los segundos 18 y 26 casi no hay movimiento, porque quien grababa se detuvo a tomar agua; el inicio (0 a 4 s) también es bajo. Sin toques fantasma. Proximidad = 0 (tapado), frente a 8 en las demás.
- Mano sin tocar r01: descartada por error de procedimiento (se levantó de golpe y con el cable conectado).
- Las grabaciones descartadas no se borran: quedan anotadas con su motivo en `data/descartadas.csv`.
