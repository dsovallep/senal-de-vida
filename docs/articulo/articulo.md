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

## Resumen — borrador

Después de un desastre, saber si alguien está usando un teléfono puede ayudar a encontrar personas con vida. Este trabajo propone que el propio teléfono lo detecte al relacionar dos de sus sensores: un toque real en la pantalla produce, en el mismo instante, un pequeño golpe en el acelerómetro. Se construyó una aplicación Android que graba los dos sensores y decide con cuatro reglas sencillas, basadas en el golpe de cada toque, en la fuerza del movimiento y en qué tan rápido se repite. Las reglas se diseñaron con 35 grabaciones y se evaluaron con otras 35 que no se habían usado. El detector acertó en 32 de 35 grabaciones: reconoció a la persona en las 20 que la tenían y falló solo con otro celular vibrando cerca. Conocer el golpe quitó entre el 24 y el 52 por ciento de la incertidumbre sobre el toque, frente a menos del 2 por ciento por azar.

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

$$\text{golpe} = \frac{\text{pico de } m \text{ en } \pm 100 \text{ ms}}{\text{mediana de } m \text{ antes del toque}}$$

El pico se busca desde 100 ms antes hasta 100 ms después del toque (±100 ms), y la mediana, en el tramo que va de 600 ms a 100 ms antes del toque.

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

## IV. Metodología — borrador

### A. Escenarios

Se probaron siete situaciones, cuatro con persona y tres sin persona (Tabla I). Las tres sin persona son las que más se parecen a una persona: un teléfono quieto y dos máquinas que vibran.

**Tabla I. Escenarios**

| Escenario | ¿Persona? | Qué se hizo |
|---|---|---|
| Quieto en la mesa | No | Teléfono acostado en una mesa, sin nadie cerca |
| Junto a otro celular vibrando | No | Un iPhone 16 Pro vibrando sin parar, a 5 cm, en la misma mesa |
| Sobre un parlante | No | Tono de 60 a 80 Hz; el teléfono encima del parlante |
| En la mano, sin tocar | Sí | Sostenerlo como para leer |
| En la mano, tocando | Sí | Sostenerlo y tocar los círculos de la pantalla |
| En la mesa, tocando | Sí | Teléfono en la mesa; tocar los círculos con el índice |
| En el bolsillo, caminando | Sí | En el bolsillo del pantalón, caminando |

Cada grabación dura 30 s. En los escenarios con toques, la aplicación muestra círculos en lugares y con pausas al azar, para que los toques no sigan un ritmo fijo; hubo unos 20 toques por grabación. De una grabación a otra cambiaron la mano, la postura (sentado o de pie), el tono del parlante y el paso al caminar, y el orden se sorteó.

### B. Dos campañas: diseño y evaluación

Se hicieron dos campañas de 35 grabaciones (siete escenarios, cinco veces cada uno). Con la de **diseño** (5 de diciembre) se eligieron las reglas y sus umbrales. Esos valores se congelaron, y después, con la de **evaluación** (6 de diciembre), que no se había mirado, se midieron los aciertos. Es como estudiar con unos ejercicios y presentar el examen con otros: si se evaluara con los mismos datos del diseño, el resultado sería demasiado optimista.

Una grabación solo se descartaba por un error al grabar, nunca por su resultado. Cada grabación de 30 s da 15 ventanas de 2 s, así que cada campaña tiene 525 ventanas.

### C. Las cuatro reglas

Para cada ventana se hacen cuatro preguntas en orden, y decide la primera que se cumple (Tabla II). Funciona como un portero: primero pregunta si alguien tocó el timbre y a la vez se oyó el golpe en la puerta; si no, si la casa está en silencio; si hay ruido, si son pasos (lentos) o una lavadora (rápida).

**Tabla II. Reglas, en el orden en que se preguntan**

| Regla | Condición | Decisión |
|---|---|---|
| R1 | Hay un toque con un golpe de al menos $k$ veces la calma | Persona (confirmada por los dos sensores) |
| R2 | Potencia menor que $p_0$ | Nadie: el teléfono está quieto |
| R3 | Potencia alta y frecuencia dominante menor que $f_0$ | Persona (probable): manos y pasos son lentos |
| R4 | Potencia alta y frecuencia dominante de $f_0$ o más | Nadie: una máquina que vibra rápido |

Una grabación completa cuenta como "persona" si la mitad o más de sus ventanas lo son.

### D. Cómo se eligieron los umbrales

