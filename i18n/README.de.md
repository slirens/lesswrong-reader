# LessWrong Reader – Zweisprachig lesen und übersetzen

[English](../README.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · [Español](README.es.md) · **Deutsch** · [Français](README.fr.md) · [Русский](README.ru.md) · [Português](README.pt.md) · [Bahasa Indonesia](README.id.md) · [한국어](README.ko.md) · [繁體中文](README.zh-TW.md)

**Vergleiche Original und Übersetzung Absatz für Absatz.** Öffne einen LessWrong-Beitrag in der Android-App und tippe auf **Übersetzen ▾ → Zweisprachig**. Beim Lesen kannst du einer Fußnote folgen, zur Diskussion springen oder eine Textstelle speichern, ohne den Beitrag in einen Chat kopieren zu müssen.

[Android-APK](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-android-debug.apk) · [Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-x64-setup.exe) · [Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-arm64-setup.exe) · [Webversion selbst hosten](../portable/README.md) · [Alle Versionen](https://github.com/slirens/lesswrong-reader/releases)

![Beispiel · Englisch und Deutsch](../docs/assets/compare-de.png)

*Beispiel · Englisch und Deutsch · [Dunkelmodus](../docs/assets/contents-de.png) · [Leseprobe](https://slirens.github.io/lesswrong-reader/de/)*

## Welche Version passt zu dir?

| Gerät | Erste Schritte | Funktionsumfang |
| --- | --- | --- |
| Android ab 8.0 · Smartphone, Tablet oder Faltgerät | [APK installieren](../docs/android.md) | LessWrong direkt in der App, Beiträge, verfügbare Kommentare, Lesezeichen und auf unterstützten Geräten PDFs mit Textebene |
| Windows · PC oder Surface | [x64 oder ARM64 auswählen](../platforms/windows/README.md) | Link zu einem öffentlichen Beitrag einfügen, den Text lesen und zwischen Abschnitten springen |
| Browser · selbst gehostet | [Mit Node.js starten](../portable/README.md) | Öffentliche Beiträge am Computer oder per HTTPS auf dem Tablet lesen |
| iPadOS ab 17 | [Xcode-Projekt](../platforms/ipados/README.md) | Nur Quellcode. Eine signierte iPad-App wurde bislang nicht veröffentlicht. |
| HarmonyOS NEXT | [DevEco-Studio-Projekt](../platforms/harmonyos/README.md) | Nur Quellcode. Der Lesemodus greift per HTTPS auf deine eigene Webversion zu. |

Android v1.0.2 ist eine Debug-APK. Die Windows-Installationsdateien sind unsigniert. Prüfe die [SHA-256-Werte](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/SHA256SUMS.txt). Der Test auf ARM64-Hardware steht noch aus.

## Einen Beitrag auf Android lesen

1. Öffne einen öffentlichen Beitrag. Mit **Übersetzen ▾ → Original** kannst du ohne Anmeldung lesen.
2. Wähle unter **Zielsprache** Deutsch und dann **Zweisprachig**. **Übersetzen** zeigt nur die Übersetzung. **Lesemodus beenden** führt zurück zur Webseite.
3. Mit **Inhalt und Kommentare** springst du zu Abschnitten. Ein Doppeltipp speichert den Artikel. Halte den Text gedrückt, ziehe an den Griffen und tippe auf **Auswahl**.

Reader übersetzt zuerst den Text in der Nähe deiner Leseposition. Unter Android kann die App außerdem sichtbare Beitragstitel, Fußnoten, Linktexte und zugängliche Antworten übersetzen, auch wenn diese eingeklappt sind. Filter und Seitenwechsel funktionieren weiterhin über LessWrong.

## Sprachen, API-Schlüssel und Kosten

Android, Windows und die Webversion bieten die 11 oben aufgeführten Zielsprachen an. Die wichtigsten Bedienelemente und die voreingestellte Zielsprache folgen dem System. Deine Auswahl bleibt gespeichert. Mit **Systemsprache** setzt du sie zurück. Einige weitere Dialoge sind auf Chinesisch.

- **Android** unterstützt berechtigte ChatGPT-Tarife sowie eigene API-Schlüssel für OpenAI, Gemini, Claude, DeepSeek, Kimi, GLM und kompatible Endpunkte. Du kannst ein Modell auswählen, die verfügbaren Reasoning-Optionen anpassen und den vom Dienst gemeldeten Token-Verbrauch auf diesem Gerät einsehen.
- **Windows und die Webversion** nutzen die OpenAI-API. Unter Windows bleibt der Schlüssel für die laufende Sitzung gespeichert. Bei der selbst gehosteten Webversion verbleibt er auf dem Server.
- **Die Übersetzung ist optional.** Wenn du eine Übersetzung oder Erklärung anforderst, wird Text an deinen Anbieter gesendet. Dabei können Kosten entstehen. Prüfe vorab, ob du vertrauliche Inhalte weitergeben darfst. PDF-Scans ohne Textebene kannst du nur ansehen.

[Android-Anleitung und Fehlerbehebung](../docs/android.md) · [Aus dem Quellcode bauen](../docs/android.md#build-from-source) · [Problem melden](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [Mitwirken oder eine Übersetzung verbessern](../CONTRIBUTING.md)

## Projekt und Quellenangabe

LessWrong Reader ist ein unabhängiges Open-Source-Projekt ohne Verbindung zu LessWrong oder den KI-Anbietern. Der Quellcode steht unter der [Apache-Lizenz 2.0](../LICENSE). Behalte bei der Weitergabe die jeweils geltenden Hinweise bei. Wenn du einen Fork veröffentlichst, verlinke bitte auf [LessWrong Reader](https://github.com/slirens/lesswrong-reader). Angaben zu Beiträgen Dritter findest du in [NOTICE](../NOTICE) und in den [Schriftlizenzen](../app/src/main/assets/fonts).

[Wie die Sprachen der Dokumentation ausgewählt wurden](README.md)
