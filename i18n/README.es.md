# LessWrong Reader · Lectura bilingüe de LessWrong

[English](../README.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · **Español** · [Deutsch](README.de.md) · [Français](README.fr.md) · [Русский](README.ru.md) · [Português](README.pt.md) · [Bahasa Indonesia](README.id.md) · [한국어](README.ko.md) · [繁體中文](README.zh-TW.md)

**Lee LessWrong en dos idiomas, párrafo a párrafo.** Abre un ensayo en la aplicación para Android, toca **Traducir ▾ → Bilingüe** y compara la traducción con el original mientras lees. Puedes consultar una nota al pie, saltar al debate o guardar un fragmento sin tener que copiar el artículo en un chat.

[APK para Android](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-android-debug.apk) · [Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-x64-setup.exe) · [Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-arm64-setup.exe) · [Aloja el lector web en tu servidor](../portable/README.md) · [Todas las versiones](https://github.com/slirens/lesswrong-reader/releases)

![Ejemplo · Del inglés al español](../docs/assets/compare-es.png)

*Ejemplo · Del inglés al español · [Modo oscuro](../docs/assets/contents-es.png) · [Probar el ejemplo](https://slirens.github.io/lesswrong-reader/es/)*

## Elige tu versión

| Dispositivo | Primeros pasos | Qué ofrece |
| --- | --- | --- |
| Android 8 o posterior · teléfono, tableta o dispositivo plegable | [Instalar el APK](../docs/android.md) | Acceso directo al sitio de LessWrong, artículos, comentarios disponibles, marcadores y lectura de PDF con texto en dispositivos compatibles |
| Windows · PC o Surface | [Elegir entre x64 y ARM64](../platforms/windows/README.md) | Pega el enlace de un artículo público para leerlo y navegar por sus secciones |
| Navegador · servidor propio | [Iniciar con Node.js](../portable/README.md) | Artículos públicos en tu ordenador o en una tableta mediante HTTPS |
| iPadOS 17 o posterior | [Proyecto de Xcode](../platforms/ipados/README.md) | Solo código fuente. Aún no se ha publicado una aplicación firmada para iPad |
| HarmonyOS NEXT | [Proyecto de DevEco Studio](../platforms/harmonyos/README.md) | Solo código fuente. El modo de lectura usa el lector web que alojes en tu servidor HTTPS |

El APK de Android v1.0.2 es de depuración. Los instaladores de Windows no están firmados. Comprueba las [sumas SHA-256](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/SHA256SUMS.txt). Falta probar ARM64 en un dispositivo real.

## Lee tu primer artículo en Android

1. Abre un artículo público y elige **Traducir ▾ → Original** para leer sin iniciar sesión.
2. Elige español en **Idioma de destino** y pulsa **Bilingüe**. **Traducir** muestra solo la traducción. **Salir del lector** vuelve a la página web.
3. Usa **Índice y comentarios** para navegar. Toca dos veces el texto para guardar el artículo. Mantén pulsado y arrastra los extremos para ajustar el texto antes de tocar **Selección**.

Reader da prioridad al texto que tienes a la vista. En Android también puede traducir los títulos visibles de los artículos, las notas al pie, el texto de los enlaces y las respuestas accesibles, incluso las que están contraídas. Los filtros y la paginación siguen a cargo de LessWrong.

## Idiomas, claves y costes

Android, Windows y la web admiten los 11 destinos del menú superior. Los controles principales y el idioma inicial siguen al sistema. Se recuerda tu elección hasta que selecciones **Usar idioma del sistema**. Algunos paneles siguen en chino.

- **Android** admite un plan de ChatGPT que cumpla los requisitos o tu propia clave de API de OpenAI, Gemini, Claude, DeepSeek, Kimi, GLM o un servicio compatible. Puedes elegir el modelo, ajustar las opciones de razonamiento disponibles y consultar el consumo de tokens que el proveedor haya comunicado a este dispositivo.
- **Windows y la versión web** usan la API de OpenAI. En Windows la clave se conserva solo durante la sesión. Si alojas el lector web, la clave permanece en el servidor.
- **Traducir es opcional.** Cuando pides una traducción o una explicación, el texto se envía a tu proveedor, que puede cobrarte por el uso del servicio. Revisa los documentos confidenciales antes de traducirlos. Los PDF escaneados sin capa de texto solo se pueden visualizar.

[Guía de Android y solución de problemas](../docs/android.md) · [Compilar desde el código fuente](../docs/android.md#build-from-source) · [Informar de un problema](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [Contribuir o mejorar una traducción](../CONTRIBUTING.md)

## Proyecto y atribución

LessWrong Reader es un proyecto independiente de código abierto, sin afiliación con LessWrong ni con los proveedores de IA. El código se distribuye bajo la [licencia Apache 2.0](../LICENSE). Si lo redistribuyes, conserva los avisos aplicables. Si publicas una bifurcación (*fork*), te pedimos que incluyas un enlace a [LessWrong Reader](https://github.com/slirens/lesswrong-reader). Consulta los créditos de terceros en [NOTICE](../NOTICE) y las [licencias de las tipografías](../app/src/main/assets/fonts).

[Cómo se eligieron los idiomas de la documentación](README.md)
