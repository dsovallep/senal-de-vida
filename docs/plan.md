# Plan y estado del proyecto

Última actualización: 2026-12-15 (interfaz nueva de la app). Entrega: **miércoles 16 de diciembre**, antes de la clase (ver abajo).

**Actualización del 8 de diciembre (correo de la profesora):** David sustenta el **16 de diciembre**. El artículo (plantilla IEEE que ella anexó) y la presentación se suben a Moodle **antes del inicio de esa clase**; no se reciben por correo. Sustentación de **10 minutos máximo**, sin prórroga, más 5 de preguntas. Notas: propuesta 10 %, artículo 30 %, sustentación 60 %. El 9 de diciembre David tiene parcial de otra materia.

Cómo usar este archivo: al empezar, leer "Estado actual" y el día que toca. Al terminar cada parte, actualizar la tabla y el estado.

## Cronograma (unas 2 h por día)

| Día | Trabajo | Al terminar debe existir | Estado |
|---|---|---|---|
| Mar 24 nov | Repositorio, sensores del A14, app de captura, piloto | App grabando y piloto analizado | Hecho |
| Mié 25 | Mejoras de la app, gráficas del piloto, guía de grabación (ver abajo) | App lista para la campaña | Hecho |
| 26 nov a 2 dic | Sin trabajo en el proyecto | | |
| Jue 3 dic | Ensayo corto en Piloto (iPhone y parlante) | Fuentes de vibración probadas | Hecho |
| Vie 4 | Sin trabajo (se corrió un día) | | |
| Sáb 5 | Campaña de diseño; análisis de diseño, reglas y umbrales | 35 grabaciones; reglas congeladas, tag `reglas-v1` (`docs/reglas.md`) | Hecho |
| Dom 6 | Campaña de evaluación (`docs/protocolo-evaluacion.md`); `python analysis/evaluate.py eval` | 35 grabaciones y matriz de confusión (`docs/resultados-eval.md`) | Hecho |
| Dom 6 (tarde) y Lun 7 | Entender las reglas y los resultados (página interactiva) | Explicación hecha | Hecho |
| Mar 8 | Detector en vivo en la app, con las reglas congeladas | Misma respuesta que Python en las 1050 ventanas; instalado en el A14 | Hecho |
| Mié 9 | Parcial de otra materia (sin trabajo en el proyecto) | | |
| Jue 10 | Artículo: introducción y objetivos | Borrador | Hecho |
| Vie 11 a Dom 13 | Sin trabajo en el proyecto | | |
| Lun 14 | Artículo completo y en Word (`docs/articulo/articulo.docx`, se rehace con `python3 docs/articulo/a_word.py`); diapositivas en Canva; guion y banco de preguntas (`docs/exposicion/guion-y-preguntas.md`) | Todo el material | Hecho (falta que David lo revise) |
| **Mar 15** | David: leer el guion con las diapositivas, ensayar 3 veces con cronómetro, estudiar el banco de preguntas, leer el artículo por encima; en la noche subir artículo y presentación (PDF) a Moodle | Todo subido | **Sigue** |
| Mié 16 | Último ensayo; subir artículo y presentación a Moodle temprano, antes de la clase; sustentación | | |

Recorte del 14 de diciembre: el video del detector en vivo sale primero si falta tiempo.

Recortes aplicados el 3 de diciembre, por la semana perdida (orden de la lista de abajo): extras, pruebas de esfuerzo, diseño visual y detector en vivo. Las reglas se aplican en Python. Si se confirma que la entrega es el 12, el 10 y 11 se pueden usar para el detector en vivo, y solo con todo lo demás terminado. La comprobación del alias es opcional: si no da el tiempo, se declara como límite.

En cada sesión, unos 30 minutos son para explicar el concepto del día desde cero, con analogías y con las gráficas propias.

## Trabajo del miércoles 25

1. **Hecho.** App: al terminar cada grabación, botón "Salió bien / Descartar" con motivo, guardado junto a la grabación (`review.json`; se elige y luego se confirma, para que un toque tardío no guarde nada por error).
2. **Hecho.** App: franja con el escenario (verde = sí, naranja = no), instrucción y botón Cancelar en la cuenta regresiva (la confusión de escenario causó un descarte).
3. **Hecho** (`docs/figuras/piloto`, resultados en `docs/piloto.md`). Gráficas del piloto: señal con los toques marcados, promedio sincronizado con el toque, curva de desfase con control, espectros por escenario.
4. **Hecho** (borrador hasta el control 1; `analysis/campaign.py` cuenta las grabaciones y avisa errores). Guía paso a paso para la campaña de diseño (`docs/protocolo.md`).
5. **Hecho** (en la sesión). Explicar con esas gráficas: muestreo, potencia y frecuencia.

