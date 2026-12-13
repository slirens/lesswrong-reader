# LessWrong Reader – Zweisprachig lesen und übersetzen

[English](../README.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · [Español](README.es.md) · **Deutsch** · [Français](README.fr.md) · [Русский](README.ru.md) · [Português](README.pt.md) · [Bahasa Indonesia](README.id.md)

**Vergleiche Original und Übersetzung Absatz für Absatz.** Öffne einen LessWrong-Beitrag in der Android-App und tippe auf **翻译** (Übersetzen). Beim Lesen kannst du einer Fußnote folgen, zur Diskussion springen oder eine Textstelle speichern, ohne den Beitrag in einen Chat kopieren zu müssen.

[Android-APK](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.0-android-debug.apk) · [Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.1-windows-x64-setup.exe) · [Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.1-windows-arm64-setup.exe) · [Webversion selbst hosten](../portable/README.md) · [Alle Versionen](https://github.com/slirens/lesswrong-reader/releases)

![Android-Leseansicht mit dem englischen Beispieltext „Why Agents Fail Silently“ und der chinesischen Übersetzung in zwei Spalten](../docs/assets/compare.png)

*Vorschau der Android-Leseansicht mit dem mitgelieferten Beispieltext. [Inhaltsverzeichnis im Dunkelmodus ansehen](../docs/assets/contents.png).*

## Welche Version passt zu dir?

| Gerät | Erste Schritte | Funktionsumfang |
| --- | --- | --- |
| Android ab 8.0 · Smartphone, Tablet oder Faltgerät | [APK installieren](../docs/android.md) | LessWrong direkt in der App, Beiträge, verfügbare Kommentare, Lesezeichen und auf unterstützten Geräten PDFs mit Textebene |
| Windows · PC oder Surface | [x64 oder ARM64 auswählen](../platforms/windows/README.md) | Link zu einem öffentlichen Beitrag einfügen, den Text lesen und zwischen Abschnitten springen |
| Browser · selbst gehostet | [Mit Node.js starten](../portable/README.md) | Öffentliche Beiträge am Computer oder per HTTPS auf dem Tablet lesen |
| iPadOS ab 17 | [Xcode-Projekt](../platforms/ipados/README.md) | Nur Quellcode. Eine signierte iPad-App wurde bislang nicht veröffentlicht. |
| HarmonyOS NEXT | [DevEco-Studio-Projekt](../platforms/harmonyos/README.md) | Nur Quellcode. Der Lesemodus greift per HTTPS auf deine eigene Webversion zu. |

Android v1.0.0 steht als **Debug-APK** bereit. Die beiden Windows-Installationsprogramme für v1.0.1 sind **nicht signiert**. Vergleiche vor der Installation die [SHA-256-Prüfsummen](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/SHA256SUMS.txt). Die Android-App wurde auf einem OPPO Pad 3 Pro getestet. Für Windows x64 gab es einen kurzen Funktionstest. Der Test auf ARM64-Hardware steht noch aus.

## Einen Beitrag auf Android lesen

1. **Im Original beginnen.** Öffne einen Beitrag auf der Startseite oder teile einen Link mit Reader. Tippe auf den Pfeil neben **翻译** und wähle **原文排版**, um das Original in der Leseansicht zu öffnen. Dafür brauchst du kein Konto bei einem KI-Anbieter.
2. **Formulierungen vergleichen.** Wähle unter **目标语言** die Zielsprache und richte einen Übersetzungsdienst ein. Für Englisch und Chinesisch wählst du **原文与中文对照**. Die Bezeichnung richtet sich nach der gewählten Sprache. In breiten Fenstern im Querformat stehen Original und Übersetzung nebeneinander. In schmalen Fenstern folgt die Übersetzung direkt unter dem jeweiligen Absatz.
3. **Zur Diskussion springen.** Über **目录与评论** erreichst du das Inhaltsverzeichnis und die Kommentare. Tippe zweimal auf den Text, um den ganzen Beitrag zu speichern, oder halte einen Absatz gedrückt, um nur diese Stelle zu speichern. Mit **退出阅读模式** kehrst du zur Originalseite zurück.

Reader übersetzt zuerst den Text in der Nähe deiner Leseposition. Unter Android kann die App außerdem sichtbare Beitragstitel, Fußnoten, Linktexte und zugängliche Antworten übersetzen, auch wenn diese eingeklappt sind. Filter und Seitenwechsel funktionieren weiterhin über LessWrong.

## Sprachen, API-Schlüssel und Kosten

**Die Benutzeroberfläche ist überwiegend auf Chinesisch.** Die neun Anleitungen beschreiben dieselbe App. Unter Android stehen Chinesisch in vereinfachter und traditioneller Schrift, Englisch, Japanisch und Koreanisch als Zielsprachen zur Wahl. Windows und die Webversion unterstützen beide chinesischen Schriftvarianten sowie Japanisch. Deutsch ist derzeit nur als Sprache der Anleitung verfügbar.

- **Android** unterstützt berechtigte ChatGPT-Tarife sowie eigene API-Schlüssel für OpenAI, Gemini, Claude, DeepSeek, Kimi, GLM und kompatible Endpunkte. Du kannst ein Modell auswählen, die verfügbaren Reasoning-Optionen anpassen und den vom Dienst gemeldeten Token-Verbrauch auf diesem Gerät einsehen.
- **Windows und die Webversion** nutzen die OpenAI-API. Unter Windows bleibt der Schlüssel für die laufende Sitzung gespeichert. Bei der selbst gehosteten Webversion verbleibt er auf dem Server.
- **Die Übersetzung ist optional.** Wenn du eine Übersetzung oder Erklärung anforderst, wird Text an deinen Anbieter gesendet. Dabei können Kosten entstehen. Prüfe vorab, ob du vertrauliche Inhalte weitergeben darfst. PDF-Scans ohne Textebene kannst du nur ansehen.

[Android-Anleitung und Fehlerbehebung](../docs/android.md) · [Aus dem Quellcode bauen](../docs/android.md#build-from-source) · [Problem melden](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [Mitwirken oder eine Übersetzung verbessern](../CONTRIBUTING.md)

## Projekt und Quellenangabe

LessWrong Reader ist ein unabhängiges Open-Source-Projekt ohne Verbindung zu LessWrong oder den KI-Anbietern. Der Quellcode steht unter der [Apache-Lizenz 2.0](../LICENSE). Behalte bei der Weitergabe die jeweils geltenden Hinweise bei. Wenn du einen Fork veröffentlichst, verlinke bitte auf [LessWrong Reader](https://github.com/slirens/lesswrong-reader). Angaben zu Beiträgen Dritter findest du in [NOTICE](../NOTICE) und in den [Schriftlizenzen](../app/src/main/assets/fonts).

[Wie die Sprachen der Dokumentation ausgewählt wurden](README.md)