- **$k = 5{,}8$.** En las grabaciones de diseño sin toques se midió el golpe en 1500 instantes al azar. $k$ es su percentil 99: un instante cualquiera llega a ese valor solo 1 vez de cada 100.
- **$p_0 = 0{,}0065$ m²/s⁴ y $f_0 = 36$ Hz.** Se probaron todas las parejas (161 valores de potencia por 199 de frecuencia) y se midió la exactitud balanceada por ventana. La mejor pareja quedaba justo al borde de algunos puntos, así que se tomó el centro de la zona de parejas que quedan a menos de un punto de la mejor. Así, un cambio pequeño en los datos no cambia la decisión.

### E. Análisis de la correlación

En las 10 grabaciones de evaluación con toques se calcularon la curva de desfase y la información mutua de la sección III, cada una con su control de toques corridos.

## V. Implementación — borrador

**Aplicación de captura.** Se escribió en Kotlin para Android y corre en un Samsung Galaxy A14 con Android 15. Graba el acelerómetro a la mayor frecuencia que permite el teléfono (198,8 Hz medidos, sin muestras perdidas) y cada toque en la pantalla, los dos con el mismo reloj. Así se puede saber si un golpe y un toque ocurrieron en el mismo instante. Al terminar, la persona que graba marca si la grabación salió bien o por qué se descarta.

**Análisis.** Se hizo en Python (NumPy, pandas y Matplotlib). Los programas calculan las medidas, eligen los umbrales con los datos de diseño y producen las tablas y figuras de la evaluación. Tienen pruebas automáticas que comprueban las cuentas.

**Detector en vivo.** Las mismas reglas, con los mismos umbrales, se copiaron a la aplicación. Cada 2 s el teléfono dice "persona" o "nadie" y qué regla decidió. Una prueba automática pasó las 70 grabaciones por el detector de la aplicación y comprobó que da la misma decisión que Python en las 1050 ventanas.

## VI. Resultados — borrador

### A. Aciertos

Con las grabaciones de evaluación y las reglas congeladas, el detector acertó en **32 de las 35 grabaciones** (Tabla III). Reconoció a la persona en las 20 grabaciones que la tenían (sensibilidad del 100 %, intervalo de confianza del 95 %: 84 % a 100 %) y dijo "nadie" en 12 de las 15 sin persona (especificidad del 80 %, de 55 % a 93 %). La exactitud balanceada fue 90 %.

**Tabla III. Matriz de confusión por grabación (evaluación)**

| Realidad \ Detector | Persona | Nadie |
|---|---|---|
| Persona | 20 | 0 |
| Nadie | 3 | 12 |

Por ventana de 2 s, la sensibilidad fue 97 % (291 de 300), la especificidad 81 % (182 de 225) y la exactitud balanceada 88,9 %. En el diseño había sido 97,2 %: bajar un poco al cambiar de datos es lo esperado, y por eso se separaron las campañas.

**Tabla IV. Grabaciones acertadas por escenario (evaluación)**

| Escenario | Acertadas | Regla que más decidió |
|---|---|---|
| Quieto en la mesa | 5 de 5 | R2 (quieto) |
| Sobre un parlante | 5 de 5 | R4 (rápido) |
| Junto a otro celular vibrando | **2 de 5** | R3 (lento): error |
| En la mano, sin tocar | 5 de 5 | R3 (lento) |
| En la mano, tocando | 5 de 5 | R1 (toque con golpe) |
| En la mesa, tocando | 5 de 5 | R1 (toque con golpe) |
| En el bolsillo, caminando | 5 de 5 | R3 (lento) |

La Fig. 1 muestra por qué funcionan R2, R3 y R4: cada punto es una ventana. Las ventanas sin persona quedan abajo (quietas) o a la derecha (rápidas); las de persona, arriba a la izquierda.

**La regla R1 es necesaria.** En "en la mesa, tocando", el teléfono solo se sacude un instante con cada toque y su frecuencia es alta, parecida a la de una máquina. 45 ventanas de ese escenario solo las reconoce R1: sin el toque, R2 o R4 habrían dicho "nadie". Aquí la correlación entre los dos sensores es lo que encuentra a la persona.

### B. La correlación entre los sensores

La Fig. 2 muestra que el golpe de un toque es claramente más grande que el de un instante cualquiera. La Fig. 3 (arriba) muestra el movimiento promedio alrededor de los toques: en la mesa aparece un golpe brusco justo en el instante del toque; en la mano también, pero la mano ya se movía antes, por el gesto del dedo.