Reinstalar la app con `adb install -r` conserva las grabaciones del teléfono. No desinstalarla: eso las borra.

## Estado actual

- **5 de diciembre:** campaña de diseño completa (35 buenas, 3 descartadas por error al grabar). Una (`design_mano_toques_r04_20261205-180839`) se grabó con el escenario de la mano pero era la nº 24, mesa tocando: corregida en `data/correcciones.csv` (no se edita la grabación). Reglas y umbrales en `docs/reglas.md`, congelados con el tag `reglas-v1`: k = 5,8, p0 = 0,0065 m²/s⁴, f0 = 36 Hz. En diseño: 97,2 % por ventana y 35/35 grabaciones (optimista). Resultados y correlación en `docs/resultados-design.md`. 34 pruebas de pytest pasan.
- **6 de diciembre:** evaluación completa (35 buenas, 0 descartadas, orden igual al sorteo). Con las reglas congeladas, 32 de 35 grabaciones bien (`docs/resultados-eval.md`). Por grabación: sensibilidad 20/20, especificidad 12/15 (falla el iPhone vibrando en 3 de 5); por ventana: exactitud balanceada 88,9 %. Las 10 grabaciones con toques superan su control en la curva de desfase; I/H(T) = 52 % (mesa) y 24 % (mano), control ≤ 2 %. Hipótesis sin comprobar para el iPhone: cuando vibra débil, el pico cae en 9 a 9,5 Hz, justo la diferencia entre sus dos tonos (72,4 - 62,9 = 9,5 Hz), como un batido.
- La evaluación usa `python analysis/evaluate.py eval`: escribe `docs/resultados-eval.md` y las figuras. No cambiar `analysis/reglas.json` ni `analysis/rules.py` después del tag.
- App de captura (`android/`) instalada en el A14. 8 pruebas JUnit y 27 de pytest pasan. En el teléfono quedan dos grabaciones de prueba del 25 (`..._r02_20261125-...`) marcadas como descartadas; no son datos. `trial_status` en `analysis/trials.py` dice si una grabación es buena, parcial, descartada o sin revisar.
- Piloto: 8 grabaciones en `data/raw/pilot`; resultados en `docs/piloto.md`; 1 descartada y 1 parcial en `data/descartadas.csv`.
- Dispositivo en `docs/dispositivo.md`: 198,8 Hz reales, sin giroscopio.
- **8 de diciembre:** detector en vivo en la app (botón "Detector en vivo"): una respuesta cada 2 s, la pregunta que decidió y los últimos 30 s juzgados como una grabación. Es la misma regla que `analysis/rules.py`, copiada sin cambios (`android/.../detector`). Comprobado: con las 70 grabaciones da la misma regla que Python en las 1050 ventanas (`StreamDetectorTest`, contra `data/ventanas_python.csv` de `analysis/export_windows.py`), y los umbrales se leen de `reglas.json` en la prueba. En el A14: quieto en la mesa dice NADIE (R2); toques simulados por adb, sin golpe real, dan impulso 2,0 y siguen en NADIE. 18 pruebas JUnit y 34 de pytest pasan. Guía de las gráficas del piloto en `docs/guia-graficas.md`.
- **10 de diciembre:** artículo empezado en `docs/articulo/articulo.md` (texto simple; se pasa a la plantilla IEEE el 13). David pidió que sea muy sencillo: lo tiene que entender y defender línea por línea. Se escribe por secciones y cada una se explica antes de seguir. Borrador: introducción y objetivos.
- **14 de diciembre (2):** David tiene poco tiempo y decidió que Claude escriba el resto. Artículo completo (5 páginas en la plantilla IEEE). Diapositivas en Canva (10, con dos gráficas reales). Guion de unos 9 minutos y banco de 30 preguntas. Clase el 16 a las 4 p. m.
- **14 de diciembre:** marco teórico (sección III) escrito en lenguaje simple, con las tres correcciones a la propuesta y el intervalo de Wilson. Mathie et al. ya no se cita. Falta que David lo revise.
- **15 de diciembre:** interfaz nueva de la app, solo en `android/.../ui`: respuesta grande PERSONA / NADIE, las 4 preguntas como tarjetas y mini gráfica en vivo con los toques. Colores (decisión de David): naranja = persona y toque, porque es lo que se busca; azul = nadie y movimiento. Las diapositivas y las figuras del artículo usan lo mismo; solo las del piloto (`docs/figuras/piloto`) conservan los colores anteriores. El detector, los umbrales y la captura no se tocaron; la gráfica tiene su propio lector del acelerómetro (`MotionTrace`) y el detector sigue a 198,8 Hz. 23 pruebas JUnit (5 nuevas) y 34 de pytest pasan. Capturas en `docs/figuras/app/`.
- **15 de diciembre (2):** la presentación de Canva estaba en otra cuenta y se rehace en la de David. Se arma aquí con `docs/presentacion/figuras.py` y `docs/presentacion/diapositivas.js` (las notas del orador salen del guion) y luego se lleva a Canva. Son 11 diapositivas: la 7 es nueva, para el video del detector. El guion queda en unos 9 min 15 s.
- **15 de diciembre (3):** ajustes de David a la presentación. La portada lleva el nombre del proyecto (Detección de sobrevivientes) y el de la app (Señal de vida). En el guion y las diapositivas se dice "sacudida" en vez de "golpe" (el artículo y la app conservan "golpe"). La diapositiva 6 muestra la medida y el límite de cada pregunta, y la 9 responde la casualidad con conteos: en la mesa 81 de 95 toques coinciden con una sacudida; corridos al azar 1000 veces, lo normal es 15 y lo máximo 29 (en la mano: 77 de 100, 26 y 41). Los calcula `analysis/steps_data.py`, que también escribe los datos de la página interactiva `docs/explicacion/paso-a-paso.html`. Guion: unos 9 min 20 s.
- **15 de diciembre (4):** a pedido de David, la portada y la primera frase del guion llevan el nombre completo del proyecto, igual al título del artículo, en vez de "Detección de sobrevivientes".
- Propuesta: sin comentarios de la profesora hasta el 24 de noviembre.

