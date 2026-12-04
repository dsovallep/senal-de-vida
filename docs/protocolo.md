# Protocolo de grabación

7 escenarios x 5 rondas = 35 grabaciones de 30 s. Tiempo: entre 60 y 75 minutos. Sirve igual para la campaña de diseño y la de evaluación; en la de evaluación cambian el día y el orden. **Borrador hasta el control 1 (vie 27).**

## Antes de empezar (una vez)

1. Carga por encima del 50 % y **cable desconectado**. Con la misma funda, o sin ella, en las dos campañas.
2. Modo avión y No molestar (una llamada haría vibrar el celular). Cerrar las demás apps.
3. Mesa firme, sin nadie apoyado en ella. Anotar qué mesa, qué parlante y qué celular vibrador se usan.
4. Preparar el parlante y el celular vibrador en una mesa **distinta** a la de "quieto", o apagados mientras no se usan.
5. En la app, elegir la fase **Diseño**. La app abre siempre en Piloto: revisar la fase en la franja de color.

## Pasos de cada grabación

1. Elegir el escenario y leer su nombre en el botón.
2. Tocar Grabar. En la cuenta regresiva, mirar la franja: **escenario y fase correctos**. Si no, Cancelar.
3. Hacer solo lo que dice el escenario hasta oír el pitido. Si no suena, no se grabó. Con volumen multimedia bajo pero audible.
4. Marcar "Salió bien" o el motivo del descarte, y Confirmar.
5. Si se descartó, repetirla al final de la misma ronda.

**Se descarta solo por un error al grabar (los motivos de la app), nunca porque el dato se vea raro.** Si la app se cierra antes de confirmar, la grabación queda "sin revisar": anotarla en `data/descartadas.csv` o repetirla.

## Qué hacer en cada escenario

| Escenario | Qué hacer |
|---|---|
| Quieto en la mesa | Pantalla hacia arriba. No tocar la mesa ni caminar cerca. |
| Celular vibrando | iPhone 16 Pro con la app de vibración continua (intensidad máxima, bloqueo automático en Nunca), acostado a 5 cm, sobre la misma mesa. Encenderlo antes de Grabar. Igual en las dos campañas. |
| Parlante | Celular sobre el parlante. El tono suena **antes** de Grabar. |
| Mano, tocando | Tocar cada círculo con el índice o el pulgar, a ritmo normal. |
| Mano, sin tocar | Sostenerlo como si se leyera, sin tocar la pantalla. |
| Mesa, tocando | Celular acostado en la mesa; tocar cada círculo con el índice. |
| Bolsillo | Guardarlo, empezar a caminar antes de que acabe la cuenta y **no parar** hasta el pitido. |

## Qué cambia en cada ronda

Las variaciones evitan que las reglas sirvan solo para una forma de agarrar el celular.

| Ronda | Mano y mesa | Parlante | Bolsillo |
|---|---|---|---|
| 1 | Sentado, mano derecha | 60 Hz | Derecho |
| 2 | Sentado, mano izquierda | 65 Hz | Izquierdo |
| 3 | De pie, mano derecha | 70 Hz | Derecho, paso lento |
| 4 | De pie, mano izquierda | 75 Hz | Izquierdo, paso rápido |
| 5 | Sentado, con dos manos | 80 Hz | Derecho |

En "mesa, tocando", la mano de la tabla es la que toca; en la ronda 5, tocar con las dos manos por turnos.

## Orden de la campaña de diseño

Sorteado una vez (para que el cansancio o la hora no favorezcan a un escenario). Seguirlo tal cual.

| Ronda | 1.º | 2.º | 3.º | 4.º | 5.º | 6.º | 7.º |
|---|---|---|---|---|---|---|---|
| 1 | Mano, tocando | Parlante | Bolsillo | Mano, sin tocar | Celular vibrando | Mesa, tocando | Quieto |
| 2 | Mano, sin tocar | Parlante | Quieto | Celular vibrando | Bolsillo | Mano, tocando | Mesa, tocando |
| 3 | Bolsillo | Parlante | Quieto | Mano, sin tocar | Mesa, tocando | Celular vibrando | Mano, tocando |
| 4 | Bolsillo | Parlante | Mesa, tocando | Mano, sin tocar | Quieto | Celular vibrando | Mano, tocando |
| 5 | Mano, sin tocar | Quieto | Mano, tocando | Parlante | Bolsillo | Celular vibrando | Mesa, tocando |

## Al terminar

Conectar el cable y, desde la carpeta `senal-de-vida`:

```sh
R=/sdcard/Android/data/com.dsovallep.senaldevida/files/trials
for d in $(adb shell ls $R | tr -d '\r' | grep '^design_'); do
  [ -d data/raw/design/$d ] || adb pull -q $R/$d data/raw/design/
done
.venv/bin/python analysis/campaign.py design
```

Para la evaluación, cambiar todos los `design` por `eval`. Debe decir "5 buenas" en los 7 escenarios. Si avisa "REVISAR", leer el aviso: solo se descarta si fue un error al grabar (por ejemplo, un toque accidental dentro del bolsillo **no** se descarta: es parte del fenómeno). Subir a GitHub y **no desinstalar la app**.

## Ensayo del jueves 26

1. Celular vibrador: comprobar que vibra 30 s seguidos (una app de vibración continua). Dos grabaciones en fase Piloto.
2. Alias: grabar el zumbido del celular vibrador con el micrófono del computador, que toma miles de muestras por segundo. Si el zumbido está cerca de 149 Hz, los 50 Hz del acelerómetro son un alias.
3. Parlante: comprobar los 5 tonos. Que el celular no se corra.
4. Una ronda completa en fase Piloto, para medir cuánto tarda.
