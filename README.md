# Señal de vida

**¿Puede un teléfono saber, solo con sus sensores, que una persona lo está usando?**

Después de un desastre, un teléfono que alguien está manipulando es una pista de que cerca hay una persona con vida. Esta aplicación Android lo detecta relacionando dos sensores: un toque real en la pantalla produce, en el mismo instante, una pequeña sacudida en el acelerómetro.

Proyecto final de *Teoría de la Información y Sistemas de Comunicación*, Universidad Nacional de Colombia, 2026-2.
Autor: David Sneider Ovalle Pineda.

📄 [Artículo (PDF)](docs/articulo/articulo.pdf) · 📊 [Presentación (PDF)](docs/presentacion/diapositivas.pdf)

## La aplicación

| Inicio | Nadie (regla 2) | Persona, por el toque (regla 1) | Persona, por movimiento lento (regla 3) |
|---|---|---|---|
| <img src="docs/figuras/app/inicio.png" width="190" alt="Pantalla de inicio"> | <img src="docs/figuras/app/nadie.png" width="190" alt="El detector responde NADIE"> | <img src="docs/figuras/app/persona_toque.png" width="190" alt="El detector responde PERSONA por un toque con sacudida"> | <img src="docs/figuras/app/persona_mano.png" width="190" alt="El detector responde PERSONA por movimiento lento"> |

Tiene dos partes:

- **Detector en vivo:** cada 2 segundos responde "persona" o "nadie" y muestra qué regla decidió.
- **Grabar una prueba:** guarda 30 segundos del acelerómetro y de los toques, con el mismo reloj. Así se hicieron las grabaciones del estudio.

## Cómo decide

La señal se corta en ventanas de 2 segundos. En cada una se hacen cuatro preguntas en orden, y decide la primera que se cumple:

| Regla | Pregunta | Condición | Respuesta |
|---|---|---|---|
| R1 | ¿Hubo un toque con sacudida? | Sacudida de 5,8 veces la calma, o más | Persona (los dos sensores coinciden) |
| R2 | ¿Está casi quieto? | Potencia menor que 0,0065 m²/s⁴ | Nadie |
| R3 | ¿Se mueve lento? | Frecuencia dominante menor que 36 Hz | Persona (probable) |
| R4 | ¿Vibra rápido? | Frecuencia dominante de 36 Hz o más | Nadie (una máquina) |

## Resultados

Las reglas se eligieron con 35 grabaciones y se congelaron (tag [`reglas-v1`](../../tree/reglas-v1)). Después se probaron con otras 35 que no se habían usado:

- Acertó en **32 de 35 grabaciones**: las 20 con persona y 12 de las 15 sin persona.
- Los 3 errores fueron con otro celular vibrando en la misma mesa.
- Saber si hubo sacudida quita el **52 %** de la incertidumbre sobre el toque en la mesa y el **24 %** en la mano (información mutua). Con los toques corridos al azar, 99 de cada 100 intentos no pasan del 2 %.

El detalle está en [`docs/resultados-eval.md`](docs/resultados-eval.md).

**Límites:** la aplicación tiene que estar abierta; algo que vibre lento, como la réplica de un sismo, puede parecerse a una mano; una persona totalmente inmóvil no se detecta; y solo se probó en un teléfono, un Samsung Galaxy A14.

## Instalar la aplicación

Hace falta Android Studio y un teléfono con Android 10 o superior y acelerómetro.

1. Abrir la carpeta `android/` en Android Studio.
2. Conectar el teléfono con la depuración USB activada.
3. Pulsar **Run**.

Los umbrales se eligieron con un Galaxy A14. En otro teléfono el detector funciona, pero puede acertar menos.

## Repetir el análisis

Con Python 3.14, desde la raíz del repositorio:

```bash
python -m venv .venv && source .venv/bin/activate
pip install -r analysis/requirements.txt
python analysis/evaluate.py eval      # resultados y figuras de la evaluación
python -m pytest analysis             # pruebas del análisis
```

Pruebas de la aplicación (necesitan JDK 17 y el SDK de Android):

```bash
cd android && ./gradlew testDebugUnitTest
```

Una de ellas pasa las 70 grabaciones por el detector del teléfono y comprueba que decide igual que Python en las 1050 ventanas.

## Qué hay en cada carpeta

| Carpeta | Contenido |
|---|---|
| [`android/`](android/app/src/main/java/com/dsovallep/senaldevida) | La aplicación, en Kotlin: `detector/` (las reglas), `capture/` (las grabaciones) y `ui/` (las pantallas) |
| [`analysis/`](analysis) | El análisis, en Python: `signals.py` (medidas), `rules.py` (reglas), `design.py` (elige los umbrales) y `evaluate.py` (mide los aciertos) |
| [`data/raw/`](data/raw) | Las grabaciones: `pilot` (ensayos), `design` (para elegir las reglas) y `eval` (para ponerlas a prueba) |
| [`docs/`](docs) | Artículo, presentación, protocolos de grabación, reglas y resultados |

Para empezar a leer el código: [`Rules.kt`](android/app/src/main/java/com/dsovallep/senaldevida/detector/Rules.kt) tiene las cuatro reglas y [`StreamDetector.kt`](android/app/src/main/java/com/dsovallep/senaldevida/detector/StreamDetector.kt) las aplica a la señal a medida que llega.

En los documentos más antiguos, la "sacudida" aparece como "golpe": es la misma medida.

## Uso de inteligencia artificial

Se usó Claude (Anthropic), con la herramienta Claude Code, para escribir el código de la aplicación y del análisis y para redactar los documentos. Las grabaciones las hizo el autor, que también decidió los escenarios y las reglas. La declaración completa está en el artículo.
