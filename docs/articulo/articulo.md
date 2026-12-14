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

## III. Marco teórico — borrador

### A. Muestreo

El acelerómetro no mide todo el tiempo. Toma una medida, llamada *muestra*, cada cierto tiempo. En el teléfono usado toma 198,8 muestras por segundo: su *frecuencia de muestreo* es $f_s = 198{,}8$ Hz (un hercio, Hz, es "una vez por segundo"). Cada muestra trae tres números, uno por eje (x, y, z), en m/s².

Medir a saltos tiene un riesgo, como en una película: si la cámara toma pocas fotos por segundo, una rueda que gira rápido parece girar lento. El teorema de Nyquist dice cuándo no pasa: para ver bien una vibración de $B$ Hz hay que tomar más de $2B$ muestras por segundo (Lathi y Ding, 2025). Con 198,8 Hz, el teléfono ve bien las vibraciones de hasta $f_s/2 = 99{,}4$ Hz. Una vibración más rápida no desaparece: aparece disfrazada de una más lenta. A ese disfraz se le llama *alias*.

### B. Movimiento y potencia

Aunque el teléfono esté quieto, el acelerómetro marca unos 9,8 m/s²: es la gravedad. Para quedarse solo con el movimiento hay que quitarla. La señal se corta en *ventanas*, tramos seguidos de 2 s ($N = 398$ muestras). Como la gravedad casi no cambia en 2 s, basta con restar a cada eje su promedio en la ventana.

Lo fuerte que se mueve el teléfono en una ventana se mide con la *potencia* $P$, el promedio de los cuadrados de lo que queda:

$$P = \frac{1}{N}\sum_{n=1}^{N}\left[(x_n-\bar x)^2+(y_n-\bar y)^2+(z_n-\bar z)^2\right]$$

donde $x_n$ es la muestra número $n$ del eje x y $\bar x$ es el promedio de ese eje en la ventana (igual para y, z). Se eleva al cuadrado para que un movimiento hacia un lado y otro hacia el lado contrario se sumen en vez de cancelarse. Se mide en m²/s⁴. Un teléfono quieto da casi 0.

*Corrección a la propuesta.* La propuesta le restaba la gravedad al tamaño total de la aceleración ($|a| - g$). Eso casi no ve el movimiento de lado. La gravedad es una flecha de 9,81 m/s² hacia abajo; si un empujón de lado le suma 0,5 m/s², la flecha nueva mide $\sqrt{9{,}81^2+0{,}5^2} \approx 9{,}82$, apenas 0,01 más. Restando el promedio de cada eje, el 0,5 se ve completo.

### C. Frecuencia dominante

Además de qué tan fuerte, importa qué tan rápido se repite el movimiento. Una mano mueve el teléfono despacio, pocas veces por segundo. El motor de una máquina lo hace vibrar rápido, decenas de veces por segundo.

Para saberlo se usa la *transformada discreta de Fourier* (DFT). Así como el oído separa las notas de un acorde, la DFT separa la señal de una ventana en las frecuencias que la forman y dice cuánta potencia hay en cada una (Lathi y Ding, 2025):

$$X_k=\sum_{n=0}^{N-1} x_n\, e^{-j2\pi kn/N}, \qquad f_k = k\,\frac{f_s}{N}$$

Con ventanas de 2 s, las frecuencias $f_k$ van de 0,5 en 0,5 Hz. Se hace para cada eje, se suman las potencias $|X_k|^2$ de los tres ejes, y la *frecuencia dominante* es la del pico más alto (sin contar las menores de 0,5 Hz). Antes, los bordes de la ventana se bajan suavemente a cero (ventana de Hann), para que el corte brusco no invente frecuencias que no existen.

### D. El golpe de un toque

Para ver golpes cortos se usa otra medida del movimiento, $m_n$. A cada eje se le resta el promedio de las 51 muestras que la rodean (un cuarto de segundo), y se toma el tamaño de lo que queda: $m_n=\sqrt{\Delta x_n^2+\Delta y_n^2+\Delta z_n^2}$.

El golpe de un toque se compara con la calma de justo antes:

$$\text{golpe} = \frac{\text{pico de } m \text{ entre 100 ms antes y 100 ms después del toque}}{\text{mediana de } m \text{ entre 600 ms y 100 ms antes del toque}}$$

Es una comparación relativa, porque un mismo grito se nota mucho en una biblioteca y poco en una fiesta: un teléfono en la mano nunca está del todo quieto y uno en la mesa sí. La *mediana* es el valor del medio cuando se ordenan los datos; a diferencia del promedio, un salto aislado no la cambia. Si el golpe es al menos $k$ veces la calma, el toque *coincide* con un golpe. El valor de $k$ se explica en la sección IV.

*Corrección a la propuesta.* La propuesta comparaba el golpe con un número fijo, que no sirve a la vez para la mesa y para la mano.

