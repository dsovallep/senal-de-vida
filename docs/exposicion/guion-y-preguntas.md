# Sustentación: guion y banco de preguntas

Miércoles 16 de diciembre, 4:00 p. m. 10 minutos máximo (sin prórroga) y 5 de preguntas.

## Cómo usar esta hoja

1. Lee una vez las **6 ideas clave** (abajo). Casi todas las preguntas se responden con una de ellas.
2. Lee el guion con las diapositivas abiertas.
3. Ensaya 3 veces en voz alta con cronómetro. No memorices palabra por palabra: di la idea con tus palabras. Las frases en **negrita** sí conviene decirlas tal cual.
4. Estudia el banco de preguntas: primero las de la profesora marcadas con ★.

## Dos palabras que no son lo mismo

- **Toque**: lo que siente la pantalla.
- **Sacudida**: lo que siente el acelerómetro, el brinquito del teléfono. En el artículo y en la app se llama "golpe": es lo mismo. Si alguien pregunta: "golpe y sacudida son la misma cosa, el salto que mide el acelerómetro".

Para entender cada parte con juegos y tus datos reales: `docs/explicacion/paso-a-paso.html`.

## Las 6 ideas clave

| # | Idea | Frase para recordarla |
|---|---|---|
| 1 | Un toque sacude el teléfono | "Los dos sensores dicen lo mismo al mismo tiempo." |
| 2 | Fuerte y rápido | "Potencia es qué tan fuerte; frecuencia, qué tan rápido." |
| 3 | Mano lenta, máquina rápida | "Por eso la frecuencia separa a la persona de la máquina." |
| 4 | Comparar contra la suerte | "De 95 toques, 81 vinieron con sacudida; al azar serían unos 15." |
| 5 | Información mutua | "Cuánto ayuda el acelerómetro a adivinar el toque, en porcentaje." |
| 6 | Diseño separado del examen | "Elegí las reglas con unas grabaciones y las probé con otras." |

## Puentes con Sistemas Inteligentes (semanas 1 a 6)

Varias ideas del proyecto ya las estudiaste en Sistemas Inteligentes con otro nombre. Si una parte de aquí no te queda clara, piensa en su pareja de allá. En el guion y en el banco, las marcas **[SI: …]** te recuerdan cuál es. Son notas para ti: no hace falta decirlas en voz alta.

| En el proyecto | En Sistemas Inteligentes | Por qué es lo mismo |
|---|---|---|
| Entropía H(T) | Entropía de los árboles | La misma fórmula con log₂. 50/50 da 1 bit y un montón puro da 0. Mis toques son raros, por eso H(T) = 0,56 y no 1. |
| Información mutua I(T;A) = H(T) − H(T\|A) | **Ganancia de información** de un árbol | Es la misma cuenta: la entropía del padre menos el promedio *ponderado* de los hijos. Aquí el "padre" es "¿hubo toque?" y la pregunta que divide es "¿hubo sacudida?". |
| Las 4 reglas en orden | Un **árbol de decisión** pequeño, hecho a mano | Cada regla es un corte con un umbral (k, p0, f0) y cada hoja dice "persona" o "nadie". |
| El detector | Un **agente reactivo simple** (S2) | Percibe (acelerómetro y pantalla), aplica reglas condición → acción y no recuerda nada: cada ventana de 2 s se decide sola. |
| Bajo los escombros | Propiedades del entorno (S2) | *Parcialmente observable*: no ve a la persona, solo lo que hace con el teléfono. Además es *estocástico* y *continuo*. |
| 35 de diseño y 35 de evaluación | Los **tres montones**: train, validación y test (S6) | Diseño = entrenar y evaluación = test. Congelar las reglas antes de mirar la evaluación evita una **fuga de datos**. |
| 97 % en diseño contra 89 % en evaluación | **Sobreajuste**, sesgo y varianza (S6) | Con los datos con que eliges las reglas siempre te va mejor. Por eso se usaron reglas simples y no un modelo grande. |
| Sensibilidad, especificidad y la tabla de aciertos | **Matriz de confusión** (S6) | Sensibilidad = de los que sí eran, cuántos atrapé. Especificidad = de los que no eran, cuántos dejé pasar bien. |
| Exactitud balanceada | La **trampa de la exactitud** y la "droga muy rara" (S6) | Con clases desiguales, decir siempre lo mismo saca buena nota sin mirar nada. |
| Elegir k para 1 falsa alarma de cada 100 | **Costos y umbral**, ROC (S6) | Subir el umbral da menos falsas alarmas pero deja escapar toques suaves. Es el mismo tira y afloja de la curva ROC. |
| H(T\|A) y "dado que hubo sacudida" | Probabilidad condicional y **Bayes** | La entropía condicional usa P(toque \| sacudida), que es la misma "probabilidad sabiendo que" de las maletas. |

