# Guía para entender las gráficas del piloto

Explicación desde cero de las figuras de `docs/figuras/piloto`, para repasar antes de la exposición. Se generan con `python analysis/pilot_figures.py`.

## Parte 1: las palabras que hacen falta

**Acelerómetro.** Dentro del celular hay un chip con una pesita diminuta colgada de resortes. Cuando el celular se mueve de golpe, la pesita se queda un poquito atrás (como tu cuerpo en un bus que arranca), y el chip mide cuánto se corrió. Lo mide en 3 direcciones o **ejes**: x (izquierda-derecha de la pantalla), y (abajo-arriba de la pantalla) y z (atravesando la pantalla).

**Aceleración y m/s².** Velocidad es qué tan rápido vas (metros por segundo, m/s). Aceleración es qué tan rápido *cambia* la velocidad. Un carro que pasa de quieto a 10 m/s (36 km/h) en 1 segundo acelera 10 m/s²: "10 metros por segundo, cada segundo".

**La gravedad.** Aunque el celular esté quieto, la Tierra lo jala y el chip siente siempre unos 9,8 m/s². Por eso se le quita al dato su parte lenta (gravedad e inclinaciones suaves). Lo que queda son los **sacudones**; en las gráficas se llama "Movimiento (m/s²)". 0 = nada se sacude; 1 m/s² es un sacudón de una décima de la gravedad, más o menos.

**Señal.** Un número que cambia con el tiempo y cuenta algo. La temperatura hora por hora es una señal; el movimiento del celular instante a instante, también.

**Muestra.** El celular no ve una película continua: toma **fotos** del número, una tras otra. Cada foto es una muestra.

**Hz (hercio).** Significa "veces por segundo". Un corazón tranquilo late 1 vez por segundo: 1 Hz. El celular toma 199 muestras por segundo (muestrea a **199 Hz**): una foto cada **5 milisegundos**. Un milisegundo (ms) es la milésima parte de un segundo.

**Onda.** Algo que sube y baja una y otra vez, como un columpio. **Amplitud:** qué tan alto llega. **Frecuencia:** cuántas idas y vueltas completas hace en un segundo, en Hz. El parlante del piloto hacía ir y venir el celular 70 veces por segundo (70 Hz): tan rápido que a la vista parece quieto.

**Escala logarítmica.** Cuando el eje vertical dice 10⁻², 10⁻¹, 10⁰, 10¹, cada rayita vale 10 veces la de abajo:

| Se escribe | Vale |
|---|---|
| 10⁻² | 0,01 |
| 10⁻¹ | 0,1 |
| 10⁰ | 1 |
| 10¹ | 10 |

Sirve cuando hay cosas muy chiquitas y muy grandes juntas, como un mapa donde caben el barrio y el país.

## Parte 2: las gráficas

### Figura 0, izquierda: un golpe real, muestra por muestra

Zoom a un solo toque en la mesa, 0,2 segundos en total.

- Eje horizontal: milisegundos. El 0 es cuando la pantalla dijo "me tocaron"; negativo es antes, positivo después.
- Eje vertical: sacudón en m/s².
- Cada punto azul es una foto del acelerómetro (cada 5 ms). La línea naranja es la hora del toque.

Qué se ve: todo bajito (unos 0,05, el "ruido" del sensor, como la estática de un radio) y de repente, unos 25 ms **antes** de la línea naranja, un salto a 0,75. Luego baja poco a poco.

Lección: el golpe del dedo se ve claro en el acelerómetro, y la pantalla avisa unos 20 ms tarde, como el trueno que llega después del rayo.

### Figura 0, derecha: dos ondas distintas, las mismas muestras

Un dibujo para explicar una trampa (no son datos medidos). Línea naranja: onda rápida de 148,8 Hz. Línea azul: onda lenta de 50 Hz. Puntos negros: las fotos que tomaría el celular a 199 por segundo. "Amplitud" solo dice qué tan arriba o abajo está la onda.

Las dos ondas pasan por **los mismos puntos negros**: con esas fotos es imposible saber cuál ocurrió. Es como en las películas, donde las ruedas de un carro parecen girar despacio o al revés porque la cámara toma pocas fotos. Se llama **alias**: una vibración rápida se disfraza de lenta.

**Regla de Nyquist:** con 199 fotos por segundo solo se puede confiar en vibraciones de hasta la mitad, unos 99 Hz. Lo más rápido llega disfrazado. Por eso los 50 Hz medidos junto al otro celular vibrando podrían ser, en realidad, 148,8 Hz.

### Figura 1: señal y toques

Tres franjas, cada una una grabación completa de 30 segundos.

- Eje horizontal: segundos. Eje vertical: sacudón en m/s², escala logarítmica.
- Línea azul: el movimiento en cada instante (casi 6000 fotos, por eso parece un pelo).
- Rayitas naranjas abajo: cada momento en que la pantalla registró un dedo.

Qué se ve:
1. **Quieto en la mesa:** una banda pareja cerca de 0,05 y ninguna rayita naranja. Solo ruido.
2. **En la mesa, tocando:** la misma banda, con **agujas** de 1 o 2 justo encima de cada rayita naranja. Es el corazón del proyecto: sacudón y toque ocurren juntos.
3. **En la mano, tocando:** todo más arriba (la mano nunca está del todo quieta), con "lomas" que empiezan un poco antes de cada toque, cuando la mano va hacia el círculo, y terminan en un pico.

### Figura 2: promedio por toque

Se recorta 1 segundo alrededor de cada toque (medio antes, medio después) y se ponen todos los recortes uno encima de otro, con el toque siempre en el 0.