### E. Correlación en el tiempo y control

La sección D mira cada toque por separado. Para mirar una grabación entera, el tiempo se corta en casillas de 10 ms y se arman dos series: $T_n$ vale 1 si en esa casilla empezó un toque y 0 si no; $M_n$ es el promedio de $m$ en esa casilla.

El *coeficiente de correlación* $r$ (de Pearson) mide si dos series suben juntas. Va de −1 a 1: cerca de 0 quiere decir que no tienen relación, y cerca de 1, que cuando una sube la otra también. La *curva de desfase* corre una serie respecto a la otra, de 10 en 10 ms hasta 1 s hacia cada lado, y calcula $r$ en cada corrimiento. Si el pico de la curva está cerca de 0 ms, el golpe ocurre en el mismo instante que el toque.

Falta saber cuánto $r$ puede salir por pura casualidad. Para eso está el *control*: se corren todos los toques juntos una cantidad al azar, más de 1 s, 1000 veces. Así conservan su ritmo, pero ya no están en su sitio. Si el $r$ real supera el *percentil 99* del control (el valor que solo 1 de cada 100 intentos al azar supera), la relación no es casualidad.

### F. Entropía e información mutua

Ahora el tiempo se corta en casillas de 200 ms, y en cada una se hacen dos preguntas de sí o no: $T$, ¿empezó un toque?, y $A$, ¿hubo un golpe? Para $A$ se usa la misma prueba de la sección D con el mismo $k$: el pico de la casilla contra la mediana de los 500 ms anteriores.

La *entropía* mide, en bits, cuánta incertidumbre hay sobre una pregunta (Lathi y Ding, 2025):

$$H(T) = -\sum_{t} p(t)\log_2 p(t)$$

donde $p(t)$ es la probabilidad de cada respuesta. Una moneda equilibrada tiene 1 bit: no hay forma de adivinarla. Si hay toque solo en 1 de cada 7 casillas, es fácil adivinar ("no hubo toque") y la entropía baja a unos 0,59 bits.

La *información mutua* mide cuánta incertidumbre sobre $T$ se quita al conocer $A$. Por ejemplo, saber que está nublado hace menos incierto si va a llover:

$$I(T;A) = H(T) - H(T\mid A)$$

donde $H(T\mid A)$ es la incertidumbre que queda sobre el toque después de mirar el acelerómetro. Se calcula con una tabla 2×2 que cuenta las casillas con toque y golpe, toque sin golpe, golpe sin toque y ninguno de los dos.

*Corrección a la propuesta.* La propuesta decía que $I(T;A)$ podía llegar a 1 bit. No es así: mirar $A$ no puede quitar más incertidumbre de la que hay, así que $I(T;A) \le H(T)$, y $H(T)$ es menor que 1 bit porque los toques son poco frecuentes. Por eso se informa la fracción $I(T;A)/H(T)$: 100 % quiere decir que el golpe dice exactamente cuándo hubo un toque, y 0 %, que no dice nada. También se compara con el control de toques corridos.

### G. Decisión y medida de los aciertos

Decidir con un *umbral* es comparar una medida con un número fijo, como un termómetro: más de 38 °C es fiebre. Es la misma idea del detector de un sistema de comunicación digital (Lathi y Ding, 2025): un umbral muy bajo da falsas alarmas y uno muy alto deja pasar casos reales.

Los aciertos se cuentan en una *matriz de confusión*:

| | Dijo "persona" | Dijo "nadie" |
|---|---|---|
| **Había persona** | Verdadero positivo (VP) | Falso negativo (FN) |
| **No había persona** | Falso positivo (FP) | Verdadero negativo (VN) |

La *sensibilidad*, $\text{VP}/(\text{VP}+\text{FN})$, dice qué parte de las veces con persona la reconoce. La *especificidad*, $\text{VN}/(\text{VN}+\text{FP})$, dice qué parte de las veces sin persona dice "nadie". La *exactitud balanceada* es el promedio de las dos.

*Corrección a la propuesta.* La propuesta elegía los umbrales por el total de aciertos. Como hay cuatro escenarios con persona y tres sin, un detector que siempre dice "persona" acertaría 4 de 7 (57 %) sin mirar nada. Su exactitud balanceada es 50 % (100 % y 0 %), lo mismo que lanzar una moneda, que es lo que de verdad vale.

Con pocas grabaciones, un porcentaje es poco seguro: acertar 5 de 5 no prueba que siempre acierte. Por eso cada resultado lleva un *intervalo de confianza* del 95 % de Wilson, el rango donde probablemente está el acierto real (Wilson, 1927). Para 5 de 5 va de 57 % a 100 %.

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

Lathi y Ding (2025); Xu et al. (2012); Wilson (1927). Mathie et al. (2004) ya no se cita: el marco teórico no usa su dato.
