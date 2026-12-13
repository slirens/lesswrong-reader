# LessWrong Reader · Lecture bilingue de LessWrong

[English](../README.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · [Español](README.es.md) · [Deutsch](README.de.md) · **Français** · [Русский](README.ru.md) · [Português](README.pt.md) · [Bahasa Indonesia](README.id.md)

**Lisez LessWrong en deux langues, paragraphe par paragraphe.** Ouvrez un essai dans l’application Android, touchez **翻译** et comparez la traduction au texte original au fil de votre lecture. Consultez une note de bas de page, rejoignez la discussion ou enregistrez un passage sans avoir à copier l’article dans une conversation avec une IA.

[APK Android](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.0-android-debug.apk) · [Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.1-windows-x64-setup.exe) · [Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.1-windows-arm64-setup.exe) · [Héberger le lecteur web](../portable/README.md) · [Toutes les versions](https://github.com/slirens/lesswrong-reader/releases)

![Vue de lecture sur Android avec l’essai d’exemple « Why Agents Fail Silently » en anglais et sa traduction chinoise côte à côte](../docs/assets/compare.png)

*Aperçu sur Android avec le texte d’exemple fourni dans l’application. [Voir le sommaire en mode sombre](../docs/assets/contents.png).*

## Choisir une version

| Appareil | Pour commencer | Fonctionnalités |
| --- | --- | --- |
| Android 8 ou ultérieur · téléphone, tablette ou appareil pliable | [Installer l’APK](../docs/android.md) | Accès direct au site LessWrong, articles, commentaires disponibles, marque-pages et lecture de PDF avec du texte sur les appareils compatibles |
| Windows · PC ou Surface | [Choisir entre x64 et ARM64](../platforms/windows/README.md) | Collez le lien d’un article public pour le lire et parcourir ses sections |
| Navigateur · hébergement sur votre serveur | [Démarrer avec Node.js](../portable/README.md) | Articles publics sur votre ordinateur ou sur une tablette via HTTPS |
| iPadOS 17 ou ultérieur | [Projet Xcode](../platforms/ipados/README.md) | Code source uniquement. Aucune application signée pour iPad n’a encore été publiée |
| HarmonyOS NEXT | [Projet DevEco Studio](../platforms/harmonyos/README.md) | Code source uniquement. Le mode lecture utilise le lecteur web que vous hébergez en HTTPS |

La version v1.0.0 pour Android est un **APK de débogage**. Les deux programmes d’installation de la version v1.0.1 pour Windows **ne sont pas signés**. Vérifiez les [empreintes SHA-256](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/SHA256SUMS.txt) avant l’installation. La version Android a été testée sur une tablette OPPO Pad 3 Pro. Les fonctions de base ont été vérifiées sous Windows x64. Les tests sur un appareil ARM64 restent à faire.

## Lire un premier article sur Android

1. **Commencez par le texte original.** Ouvrez un article depuis la page d’accueil ou partagez un lien avec Reader. Touchez la flèche à côté de **翻译** et choisissez **原文排版** pour une mise en page épurée. Vous pouvez lire l’original sans compte auprès d’un service d’IA.
2. **Comparez les formulations.** Choisissez **目标语言** (langue cible) et un service de traduction. Pour afficher l’anglais et le chinois ensemble, sélectionnez **原文与中文对照**. Le libellé varie selon la langue choisie. Dans une fenêtre large en mode paysage, les deux textes s’affichent en colonnes. Dans une fenêtre étroite, chaque traduction figure sous le paragraphe original.
3. **Suivez la discussion.** Touchez **目录与评论** pour accéder aux sections et aux réponses. Touchez deux fois le corps de l’article pour l’enregistrer en entier ou appuyez longuement sur un paragraphe pour ne garder que ce passage. **退出阅读模式** vous ramène à la page du site.

Reader traduit en priorité le texte à proximité de votre position de lecture. Sur Android, il peut aussi traduire les titres d’articles visibles, les notes de bas de page, le texte des liens et les réponses accessibles, même repliées. LessWrong continue de gérer les filtres et la pagination.

## Langues, clés et coûts

**L’interface est principalement en chinois.** Les neuf guides présentent la même application. Le français est disponible pour la documentation. Sous Android, vous pouvez traduire vers le chinois simplifié, le chinois traditionnel, l’anglais, le japonais et le coréen. Les versions Windows et web proposent le chinois simplifié, le chinois traditionnel et le japonais.

- **Android** accepte un abonnement ChatGPT éligible ou votre propre clé d’API pour OpenAI, Gemini, Claude, DeepSeek, Kimi, GLM ou un service compatible. Vous pouvez choisir le modèle, régler les paramètres de raisonnement disponibles et consulter la consommation de jetons (*tokens*) signalée par le fournisseur pour cet appareil.
- **Les versions Windows et web** utilisent l’API OpenAI. Sous Windows, la clé est conservée le temps de la session. Si vous hébergez le lecteur web, la clé reste sur votre serveur.
- **La traduction est facultative.** Lorsque vous demandez une traduction ou une explication, le texte est envoyé à votre fournisseur et des frais peuvent s’appliquer. Vérifiez les documents confidentiels avant de les traduire. Les PDF numérisés sans couche de texte sont uniquement consultables en image.

[Guide Android et dépannage](../docs/android.md) · [Compiler à partir des sources](../docs/android.md#build-from-source) · [Signaler un problème](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [Contribuer ou améliorer une traduction](../CONTRIBUTING.md)

## Projet et attribution

LessWrong Reader est un projet open source indépendant, sans affiliation avec LessWrong ni avec les fournisseurs d’IA. Le code est distribué sous [licence Apache 2.0](../LICENSE). En cas de redistribution, conservez les mentions applicables. Si vous publiez un *fork*, merci d’inclure un lien vers [LessWrong Reader](https://github.com/slirens/lesswrong-reader). Consultez les crédits des tiers dans [NOTICE](../NOTICE) et les [licences des polices de caractères](../app/src/main/assets/fonts).

[Comment les langues de la documentation ont été choisies](README.md)