## Video del detector (36 s)

| Segundos | Qué haces | Qué debe salir |
|---|---|---|
| 0–8 | Nada, manos afuera | NADIE (pregunta 2) |
| 8–18 | Tocas firme, sin levantarlo, una vez por segundo | PERSONA (pregunta 1) |
| 18–26 | Quitas las manos | vuelve a NADIE |
| 26–36 | Lo levantas y lo sostienes sin tocar | PERSONA (pregunta 3) |

Se graba con el iPhone, en horizontal y sin apoyarlo en la misma mesa. Empezar cuando ya diga NADIE: cada cambio tarda de 2 a 4 segundos.

## Guion (unos 9 minutos y 20 segundos)

### 1. Portada (20 s)

"Buenas tardes. Mi proyecto se llama **Detección de una persona que manipula un teléfono Android mediante la correlación entre el acelerómetro y la pantalla táctil**. La aplicación que hice se llama **Señal de vida**. El proyecto responde una pregunta: **¿hay alguna persona manipulando el teléfono?**"

### 2. El problema (35 s)

"¿Y por qué queremos responder esa pregunta? Porque en casos como un terremoto, los rescatistas necesitan saber dónde hay personas con vida. Si un teléfono bajo los escombros está siendo manipulado, es muy probable que sea una persona la que lo está haciendo.

Entonces, lo que buscamos es que **el mismo teléfono nos indique que una persona lo está manipulando**, solo con sus sensores."

### 3. La idea (1 min 5 s)

"Usé dos sensores. La pantalla, que siente los **toques**, y el acelerómetro, que siente las **sacudidas**, o sea, cuándo se mueve el teléfono.

Cada uno solo tiene un punto débil. La pantalla puede marcar toques falsos, por ejemplo con agua encima. Y el acelerómetro se mueve igual con una mano que con una máquina.

Pero hay algo que los une: **un toque real sacude un poquito el teléfono.** En esta gráfica, la línea naranja es el instante del toque y la azul es el movimiento: justo en el toque aparece la sacudida. Si los dos sensores avisan al mismo tiempo, es muy difícil que sea casualidad."

### 4. Cómo probé la idea (55 s)

"Les cuento cómo probé la idea. Con Señal de vida, en mi Samsung A14, grabé los dos sensores al mismo tiempo. El acelerómetro mide casi 200 veces por segundo.

Grabé siete situaciones: cuatro con persona, como tenerlo en la mano o caminar con él en el bolsillo, y tres sin persona que lo pueden engañar: quieto en la mesa, al lado de otro celular vibrando y encima de un parlante.

En total, 70 grabaciones de 30 segundos. **Con 35 diseñé las reglas y las otras 35 las guardé para el examen final.** Es como estudiar con unos ejercicios y presentar el examen con otros."

*[SI: train y test, fuga de datos]*

### 5. Qué se mide (1 min 25 s)

"Después de grabar las 70 muestras, ¿qué se hizo con ellas? Un programa las dividió en pedazos de 2 segundos, y en cada pedazo midió tres cosas. El detector de la app hace lo mismo en vivo.

Primero, **la fuerza**: qué tan fuerte se mueve el teléfono. Se llama potencia. Le quito la gravedad, como cuando uno pone la balanza en cero con el plato encima. Y elevo al cuadrado para que ir a un lado y volver no se cancelen.

Segundo, **la rapidez**: qué tan rápido se repite el movimiento. Para eso uso la transformada de Fourier, que es como la máquina que separa monedas: le entra el movimiento revuelto y salen torres, una por cada ritmo. Yo miro la torre más alta. Una mano es lenta; un motor es rápido.

