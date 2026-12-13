# LessWrong Reader · Lectura bilingüe de LessWrong

[English](../README.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · **Español** · [Deutsch](README.de.md) · [Français](README.fr.md) · [Русский](README.ru.md) · [Português](README.pt.md) · [Bahasa Indonesia](README.id.md)

**Lee LessWrong en dos idiomas, párrafo a párrafo.** Abre un ensayo en la aplicación para Android, toca **翻译** y compara la traducción con el original mientras lees. Puedes consultar una nota al pie, saltar al debate o guardar un fragmento sin tener que copiar el artículo en un chat.

[APK para Android](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.0-android-debug.apk) · [Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.1-windows-x64-setup.exe) · [Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.1-windows-arm64-setup.exe) · [Aloja el lector web en tu servidor](../portable/README.md) · [Todas las versiones](https://github.com/slirens/lesswrong-reader/releases)

![Vista de lectura en Android con el ensayo de ejemplo «Why Agents Fail Silently» en inglés junto a su traducción al chino](../docs/assets/compare.png)

*Vista previa en Android con el texto de ejemplo incluido en la aplicación. [Ver el índice en modo oscuro](../docs/assets/contents.png).*

## Elige tu versión

| Dispositivo | Primeros pasos | Qué ofrece |
| --- | --- | --- |
| Android 8 o posterior · teléfono, tableta o dispositivo plegable | [Instalar el APK](../docs/android.md) | Acceso directo al sitio de LessWrong, artículos, comentarios disponibles, marcadores y lectura de PDF con texto en dispositivos compatibles |
| Windows · PC o Surface | [Elegir entre x64 y ARM64](../platforms/windows/README.md) | Pega el enlace de un artículo público para leerlo y navegar por sus secciones |
| Navegador · servidor propio | [Iniciar con Node.js](../portable/README.md) | Artículos públicos en tu ordenador o en una tableta mediante HTTPS |
| iPadOS 17 o posterior | [Proyecto de Xcode](../platforms/ipados/README.md) | Solo código fuente. Aún no se ha publicado una aplicación firmada para iPad |
| HarmonyOS NEXT | [Proyecto de DevEco Studio](../platforms/harmonyos/README.md) | Solo código fuente. El modo de lectura usa el lector web que alojes en tu servidor HTTPS |

Android v1.0.0 se distribuye como **APK de depuración**. Los dos instaladores de Windows v1.0.1 **carecen de firma digital**. Comprueba los [valores SHA-256](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/SHA256SUMS.txt) antes de instalar. La versión de Android se probó en una OPPO Pad 3 Pro. En Windows x64 se realizaron pruebas básicas de funcionamiento. Quedan pendientes las pruebas en un equipo ARM64.

## Lee tu primer artículo en Android

1. **Empieza por el original.** Abre un artículo desde la página de inicio o comparte un enlace con Reader. Toca la flecha junto a **翻译** y elige **原文排版** para leer el texto sin distracciones. Puedes leer el original sin una cuenta de IA.
2. **Compara las dos versiones.** Elige **目标语言** (idioma de destino) y un servicio de traducción. Para comparar el inglés con el chino, selecciona **原文与中文对照**. El nombre de esta opción cambia según el idioma elegido. En una ventana horizontal amplia verás dos columnas. En una ventana estrecha, cada traducción aparece debajo del párrafo original.
3. **Sigue el debate.** Toca **目录与评论** para ir a una sección o leer las respuestas. Toca dos veces el cuerpo del artículo para guardarlo entero o mantén pulsado un párrafo para guardar solo ese fragmento. Con **退出阅读模式** vuelves a la página del sitio.

Reader da prioridad al texto que tienes a la vista. En Android también puede traducir los títulos visibles de los artículos, las notas al pie, el texto de los enlaces y las respuestas accesibles, incluso las que están contraídas. Los filtros y la paginación siguen a cargo de LessWrong.

## Idiomas, claves y costes

**La interfaz está principalmente en chino.** Las nueve guías describen la misma aplicación. El español está disponible en la documentación. En Android puedes traducir al chino simplificado, chino tradicional, inglés, japonés o coreano. Windows y la versión web ofrecen chino simplificado, chino tradicional y japonés.

- **Android** admite un plan de ChatGPT que cumpla los requisitos o tu propia clave de API de OpenAI, Gemini, Claude, DeepSeek, Kimi, GLM o un servicio compatible. Puedes elegir el modelo, ajustar las opciones de razonamiento disponibles y consultar el consumo de tokens que el proveedor haya comunicado a este dispositivo.
- **Windows y la versión web** usan la API de OpenAI. En Windows la clave se conserva solo durante la sesión. Si alojas el lector web, la clave permanece en el servidor.
- **Traducir es opcional.** Cuando pides una traducción o una explicación, el texto se envía a tu proveedor, que puede cobrarte por el uso del servicio. Revisa los documentos confidenciales antes de traducirlos. Los PDF escaneados sin capa de texto solo se pueden visualizar.

[Guía de Android y solución de problemas](../docs/android.md) · [Compilar desde el código fuente](../docs/android.md#build-from-source) · [Informar de un problema](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [Contribuir o mejorar una traducción](../CONTRIBUTING.md)

## Proyecto y atribución

LessWrong Reader es un proyecto independiente de código abierto, sin afiliación con LessWrong ni con los proveedores de IA. El código se distribuye bajo la [licencia Apache 2.0](../LICENSE). Si lo redistribuyes, conserva los avisos aplicables. Si publicas una bifurcación (*fork*), te pedimos que incluyas un enlace a [LessWrong Reader](https://github.com/slirens/lesswrong-reader). Consulta los créditos de terceros en [NOTICE](../NOTICE) y las [licencias de las tipografías](../app/src/main/assets/fonts).

[Cómo se eligieron los idiomas de la documentación](README.md)