- Eje horizontal: milisegundos desde el toque. Eje vertical: sacudón en m/s² (ojo: la mesa llega a 2 y la mano a 10).
- Líneas grises: cada toque (17 en la mesa, 21 en la mano; se quitan los del primer y último segundo).
- Línea azul: el promedio de las grises.

Por qué promediar: lo que pasa por casualidad en un toque se cancela; lo que se repite en todos se queda. Como superponer muchas fotos borrosas de lo mismo.

Qué se ve: en la **mesa**, plano y de repente un pico justo antes del 0 que se apaga en menos de 100 ms, como tocar una puerta. En la **mano**, la línea sube desde unos 300 ms antes (el gesto), pico fuerte en el 0 y bajada lenta.

### Figura 3: curva de desfase

La pregunta: ¿sacudones y toques ocurren juntos de verdad, o es casualidad?

Analogía: dos grabaciones de una fiesta, una con los aplausos de una persona y otra con un tambor. Para saber si aplaude al ritmo del tambor, se ponen lado a lado y se mide cuánto coinciden; luego se corre una un poquito y se vuelve a medir, y así.

Cómo se mide la coincidencia: el tiempo se parte en cajitas de 10 ms; en cada una se anota si hubo toque (1 o 0) y cuánto movimiento hubo. Con eso se calcula la **correlación r**, que va de -1 a 1. r = 1: con toque siempre hay mucho movimiento y sin toque nunca. r = 0: no tienen nada que ver. r negativo: al revés.

- Eje horizontal ("Desfase", segundos): cuánto se corrieron los toques. 0 = sin correr; negativo = el movimiento ocurre antes de la hora del toque.
- Eje vertical: r en cada posición.
- **Franja gris (control):** se ponen los toques en horas equivocadas a propósito, 1000 veces. El borde de arriba es la altura que no supera el 99 % de esos intentos. Lo que queda dentro podría ser suerte.

| | Pico real | Borde de la franja (azar) |
|---|---|---|
| Mesa | r = 0,46 a -20 ms | 0,18 |
| Mano | r = 0,36 a -10 ms | 0,10 |

La curva solo sale de la franja en un pico cerca del 0. El pico no llega a 1 porque también hay movimiento sin toque y no todos los golpes son igual de fuertes; lo importante es que supera con claridad al mejor intento falso.

Lección: el movimiento y el toque están unidos de verdad, y el movimiento llega 10 a 20 ms antes por el retraso de la pantalla.

### Figura 4: espectros

Un espectro es la lista de "notas" de una vibración con su volumen, como un prisma que separa la luz en colores. La herramienta que separa la mezcla se llama **DFT** (Transformada Discreta de Fourier).

- Eje horizontal: frecuencia en Hz, de 0 a 99 (termina ahí por Nyquist). Izquierda = movimientos lentos; derecha = rápidos.
- Eje vertical: cuánta sacudida hay a esa velocidad, en escala logarítmica. La unidad (m/s²)²/Hz significa "potencia de sacudón en cada tajadita de 1 Hz". La potencia es el sacudón multiplicado por sí mismo, para que un empujón a un lado y otro al lado contrario no se cancelen. Para leerla basta: más arriba = más vibración a esa velocidad.
- Azul = hay una persona. Naranja = no hay persona.

| Cuadrito | Forma | Qué significa |
|---|---|---|
| Quieto en la mesa | Línea plana y baja | Solo ruido, igual en todas las velocidades, como el "shhh" de un radio |
| Celular vibrando | Un pico en 50 Hz | El motor del otro celular (o su disfraz) |
| Parlante (70 Hz) | Aguja altísima en 70 | El tono. Las agujas menores en 59 y 11 Hz son disfraces de 140 y 210 Hz: alias medido en datos propios |
| Mano, sin tocar | Lomita entre 6 y 12 Hz | El temblor natural de la mano, que todos tenemos sin notarlo |
| Mano, tocando | Alto a la izquierda y bajando | Movimientos lentos y grandes del brazo |
| Bolsillo, caminando | Alto entre 1 y 5 Hz | Los pasos: unos 2 por segundo, o sea 2 Hz |
| Mesa, tocando | Un poco más alto entre 20 y 50 Hz | Un golpecito seco es como un aplauso: mezcla muchas vibraciones rápidas |

Lección: las personas mueven el celular despacio (izquierda) y las máquinas lo hacen vibrar rápido (derecha). Excepción: el golpecito en la mesa parece máquina; por eso las reglas preguntan primero "¿coincide con un toque?" y solo después "¿es rápido?".

## En una frase cada una

| Figura | Qué dice |
|---|---|
| 0 izquierda | El dedo produce un sacudón que el sensor ve claro |
| 0 derecha | Una vibración demasiado rápida se disfraza de lenta |
| 1 | Cada toque deja una aguja en el movimiento |
| 2 | Al promediar todos los toques, la aguja aparece siempre en el mismo lugar |
| 3 | Esa coincidencia es real, no suerte |
| 4 | Persona = vibración lenta; máquina = vibración rápida |

## Pregunta de práctica

**Si el parlante tiene más potencia que la mano, ¿cómo sabe el sistema que no es una persona?**

Respuesta: la potencia dice *cuánto* se sacude, no *quién* lo sacude. Hay dos pistas:
1. **Dónde está la potencia (figura 4):** en el parlante casi toda está en una sola aguja, a 70 Hz (derecha, rápido). En una persona está a la izquierda, en pocos hertz. Una mano no puede ir y venir 70 veces por segundo.
2. **No hay toques que coincidan (figuras 1 y 3):** ningún dedo tocó la pantalla, así que no hay agujas junto a toques.

Por eso la regla R4 dice: potencia alta y frecuencia alta = vibración, no es una persona.
