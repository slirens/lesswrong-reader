# LessWrong Reader · 原文と訳文を読み比べる

[English](../README.md) · [简体中文](README.zh.md) · **日本語** · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Русский](README.ru.md) · [Português](README.pt.md) · [Bahasa Indonesia](README.id.md) · [한국어](README.ko.md) · [繁體中文](README.zh-TW.md)

**LessWrong の記事を一段落ずつ、英語と日本語で読み比べられます。** Android アプリで記事を開き、**翻訳 ▾ → 対訳**をタップ。記事をチャットに貼り付ける手間が省けます。気になる脚注を開いたり、コメント欄に移動したり、印象に残った一節を保存したりできます。

[Android APK](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-android-debug.apk) · [Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-x64-setup.exe) · [Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-arm64-setup.exe) · [Web 版をセルフホストする](../portable/README.md) · [すべてのリリース](https://github.com/slirens/lesswrong-reader/releases)

![表示例 · 英語から日本語へ](../docs/assets/compare-ja.png)

*表示例 · 英語から日本語へ · [ダークモード](../docs/assets/contents-ja.png) · [試し読み](https://slirens.github.io/lesswrong-reader/ja/)*

## お使いの端末に合わせて選ぶ

| 端末・環境 | はじめ方 | 読める内容と提供状況 |
| --- | --- | --- |
| Android 8 以降のスマートフォン、タブレット、折りたたみ端末 | [APK をインストール](../docs/android.md) | LessWrong のサイト、記事、取得可能なコメント、ブックマーク。対応端末ではテキストを含む PDF も読めます |
| Windows PC・Surface | [x64 または ARM64 を選択](../platforms/windows/README.md) | 公開記事のリンクを貼り付けて本文を読み、目次から各節に移動できます |
| ブラウザー・セルフホスト | [Node.js で起動](../portable/README.md) | 公開記事をパソコンで読めます。タブレットからは HTTPS で接続します |
| iPadOS 17 以降 | [Xcode プロジェクト](../platforms/ipados/README.md) | ソースコードのみ。署名済みの iPad アプリは未公開です |
| HarmonyOS NEXT | [DevEco Studio プロジェクト](../platforms/harmonyos/README.md) | ソースコードのみ。読書モードには、ご自身で用意した HTTPS 対応の Web 版が必要です |

Android v1.0.2 はデバッグ版 APK です。Windows 用はどちらも未署名です。[SHA-256](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/SHA256SUMS.txt) をご確認ください。ARM64 実機では未検証です。

## Android で記事を読んでみる

1. 公開記事を開き、**翻訳 ▾ → 原文** を選びます。原文はログインなしで読めます。
2. **翻訳先の言語** で日本語を選び、**対訳** をタップします。訳文だけ読むには **翻訳**、元のページに戻るには **閲覧を終了** をタップします。
3. **目次とコメント** で移動し、本文をダブルタップして記事を保存できます。長押し後にハンドルをドラッグし、**選択範囲** をタップすると、その部分だけを翻訳できます。

Reader は、今読んでいる箇所の近くから優先して翻訳します。Android 版では、画面に表示された記事タイトル、脚注、リンクの文言、取得可能な返信も翻訳できます。折りたたまれた返信も対象です。絞り込みやページ送りには LessWrong の機能をそのまま使えます。

## 対応言語・API キー・料金

Android・Windows・Web 版は上記 11 種類の翻訳先に対応しています。主なボタンと初期の翻訳先は端末の言語に従います。選んだ翻訳先は保存され、**システムに合わせる** で元に戻せます。一部の画面は中国語です。

- **Android 版**では、対象の ChatGPT プラン、またはご自身の API キーで OpenAI、Gemini、Claude、DeepSeek、Kimi、GLM や互換 API を利用できます。モデルと、そのモデルで利用できる推論設定を選べます。サービスから報告されたこの端末のトークン使用量も確認できます。
- **Windows 版と Web 版**は OpenAI API を使います。Windows 版で入力したキーはアプリの終了時に消去されます。セルフホストする Web 版ではキーをサーバー側で管理します。
- **翻訳の利用は任意です。** 翻訳や解説を依頼すると、選択したサービスにテキストが送られ、料金が発生する場合があります。機密情報を含む文書は送信してよいか事前に確認してください。テキスト層のないスキャン PDF は閲覧のみ可能です。

[Android 版の使い方とトラブル対処](../docs/android.md) · [ソースからビルド](../docs/android.md#build-from-source) · [不具合を報告](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [開発や翻訳に参加](../CONTRIBUTING.md)

## プロジェクトとクレジット

LessWrong Reader は、LessWrong および各 AI サービス提供元とは提携していない独立したオープンソースプロジェクトです。コードには [Apache 2.0](../LICENSE) が適用されます。再配布時には該当する権利表示を残してください。フォークを公開する際は、元の [LessWrong Reader](https://github.com/slirens/lesswrong-reader) へのリンクをお願いします。サードパーティーのクレジットは [NOTICE](../NOTICE) に、[フォントのライセンス](../app/src/main/assets/fonts)は各フォントとともに収録しています。

[ドキュメントの言語を選んだ基準](README.md)
