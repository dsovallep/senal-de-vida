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

Movimiento usado aquí: a cada eje se le resta su promedio móvil de 51 muestras (unos 0,26 s) y se toma el tamaño de lo que queda (`movement` en `analysis/signals.py`). Son 17 y 21 porque se descartan los toques en el primer y último segundo.

## Segunda parte: casos difíciles y trampas

Ventanas de 2 s, promedio restado por eje, potencia media sumada en los tres ejes (m²/s⁴). Frecuencia dominante desde 0,5 Hz, con ventana de Hann y resolución de 0,5 Hz.

| Grabación | Potencia mediana | Mínimo a máximo | Frecuencia dominante |
|---|---|---|---|
| Quieto en la mesa | 0,0031 | 0,0029 a 0,0032 | Sin valor estable (ruido) |
| En la mano, sin tocar (r02) | 0,0123 | 0,0092 a 0,34 | 6 a 11,5 Hz |
| En la mano, sin tocar (r01) | 0,047 | 0,0089 a 16,8 | 1 a 10,5 Hz |
| En el bolsillo, caminando | 5,36 | 0,022 a 22,1 | 1 a 4,5 Hz |
| Junto a otro celular vibrando | 0,0121 | 0,0045 a 0,11 | 11 a 75,4 Hz; 50,0 Hz en las 3 ventanas más fuertes |
| Sobre un parlante (tono de 70 Hz) | 18,8 | 0,0063 a 89,0 | 69,9 Hz en 14 de 15 ventanas |

Todas con 198,8 a 198,9 Hz, 0 muestras perdidas y 0 toques.

Observaciones:
- Parlante: la primera ventana no tiene tono (0,0063). Hay que esperar a que suene antes de grabar.
- Celular vibrando: no vibró de forma continua. Los 50,0 Hz pueden ser un alias: 198,8 - 50,0 = 148,8 Hz también se vería así. Por confirmar.
- Bolsillo: entre los segundos 18 y 26 casi no hay movimiento, porque quien grababa se detuvo a tomar agua; el inicio (0 a 4 s) también es bajo. Sin toques fantasma. Proximidad = 0 (tapado), frente a 8 en las demás.
- Mano sin tocar r01: descartada por error de procedimiento (se levantó de golpe y con el cable conectado).
- Las grabaciones descartadas no se borran: quedan anotadas con su motivo en `data/descartadas.csv`.

## Gráficas (`docs/figuras/piloto`, se generan con `python analysis/pilot_figures.py`)

Corrección del 25 de noviembre: las potencias y frecuencias de la tabla anterior se recalcularon con las muestras tal como llegan. La primera versión las pasaba antes a una rejilla uniforme uniendo puntos con rectas, y eso borraba parte de las vibraciones rápidas (parlante: 15,1 en vez de 18,8). No hace falta la rejilla: en las 8 grabaciones ninguna muestra se aparta más de 0,28 intervalos de ella.

- `0_muestreo`: las muestras de un golpe real, y dos ondas (50,0 y 148,8 Hz) que dan las mismas muestras.
- `1_senal_y_toques`: movimiento con los toques marcados (escala logarítmica).
- `2_promedio_por_toque`: en la mesa el movimiento solo aparece con el toque; en la mano empieza unos 300 ms antes, con el gesto del dedo.
- `3_curva_de_desfase` (pasos de 10 ms): correlación máxima de 0,46 a -20 ms (mesa) y 0,36 a -10 ms (mano). Control con 1000 toques desplazados: percentil 99 de 0,18 y 0,10. Con pasos de 20 ms, 0,55 y 0,42: el valor depende del paso, así que el paso se fija antes de la campaña.
- `4_espectros`: en la mano sin tocar sube entre 6 y 12 Hz; caminando, por debajo de 10 Hz; parlante y celular vibrando, sus picos principales están en 69,9 y 50,0 Hz.

Dos observaciones nuevas:
- Aliasing medido: en el parlante hay picos en 59,0 y 11,0 Hz, justo donde caerían el doble y el triple del tono (139,9 y 209,8 Hz) al muestrear a 198,8 Hz.
- En la mesa, tocando, la frecuencia dominante es alta (22 a 96 Hz), como en una vibración. Por eso R1 (toques que coinciden) debe mirarse antes que R4.

## Ensayo del 3 de diciembre

| Grabación | Estado | Potencia por ventana | Frecuencia dominante |
|---|---|---|---|
| Celular vibrando r02 (iPhone 16 Pro con app de vibración continua) | Buena | 0,014 a 0,018 en las 15 ventanas | 62,9 Hz en las 15 |
| Parlante r02 | Descartada (golpe) | | |
| Parlante r03 (70 Hz) | Buena | 17,5 a 17,8 en las 15 ventanas | 69,9 Hz en las 15 |

- El iPhone vibró los 30 s sin pausas (el celular del piloto se detenía). Solo un cuarto de segundo de los 122 quedó bajo.
- Es otro vibrador: 62,9 Hz en vez de 50,0 Hz. Los 62,9 Hz también pueden ser un alias (198,8 - 62,9 = 135,9 Hz).
- Caso difícil: la potencia del iPhone (0,016) es parecida a la de la mano quieta (0,012). La potencia sola no los separa; la frecuencia sí (62,9 Hz frente a 6 a 12 Hz).