Y tercero, **la sacudida del toque**: cuántas veces más grande es que la calma de justo antes. Es como cuando los rescatistas piden silencio: el mismo golpecito se oye con las máquinas apagadas y se pierde con ellas prendidas."

### 6. Las 4 reglas (1 min 30 s)

"Con esas medidas, el teléfono decide como un portero que hace cuatro preguntas en orden. La primera que diga sí, decide.

Una: ¿hubo un toque con sacudida, de al menos 5,8 veces la calma? Hay una persona, y lo confirman los dos sensores.

Dos: ¿la fuerza es casi cero? Está quieto: no hay nadie.

Tres: ¿se mueve lento, a menos de 36 veces por segundo? Es una persona. Y cuatro: ¿más rápido que eso? Es una máquina: nadie.

¿De dónde salieron esos límites? De las grabaciones de diseño. **El 5,8 es una sacudida que, sin toque, solo aparece 1 de cada 100 veces por suerte.** Los otros dos son como una cerca entre dos rebaños: la puse en la mitad del espacio vacío. En el mapa, lo naranja tiene persona, lo azul no, y las líneas negras son esas cercas."

*[SI: es un árbol de decisión pequeño; los umbrales son los cortes. El detector es un agente reactivo simple.]*

### 7. El detector en vivo (35 s, hablando sobre el video)

"Este es el detector funcionando en mi teléfono. Quieto en la mesa dice **nadie**. Ahora lo toco: cada raya naranja es un toque, y en ese mismo instante sube el movimiento. Dice **persona**, por la primera pregunta. Quito las manos y vuelve a nadie. Y si solo lo sostengo, sin tocarlo, se mueve lento, como una mano: persona, por la tercera pregunta."

### 8. Resultados (45 s)

"Con las 35 grabaciones nuevas, que no usé para diseñar: **acertó en 32 de 35.**

Cuando había persona la reconoció las 20 veces. Cuando no había, acertó 12 de 15.

Los tres errores fueron con el otro celular vibrando: a veces el teléfono veía esa vibración como si fuera lenta, como una mano. No comprobé por qué, y lo dejo como trabajo futuro."

*[SI: matriz de confusión; 20/20 es la sensibilidad y 12/15 la especificidad]*

### 9. ¿Es casualidad? (1 min 20 s)

"Falta una duda: ¿el toque y la sacudida van juntos de verdad, o coincidieron por suerte?

Para saberlo los conté. **De 95 toques en la mesa, 81 vinieron con su sacudida.** Después hice trampa a propósito: corrí los toques a otros momentos, al azar, y volví a contar. Lo normal fue que coincidieran solo 15. Lo repetí 1000 veces y **nunca pasó de 29**. Si lo real fuera suerte, también daría cerca de 15. Dio 81, entonces no es casualidad.

Con la información mutua, que es del curso, eso se vuelve un solo número: cuánta duda sobre el toque me quita mirar el acelerómetro. En la mesa quita **el 52 %**. En la mano, el 24 %, porque la mano siempre se mueve un poco. Y con los toques al azar, 2 % o menos."

*[SI: la información mutua es la ganancia de información de los árboles. Si la profesora pregunta cómo se calcula, piensa en el árbol: entropía del padre menos el promedio ponderado de los hijos.]*

### 10. Límites y conclusión (45 s)

"También tiene límites. Una máquina lenta, como una lavadora o la réplica de un sismo, parecería una persona. Un toque muy suave en la mesa casi no sacude el teléfono. Una persona inmóvil no se detecta. Y solo probé un teléfono.

Conclusión: **dos sensores juntos dicen más que cada uno por separado**, y con cuatro reglas sencillas el teléfono reconoció a la persona en todas las pruebas en que estaba."

### 11. Gracias (5 s)

"Muchas gracias. ¿Preguntas?"

## Banco de preguntas

Cada respuesta: lo que dices (1 o 2 frases) y, entre corchetes, la idea clave que la sostiene. Si no sabes algo, di lo que sí sabes y luego: **"Eso no lo comprobé; mi hipótesis es…"**. Es mejor que inventar.

### Preguntas de compañeros (funcionamiento y situaciones)

