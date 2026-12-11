# Borrador del artículo

Se escribe aquí en texto simple y al final (domingo 13) se pasa a la plantilla IEEE (`../../../IEEE template.docx`), como pide la misma plantilla: "primero el contenido, después el formato".

Reglas para escribirlo:

- Frases cortas y en español sencillo. Cada término se explica la primera vez que aparece.
- Solo los conceptos que el proyecto usa de verdad. Ninguna fórmula que David no pueda explicar en voz alta.
- Cada número sale de `docs/resultados-eval.md`, `docs/resultados-design.md` o `docs/reglas.md`.
- Estado de cada sección: **pendiente**, **borrador** (escrita, falta que David la revise) o **revisada**.

---

## Título

Detección de una persona que manipula un teléfono Android mediante la correlación entre el acelerómetro y la pantalla táctil

David Sneider Ovalle Pineda. Ingeniería de Sistemas y Computación, Universidad Nacional de Colombia, Bogotá. dsovallep@unal.edu.co

## Resumen — pendiente (se escribe al final)

Idea: en 5 frases, el problema, la idea de los dos sensores, lo que se hizo, el resultado principal y el límite principal. Sin fórmulas ni símbolos (lo pide la plantilla).

Palabras clave: acelerómetro, pantalla táctil, muestreo, potencia, frecuencia dominante, información mutua, detección.

## I. Introducción — borrador

Después de un desastre, como un terremoto, los rescatistas necesitan saber dónde hay personas con vida. Un teléfono que alguien está usando es una buena pista: probablemente cerca hay una persona. Este trabajo responde a la pregunta: *¿puede el propio teléfono saber, con sus sensores, que una persona lo está manipulando?*

Cada sensor, por separado, tiene un punto débil. La pantalla táctil es la prueba más directa de que hay una persona, pero también puede registrar toques falsos, por ejemplo con agua o escombros sobre ella. El acelerómetro, el sensor que mide cómo se mueve el teléfono, siempre está funcionando, pero se mueve igual con una mano que con la vibración de una máquina.

La idea central del proyecto es que **un toque real sacude un poco el teléfono**. En el mismo instante del toque, el acelerómetro registra un pequeño golpe. Este efecto es tan claro que otros autores lograron adivinar en qué parte de la pantalla tocaba una persona usando solo el acelerómetro (Xu et al., 2012). Por eso, si los dos sensores dicen lo mismo al mismo tiempo, la evidencia es más fuerte que la de cada uno por separado.

Para probarlo se hizo una aplicación que graba los dos sensores en un Samsung Galaxy A14. Con ella se hicieron 70 grabaciones de 30 s en siete situaciones, con persona y sin persona. Con la mitad de las grabaciones se eligieron cuatro reglas de decisión y sus umbrales; con la otra mitad, que no se había mirado, se midió cuánto aciertan.

El resto del artículo está organizado así: la sección II presenta los objetivos; la III, los conceptos que se usan; la IV, cómo se hicieron las pruebas; la V, la aplicación y el análisis; la VI, los resultados, y la VII, las conclusiones y los límites.

## II. Objetivos — borrador

**Objetivo general.** Construir una aplicación Android que decida, con reglas, si una persona está manipulando el teléfono, a partir de la correlación entre el acelerómetro y la pantalla táctil, y medir qué tanto acierta con pruebas controladas.

**Objetivos específicos.**

1. Grabar el acelerómetro y los toques en la pantalla con la misma hora, para poder saber si un golpe y un toque ocurrieron en el mismo instante.
2. Cortar la señal del acelerómetro en tramos de 2 s y medir dos cosas en cada uno: qué tan fuerte se mueve el teléfono (potencia) y qué tan rápido se repite ese movimiento (frecuencia dominante).
3. Medir la relación entre los dos sensores: si el golpe aparece justo cuando hay un toque y cuánta información da uno sobre el otro (información mutua).
4. Diseñar cuatro reglas que decidan "persona" o "nadie" y ponerlas a funcionar dentro de la aplicación.
5. Medir los aciertos con grabaciones que no se usaron para diseñar las reglas: cuántas veces reconoce a la persona cuando la hay y cuántas veces dice "nadie" cuando no la hay.

## III. Marco teórico — pendiente

Lo que irá, en este orden (cada concepto: qué es, una frase de por qué se usa aquí y, si hace falta, una fórmula corta):

- A. Muestreo y Nyquist: el sensor toma 198,8 muestras por segundo, así que solo ve vibraciones de hasta unos 100 Hz.
- B. Movimiento y potencia: quitar el promedio de cada eje (la gravedad) y promediar los cuadrados. *Corrige la fórmula de la propuesta (magnitud menos g), que casi no veía el movimiento de lado.*
- C. Frecuencia dominante con la transformada de Fourier: la "nota" más fuerte del movimiento.
- D. El golpe del toque: pico cerca del toque dividido entre la calma de antes.
- E. Correlación en el tiempo y el control con toques desplazados.
- F. Entropía e información mutua. *Corrige la propuesta: el máximo es H(T), no 1 bit.*
- G. Decisión con umbral, matriz de confusión, sensibilidad, especificidad y exactitud balanceada. *Corrige la propuesta: los umbrales se eligen por exactitud balanceada, no por total de aciertos.*

## IV. Metodología — pendiente

Lo que irá: los siete escenarios (tabla), las dos campañas (diseño y evaluación, 35 grabaciones cada una), las cuatro reglas (tabla) y cómo se eligió cada umbral (k, p0, f0).

## V. Implementación — pendiente

Lo que irá: la aplicación de captura (Kotlin), el análisis en Python y el detector en vivo, comprobado contra Python en las 1050 ventanas.

## VI. Resultados — pendiente

Lo que irá: matriz de confusión por grabación y por ventana, la tabla por escenario, la correlación (promedio alrededor del toque, curva de desfase e información mutua) y por qué falla el iPhone vibrando.

## VII. Conclusiones — pendiente

Lo que irá: qué se logró, los límites (una réplica de un sismo, o una máquina que vibra lento, como una lavadora centrifugando a unos 20 Hz, se mueve tan lento como una mano y la R2 diría "persona"; no se probó; un toque muy suave en la mesa no sacude el teléfono; los toques solo se leen dentro de la aplicación; una persona inmóvil no se detecta; un solo teléfono) y qué se podría hacer después.

## Declaración de uso de inteligencia artificial — pendiente

Qué herramienta, para qué partes y cómo se verificó.

## Referencias — pendiente

Lathi y Ding (2025); Xu et al. (2012); Mathie et al. (2004), que hay que verificar.
