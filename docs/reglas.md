# Reglas del detector (congeladas: tag `reglas-v1`)

Se eligieron el 5 de diciembre con las 35 grabaciones buenas de la campaña de diseño. Desde el tag `reglas-v1` no se cambian: la campaña de evaluación las pone a prueba tal cual. El código está en `analysis/rules.py` y los números en `analysis/reglas.json` (los calcula `python analysis/design.py`).

## Las cuatro reglas

Cada grabación se corta en ventanas de 2 s. Para cada ventana se prueban las reglas en orden y decide la primera que se cumple:

| Regla | Condición | Decisión | Idea |
|---|---|---|---|
| R1 | Hay un toque y, a la vez, un golpe: pico en ±100 ms al menos **k = 5,8** veces la calma de los 500 ms previos | Persona (confirmada) | Los dos sensores dicen lo mismo al mismo tiempo |
| R2 | Potencia menor que **p0 = 0,0065 m²/s⁴** | Nadie | El celular está quieto |
| R3 | Potencia alta y frecuencia dominante menor que **f0 = 36 Hz** | Persona (probable) | Manos y pasos son lentos |
| R4 | Potencia alta y frecuencia de 36 Hz o más | Nadie (vibración) | Las máquinas vibran rápido |

Una grabación cuenta como "con persona" si al menos la mitad de sus ventanas lo son.

**Cambio de nombres (10 de diciembre).** En el tag `reglas-v1` la regla de "quieto" se llamaba R4, la de "lento" R2 y la de "rápido" R3, como en la propuesta. Se renombraron para que el número sea el orden en que se preguntan. No cambió nada más: mismas condiciones, mismo orden y mismos umbrales (`reglas.json` no cambió), y las 1050 ventanas reciben la misma decisión que antes.

Como un portero: primero pregunta "¿alguien tocó el timbre y se oyó el golpe en la puerta?" (R1). Si no, "¿la casa está en silencio?" (R2). Si hay ruido, "¿son pasos (lento) o la lavadora (rápido)?" (R3 y R4).

## Cómo se eligió cada número

- **k**: en las grabaciones sin toques se midió el "golpe" en 1500 instantes al azar. k es el percentil 99: un instante cualquiera lo alcanza solo 1 vez de cada 100. Lo superan el 99 % de los toques en la mesa y el 79 % en la mano (en la mano el pulso ya se mueve antes del toque, así que la calma previa es menor).
- **p0 y f0**: se probaron todas las parejas (161 valores de potencia × 199 de frecuencia) y se midió la exactitud balanceada por ventana: el promedio entre aciertos con persona y aciertos sin persona, para que pesen igual aunque haya 4 escenarios con persona y 3 sin. La mejor pareja quedaba justo al borde de unas grabaciones, así que se tomó el **centro** de la zona que queda a menos de 1 punto de la mejor: potencia de 0,0033 a 0,0126 (centro en escala logarítmica) y frecuencia de 13 a 59,5 Hz.
- Con estos datos: 97,2 % por ventana (la mejor posible era 97,9 %) y 35 de 35 grabaciones. Es optimista porque se eligió con estos mismos datos; el número que cuenta saldrá de la evaluación.

Figuras: `docs/figuras/design/1_energia_y_frecuencia.png` (las ventanas y las líneas de p0 y f0) y `2_golpe_del_toque.png` (el golpe de los toques frente a instantes al azar).

## Lo que ya se ve en el diseño

- **R1 es la que hace falta en la mesa**: 47 ventanas de "mesa, tocando" solo las reconoce R1. Sin el toque, su vibración es corta y rápida (unos 39 Hz) y R4 la tomaría por una máquina.
- **Punto débil**: 11 ventanas del iPhone vibrando tienen el pico en unos 9 Hz (no en 63 Hz) y R3 las toma por una mano. Puede ser un alias o la mesa resonando; no se comprobó. Ninguna grabación entera falló por eso.
- Límite conocido: una réplica sísmica estaría en la misma banda lenta que una mano, así que R3 no las separa.

## Correlación entre los sensores (resultados en `docs/resultados-design.md`)

Tres niveles, siempre frente a un control con los toques desplazados en el tiempo:

1. **Promedio alrededor del toque**: en la mesa el golpe aparece de golpe unos 10 ms antes de la hora del toque; en la mano hay movimiento desde 300 ms antes (el gesto del dedo).
2. **Curva de desfase** (pasos de 10 ms, hasta 1 s): en las 10 grabaciones con toques la correlación máxima (0,13 a 0,51, a -10 o 0 ms) supera el percentil 99 de su control.
3. **Información mutua** en intervalos de 200 ms (T = empezó un toque, A = hubo golpe con el mismo k): saber si hubo golpe quita el 69 % de la incertidumbre sobre el toque en la mesa y el 24 % en la mano; con los toques desplazados, 1 %.