## Decisiones

- Centro del proyecto: la correlación entre acelerómetro y toque. Es lo último que se recortaría.
- Correlación en tres niveles: promedio sincronizado con el toque, curva de desfase, información mutua sobre la tabla 2x2 como fracción de H(T). Siempre con control de toques desplazados.
- Movimiento: restar el promedio de cada eje por ventana y sumar la potencia de los tres ejes (no magnitud menos g, que casi no ve el movimiento horizontal).
- Ventanas de 2 s. Impulso: pico en ±100 ms dividido por la mediana de los 500 ms previos. El pico llega 10 a 20 ms antes de la hora del toque.
- Potencia y espectro: con las muestras tal como llegan, sin pasarlas a una rejilla uniforme (la interpolación borraba vibraciones rápidas).
- Curva de desfase: pasos de 10 ms, hasta 1 s; el control es el máximo de la curva con toques desplazados 1000 veces.
- Reglas, en el orden en que se preguntan: R1 toques que coinciden = confirmado; R2 potencia baja = no; R3 potencia alta y frecuencia baja = probable; R4 potencia alta y frecuencia alta = vibración, no. (Hasta el 10 de diciembre se llamaban R1, R4, R2 y R3: se cambiaron solo los nombres, a pedido de David, para que el número sea el orden.)
- Umbrales: se eligen con los datos de diseño por exactitud balanceada. El piloto no fija umbrales. Se separan los datos por grabación, no por ventana.
- Resultados con intervalo de confianza de Wilson, por grabación y por escenario.
- Se descarta solo por errores al grabar, nunca por el resultado, y nada se borra.
- Tercer sensor posible: proximidad (ya se graba). Regresión logística: solo comparación opcional al final.
- Límite que hay que declarar: una réplica sísmica comparte la banda de frecuencia de una mano.
- Límite que hay que declarar (visto en vivo el 8 de diciembre): un toque muy suave en la mesa no sacude el celular, R1 no se cumple y, como está quieto, R2 dice NADIE. En las 30 grabaciones de mesa tocando, 94 % de los 189 toques pasaron el umbral (mediana 29 veces la calma; el 10 % más suave, 6,9 o menos). En la mano, 78 %, pero ahí R3 rescata la ventana. Bajar k daría más falsas alarmas (k es el percentil 99 de instantes al azar). No se cambia: las reglas están congeladas.

## Pendientes que no hay que olvidar

- Celular vibrando: resuelto con un iPhone 16 Pro (62,9 Hz, continuo). Saber si es un alias de 135,9 Hz es opcional.
- Parlante: iniciar el tono antes de grabar.
- Corregir en el artículo lo que la propuesta tenía mal: fórmula del movimiento, máximo de la información mutua y elección del umbral por aciertos.
- Declaración de IA antes de las referencias: qué herramienta, para qué y cómo se verificó.

## Si hay atraso, recortar en este orden

1. Extras: tercer sensor y regresión logística
2. Pruebas de esfuerzo
3. Diseño visual de la app
4. Detector en vivo (hecho el 8 de diciembre)

No se recortan la correlación, la evaluación ni el ensayo.