En las 10 grabaciones con toques, el pico de la curva de desfase estuvo en 0 o −10 ms, es decir, en el mismo instante del toque, y su correlación (0,11 a 0,31) superó en todas el percentil 99 de su control (0,08 a 0,18) (Fig. 3, abajo).

**Tabla V. Información mutua entre toque (T) y golpe (A), casillas de 200 ms**

| Escenario | $H(T)$ | $I(T;A)$ | $I/H(T)$ | Control |
|---|---|---|---|---|
| En la mesa, tocando | 0,555 bits | 0,287 bits | **52 %** | 2 % |
| En la mano, tocando | 0,574 bits | 0,137 bits | **24 %** | 1 % |

Mirar el acelerómetro quita el 52 % de la incertidumbre sobre el toque en la mesa y el 24 % en la mano. Con los toques corridos al azar, apenas 1 a 2 %. En la mano es menos porque la mano se mueve todo el tiempo y el golpe se distingue menos de la calma.

### C. El error: el celular vibrando

Las tres grabaciones mal juzgadas son del iPhone vibrando. En 43 de sus 75 ventanas, el pico más alto no apareció en la frecuencia de su motor (62,9 Hz) sino cerca de 9 Hz, en la zona de las manos, y R3 dijo "persona". La causa no se comprobó. Puede ser un alias (sección III-A) o la mesa vibrando de otra forma.

## VII. Conclusiones — borrador

Un teléfono puede reconocer, solo con sus sensores, que una persona lo está manipulando. Cuando hay toques, el acelerómetro lo confirma: el golpe aparece en el mismo instante que el toque, mucho más que por azar, y quita entre el 24 % y el 52 % de la incertidumbre sobre él. Con cuatro reglas sencillas, el detector acertó en 32 de 35 grabaciones que no se usaron para diseñarlo, y funciona dentro de la aplicación.

**Límites.**

- Una máquina que vibre lento, como una lavadora o la réplica de un sismo, se mueve tan lento como una mano, y R3 diría "persona". No se probó.
- Un toque muy suave en la mesa casi no sacude el teléfono, así que R1 no se cumple y R2 dice "nadie".
- Los toques solo se pueden leer dentro de la aplicación.
- Una persona inmóvil que no toca el teléfono no se detecta.
- Se usaron un solo teléfono y cinco grabaciones por escenario: por eso los intervalos de confianza son anchos.

**Trabajo futuro.** Probar con más teléfonos y más máquinas, entender por qué falla el iPhone, y sumar un tercer sensor, como el de proximidad, para confirmar.

## Declaración de uso de inteligencia artificial — borrador

Se usó Claude (Anthropic), a través de la herramienta Claude Code, para escribir el código de la aplicación y del análisis, explicar los conceptos teóricos y redactar el texto de este artículo y de la presentación. Las grabaciones las hizo el autor, que también decidió los escenarios, las reglas y qué contar. Todos los números salen de las grabaciones, procesadas por los programas del proyecto. Las cuentas se verificaron con pruebas automáticas, y el detector de la aplicación se comparó con Python en las 1050 ventanas. El autor revisó el texto.

## Referencias

Lathi, B. P., y Ding, Z. (2025). *Modern digital and analog communication systems* (5.ª ed.). Oxford University Press.

Wilson, E. B. (1927). Probable inference, the law of succession, and statistical inference. *Journal of the American Statistical Association, 22*(158), 209–212. https://doi.org/10.1080/01621459.1927.10502953

Xu, Z., Bai, K., y Zhu, S. (2012). TapLogger: Inferring user inputs on smartphone touchscreens using on-board motion sensors. En *Proceedings of the Fifth ACM Conference on Security and Privacy in Wireless and Mobile Networks* (pp. 113–124). ACM. https://doi.org/10.1145/2185448.2185465

## Figuras

- Fig. 1: `docs/figuras/design/1_energia_y_frecuencia.png`. Cada ventana de 2 s según su frecuencia dominante y su potencia, con las líneas de $p_0$ y $f_0$ (diseño).
- Fig. 2: `docs/figuras/design/2_golpe_del_toque.png`. El golpe de los toques frente al de instantes al azar, con la línea de $k$ (diseño).
- Fig. 3: `docs/figuras/eval/correlacion.png`. Arriba, el movimiento alrededor de cada toque; abajo, la curva de desfase de cada grabación con su control (evaluación).