1. **¿Funciona si el teléfono está bloqueado o con otra app abierta?**
   No. Los toques solo se pueden leer dentro de mi app; Android no deja leerlos en otras apps, por privacidad. Por fuera de la app solo se sabe si la pantalla se prendió o se desbloqueó. Lo puse como límite.

2. **¿Y si la persona está inconsciente o inmóvil?**
   No la detecta: si nadie toca ni mueve el teléfono, está quieto, y la regla 2 dice "nadie". Es un límite.

3. **¿Y si el teléfono está en el bolsillo de alguien que camina?**
   Lo detecta: caminar mueve el teléfono despacio y con fuerza, y la regla 3 dice "persona". Acertó 5 de 5. [Idea 3]

4. **¿Un perro o un gato que lo pisa?**
   No lo probé. Si lo pisa en la pantalla habría toque y sacudida, así que probablemente diría "persona". Sería una falsa alarma.

5. **¿Un temblor no lo confundiría?**
   Sí, ese es el límite principal: un sismo mueve el teléfono lento, como una mano, y la regla 3 diría "persona". No lo probé. [Idea 3]

6. **¿Gasta mucha batería?**
   No lo medí. Lee el acelerómetro unas 200 veces por segundo y hace cuentas sencillas cada 2 segundos, nada pesado.

7. **¿Avisa a los rescatistas?**
   No. La profesora definió el alcance: solo detectar en el teléfono. Avisar a otros dispositivos sería el siguiente paso.

8. **¿Funciona en cualquier celular?**
   Solo lo probé en un Samsung A14. Los umbrales podrían cambiar en otro teléfono, porque cada acelerómetro es distinto. Es trabajo futuro.

9. **¿Por qué no usar la cámara o el micrófono?**
   La profesora pidió el acelerómetro y el toque. Además gastan más batería y tienen más problemas de privacidad.

10. **¿Por qué usaste un parlante y otro celular?**
    Porque son las situaciones sin persona que más se parecen a una: algo que hace vibrar el teléfono. Si solo probara un teléfono quieto, sería un examen demasiado fácil.

### Preguntas de la profesora (técnicas)

★ = las más probables.

1. ★ **¿Cuál es la frecuencia de muestreo y qué dice Nyquist?**
   198,8 Hz. Nyquist dice que para ver una vibración de B Hz hay que muestrear a más de 2B; entonces veo bien hasta unos 99 Hz. Lo más rápido aparece disfrazado de algo más lento, y eso se llama alias.

2. ★ **¿Qué es la entropía?**
   Cuánta incertidumbre hay sobre algo, en bits. Una moneda tiene 1 bit porque no se puede adivinar. Si casi nunca hay toque, es fácil adivinar "no hubo", y la entropía es menor: unos 0,56 bits en mis datos. [SI: entropía de los árboles]

3. ★ **¿Qué es la información mutua y cómo la calculaste?**
   Cuánta incertidumbre sobre el toque se quita al mirar la sacudida: I(T;A) = H(T) − H(T|A). Corté el tiempo en casillas de 200 ms, en cada una pregunté "¿hubo toque?" y "¿hubo sacudida?", y conté una tabla de 2×2. [Idea 5] [SI: es la ganancia de información: H(padre) − promedio ponderado de H(hijos)]

4. ★ **¿Por qué la presentas en porcentaje y no en bits?**
   Porque el máximo no es 1 bit, es H(T): no puedo quitar más duda de la que hay. Entonces divido por H(T): 52 % en la mesa, 24 % en la mano. En la propuesta yo había dicho 1 bit, y eso estaba mal; lo corregí. [Idea 5]

5. ★ **¿Para qué la transformada de Fourier?**
   Para saber qué tan rápido se repite el movimiento. Separa la señal en frecuencias y tomo la más fuerte, la frecuencia dominante. La mano se mueve lento y la máquina rápido. [Ideas 2 y 3]

6. ★ **¿Cómo elegiste los umbrales?**
   k (la sacudida): en grabaciones sin toques medí 1500 instantes al azar, y k es el valor que solo 1 de cada 100 supera. p0 y f0 (fuerza y rapidez): probé todas las parejas y elegí la que más acierta con la exactitud balanceada, tomando el centro de la zona buena. Todo con los datos de diseño. [Idea 6] [SI: costos y umbral]

