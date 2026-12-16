# LessWrong Reader · Lecture bilingue de LessWrong

[English](../README.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · [Español](README.es.md) · [Deutsch](README.de.md) · **Français** · [Русский](README.ru.md) · [Português](README.pt.md) · [Bahasa Indonesia](README.id.md) · [한국어](README.ko.md) · [繁體中文](README.zh-TW.md)

**Lisez LessWrong en deux langues, paragraphe par paragraphe.** Ouvrez un essai dans l’application Android, touchez **Traduire ▾ → Bilingue** et comparez la traduction au texte original au fil de votre lecture. Consultez une note de bas de page, rejoignez la discussion ou enregistrez un passage sans avoir à copier l’article dans une conversation avec une IA.

[APK Android](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-android-debug.apk) · [Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-x64-setup.exe) · [Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-arm64-setup.exe) · [Héberger le lecteur web](../portable/README.md) · [Toutes les versions](https://github.com/slirens/lesswrong-reader/releases)

![Exemple · De l’anglais au français](../docs/assets/compare-fr.png)

*Exemple · De l’anglais au français · [Mode sombre](../docs/assets/contents-fr.png) · [Essayer l’exemple](https://slirens.github.io/lesswrong-reader/fr/)*

## Choisir une version

| Appareil | Pour commencer | Fonctionnalités |
| --- | --- | --- |
| Android 8 ou ultérieur · téléphone, tablette ou appareil pliable | [Installer l’APK](../docs/android.md) | Accès direct au site LessWrong, articles, commentaires disponibles, marque-pages et lecture de PDF avec du texte sur les appareils compatibles |
| Windows · PC ou Surface | [Choisir entre x64 et ARM64](../platforms/windows/README.md) | Collez le lien d’un article public pour le lire et parcourir ses sections |
| Navigateur · hébergement sur votre serveur | [Démarrer avec Node.js](../portable/README.md) | Articles publics sur votre ordinateur ou sur une tablette via HTTPS |
| iPadOS 17 ou ultérieur | [Projet Xcode](../platforms/ipados/README.md) | Code source uniquement. Aucune application signée pour iPad n’a encore été publiée |
| HarmonyOS NEXT | [Projet DevEco Studio](../platforms/harmonyos/README.md) | Code source uniquement. Le mode lecture utilise le lecteur web que vous hébergez en HTTPS |

L’APK Android v1.0.2 est une version de débogage. Les installateurs Windows ne sont pas signés. Vérifiez les [empreintes SHA-256](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/SHA256SUMS.txt). Les essais sur matériel ARM64 restent à faire.

## Lire un premier article sur Android

1. Ouvrez un article public et choisissez **Traduire ▾ → Original** pour lire sans vous connecter.
2. Choisissez le français dans **Langue cible**, puis **Bilingue**. **Traduire** affiche uniquement la traduction. **Quitter la lecture** revient à la page du site.
3. Naviguez avec **Plan et commentaires**. Touchez deux fois le texte pour enregistrer l’article. Pour un extrait, appuyez longuement, faites glisser les poignées puis touchez **Sélection**.

Reader traduit en priorité le texte à proximité de votre position de lecture. Sur Android, il peut aussi traduire les titres d’articles visibles, les notes de bas de page, le texte des liens et les réponses accessibles, même repliées. LessWrong continue de gérer les filtres et la pagination.

## Langues, clés et coûts

Les versions Android, Windows et web proposent les 11 langues ci-dessus. Les commandes principales et la langue cible initiale suivent le système. Votre choix est conservé. Sélectionnez **Langue du système** pour rétablir le réglage initial. Certains écrans restent en chinois.

- **Android** accepte un abonnement ChatGPT éligible ou votre propre clé d’API pour OpenAI, Gemini, Claude, DeepSeek, Kimi, GLM ou un service compatible. Vous pouvez choisir le modèle, régler les paramètres de raisonnement disponibles et consulter la consommation de jetons (*tokens*) signalée par le fournisseur pour cet appareil.
- **Les versions Windows et web** utilisent l’API OpenAI. Sous Windows, la clé est conservée le temps de la session. Si vous hébergez le lecteur web, la clé reste sur votre serveur.
- **La traduction est facultative.** Lorsque vous demandez une traduction ou une explication, le texte est envoyé à votre fournisseur et des frais peuvent s’appliquer. Vérifiez les documents confidentiels avant de les traduire. Les PDF numérisés sans couche de texte sont uniquement consultables en image.

[Guide Android et dépannage](../docs/android.md) · [Compiler à partir des sources](../docs/android.md#build-from-source) · [Signaler un problème](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [Contribuer ou améliorer une traduction](../CONTRIBUTING.md)

## Projet et attribution

LessWrong Reader est un projet open source indépendant, sans affiliation avec LessWrong ni avec les fournisseurs d’IA. Le code est distribué sous [licence Apache 2.0](../LICENSE). En cas de redistribution, conservez les mentions applicables. Si vous publiez un *fork*, merci d’inclure un lien vers [LessWrong Reader](https://github.com/slirens/lesswrong-reader). Consultez les crédits des tiers dans [NOTICE](../NOTICE) et les [licences des polices de caractères](../app/src/main/assets/fonts).

[Comment les langues de la documentation ont été choisies](README.md)
