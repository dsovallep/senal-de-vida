# Plan y estado del proyecto

Última actualización: 2026-11-25. Meta interna de entrega: **miércoles 9 de diciembre**. Un correo dice 9 y otro, según David, dice 12; del 10 al 12 es solo colchón.

Cómo usar este archivo: al empezar, leer "Estado actual" y el día que toca. Al terminar cada parte, actualizar la tabla y el estado.

## Cronograma (unas 2 h por día)

| Día | Trabajo | Al terminar debe existir | Estado |
|---|---|---|---|
| Mar 24 nov | Repositorio, sensores del A14, app de captura, piloto | App grabando y piloto analizado | Hecho |
| Mié 25 | Mejoras de la app, gráficas del piloto, guía de grabación (ver abajo) | App lista para la campaña | Hecho |
| Jue 26 | Ensayo al final de `docs/protocolo.md`: fuentes de vibración, alias del celular vibrando, una ronda completa en Piloto | Protocolo probado | **Sigue** |
| Vie 27 | Control 1: cerrar el piloto y decidir si algo del protocolo cambia | Protocolo fijo | |
| Sáb 28 | Campaña de diseño | 35 grabaciones (7 escenarios x 5) | |
| Dom 29 | Características y espectros | Figuras 1 a 3 | |
| Lun 30 | Correlación | Figuras 4 a 6 | |
| Mar 1 dic | Reglas y umbrales. Control 2: congelar | Reglas congeladas, tag `reglas-v1` | |
| Mié 2 | Detector en Kotlin | Pruebas de igualdad con Python | |
| Jue 3 | Pantalla en vivo | Demo funcionando | |
| Vie 4 | Campaña de evaluación (otro día, reglas ya congeladas) | 35 grabaciones y resultados | |
| Sáb 5 | Artículo: implementación y resultados | Borrador | |
| Dom 6 | Artículo: conclusiones, referencias, declaración de IA | Artículo completo | |
| Lun 7 | Diapositivas y video de respaldo de la demo | Presentación | |
| Mar 8 (festivo) | Ensayo con cronómetro y preguntas | Todo listo | |
| Mié 9 | Entrega | | |

En cada sesión, unos 30 minutos son para explicar el concepto del día desde cero, con analogías y con las gráficas propias.

## Trabajo del miércoles 25

1. **Hecho.** App: al terminar cada grabación, botón "Salió bien / Descartar" con motivo, guardado junto a la grabación (`review.json`; se elige y luego se confirma, para que un toque tardío no guarde nada por error).
2. **Hecho.** App: franja con el escenario (verde = sí, naranja = no), instrucción y botón Cancelar en la cuenta regresiva (la confusión de escenario causó un descarte).
3. **Hecho** (`docs/figuras/piloto`, resultados en `docs/piloto.md`). Gráficas del piloto: señal con los toques marcados, promedio sincronizado con el toque, curva de desfase con control, espectros por escenario.
4. **Hecho** (borrador hasta el control 1; `analysis/campaign.py` cuenta las grabaciones y avisa errores). Guía paso a paso para la campaña de diseño (`docs/protocolo.md`).
5. **Hecho** (en la sesión). Explicar con esas gráficas: muestreo, energía y frecuencia.

Reinstalar la app con `adb install -r` conserva las grabaciones del teléfono. No desinstalarla: eso las borra.

## Estado actual

- App de captura (`android/`) instalada en el A14. 8 pruebas JUnit y 27 de pytest pasan. En el teléfono quedan dos grabaciones de prueba del 25 (`..._r02_20261125-...`) marcadas como descartadas; no son datos. `trial_status` en `analysis/trials.py` dice si una grabación es buena, parcial, descartada o sin revisar.
- Piloto: 8 grabaciones en `data/raw/pilot`; resultados en `docs/piloto.md`; 1 descartada y 1 parcial en `data/descartadas.csv`.
- Dispositivo en `docs/dispositivo.md`: 198,8 Hz reales, sin giroscopio.
- Todavía no hay detector: la app solo graba.
- Propuesta: sin comentarios de la profesora hasta el 24 de noviembre.

## Decisiones

- Centro del proyecto: la correlación entre acelerómetro y toque. Es lo último que se recortaría.
- Correlación en tres niveles: promedio sincronizado con el toque, curva de desfase, información mutua sobre la tabla 2x2 como fracción de H(T). Siempre con control de toques desplazados.
- Movimiento: restar el promedio de cada eje por ventana y sumar la potencia de los tres ejes (no magnitud menos g, que casi no ve el movimiento horizontal).
- Ventanas de 2 s. Impulso: pico en ±100 ms dividido por la mediana de los 500 ms previos. El pico llega 10 a 20 ms antes de la hora del toque.
- Potencia y espectro: con las muestras tal como llegan, sin pasarlas a una rejilla uniforme (la interpolación borraba vibraciones rápidas).
- Curva de desfase: pasos de 10 ms, hasta 1 s; el control es el máximo de la curva con toques desplazados 1000 veces.
- Reglas: R1 toques que coinciden = confirmado; R2 energía alta y frecuencia baja = probable; R3 energía alta y frecuencia alta = vibración, no; R4 energía baja = no.
- Umbrales: se eligen con los datos de diseño por exactitud balanceada. El piloto no fija umbrales. Se separan los datos por grabación, no por ventana.
- Resultados con intervalo de confianza de Wilson, por grabación y por escenario.
- Se descarta solo por errores al grabar, nunca por el resultado, y nada se borra.
- Tercer sensor posible: proximidad (ya se graba). Regresión logística: solo comparación opcional al final.
- Límite que hay que declarar: una réplica sísmica comparte la banda de frecuencia de una mano.

## Pendientes que no hay que olvidar

- Celular vibrando: que vibre los 30 s. Los 50,0 Hz medidos pueden ser un alias de 148,8 Hz.
- Parlante: iniciar el tono antes de grabar.
- Verificar la referencia de Mathie et al. (2004), que se citó de memoria.
- Corregir en el artículo lo que la propuesta tenía mal: fórmula del movimiento, máximo de la información mutua y elección del umbral por aciertos.
- Declaración de IA antes de las referencias: qué herramienta, para qué y cómo se verificó.

## Si hay atraso, recortar en este orden

1. Extras: tercer sensor y regresión logística
2. Pruebas de esfuerzo
3. Diseño visual de la app
4. Detector en vivo (se aplican las reglas en Python)

No se recortan la correlación, la evaluación ni el ensayo.