7. ★ **¿Por qué exactitud balanceada y no el porcentaje de aciertos?**
   Porque hay 4 situaciones con persona y 3 sin. Un detector que siempre dice "persona" acertaría el 57 % sin mirar nada. La balanceada promedia los aciertos con persona y sin persona, y ahí ese detector saca 50 %, igual que una moneda. [SI: la trampa de la exactitud]

8. ★ **¿Qué es el control con toques desplazados?**
   Muevo todos los toques juntos a un momento equivocado, 1000 veces. Así veo cuánta relación sale por pura suerte. En la mesa coincidieron 81 de 95 toques; corridos al azar, lo normal fue 15 y lo máximo 29. En la mano, 77 de 100 contra 26 y 41. Y en la curva de correlación, lo real le ganó al percentil 99 del azar en las 10 grabaciones. [Idea 4]

9. **¿Qué es la correlación y la curva de desfase?**
   La correlación r mide si dos señales suben juntas (de −1 a 1). La curva corre una señal respecto a la otra y mide r en cada corrimiento. El pico quedó en 0 ms: la sacudida ocurre en el mismo instante que el toque. [Idea 1]

10. **¿Qué es la potencia?**
    El promedio del cuadrado del movimiento en 2 segundos, después de quitar el promedio de cada eje, que es la gravedad. Se eleva al cuadrado para que moverse a un lado y al otro no se cancele. [Idea 2]

11. **¿Por qué no "magnitud menos gravedad", como en tu propuesta?**
    Porque casi no ve el movimiento de lado: un empujón de lado de 0,5 cambia la magnitud solo 0,01. Restar el promedio de cada eje sí lo ve completo.

12. **¿Por qué ventanas de 2 segundos?**
    Es un equilibrio: alcanzan para ver varios pasos o varios temblores de la mano, y además dan una respuesta cada 2 segundos. Con 2 s, la Fourier distingue frecuencias de 0,5 en 0,5 Hz.

13. **¿Por qué la sacudida se compara con la calma de antes y no con un número fijo?**
    Porque en la mano el teléfono nunca está quieto, y en la mesa sí. La misma sacudida se nota distinto, como un golpecito bajo los escombros con las máquinas apagadas o prendidas. Uso la mediana porque un salto suelto no la cambia.

14. **¿Por qué falló con el iPhone?**
    Su motor vibra a 62,9 Hz, pero cuando vibraba débil el pico más fuerte salía cerca de 9 Hz, en la zona de las manos, y la regla 3 dijo "persona". No lo comprobé; puede ser un alias o la mesa vibrando de otra forma.

15. **¿Por qué separar diseño y evaluación?**
    Si pruebo las reglas con los mismos datos con los que las elegí, el resultado sale inflado. En diseño daba 97 %; con datos nuevos, 89 % por ventana. Ese es el número honesto. [Idea 6] [SI: train y test, sobreajuste]

16. **¿Qué es el intervalo de confianza?**
    Con 5 grabaciones por situación, acertar 5 de 5 no prueba que siempre acierte. El intervalo de Wilson da el rango donde probablemente está el acierto real: para 5 de 5, de 57 % a 100 %.

17. **¿Qué son la sensibilidad y la especificidad?**
    Sensibilidad: de las veces con persona, cuántas la reconoció (20 de 20). Especificidad: de las veces sin persona, cuántas dijo "nadie" (12 de 15). [SI: matriz de confusión]

18. **¿Por qué reglas y no inteligencia artificial?**
    Lo acordé así con usted: reglas que se pueden explicar una por una. Con 35 grabaciones de diseño, un modelo más complejo se aprendería los datos de memoria. [SI: sobreajuste, varianza alta. Mis reglas son como un árbol pequeño hecho a mano.]

19. **¿El detector en vivo es el mismo que el de Python?**
    Sí. Copié las mismas reglas a la app, y una prueba automática pasó las 70 grabaciones por los dos: dan la misma decisión en las 1050 ventanas.

20. **¿Qué parte hizo la IA?**
    Me ayudó a programar y a redactar, y lo declaro en el artículo. Las grabaciones, los escenarios y las decisiones son míos, y los números salen de mis datos.
