# LessWrong Reader · 原文と訳文を読み比べる

[English](../README.md) · [简体中文](README.zh.md) · **日本語** · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Русский](README.ru.md) · [Português](README.pt.md) · [Bahasa Indonesia](README.id.md)

**LessWrong の記事を一段落ずつ、英語と日本語で読み比べられます。** Android アプリで記事を開き、**翻译**（翻訳）をタップ。記事をチャットに貼り付ける手間が省けます。気になる脚注を開いたり、コメント欄に移動したり、印象に残った一節を保存したりできます。

[Android APK](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.0-android-debug.apk) · [Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.1-windows-x64-setup.exe) · [Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.1-windows-arm64-setup.exe) · [Web 版をセルフホストする](../portable/README.md) · [すべてのリリース](https://github.com/slirens/lesswrong-reader/releases)

![Android で英語のサンプル記事「Why Agents Fail Silently」と中国語訳を左右に並べた画面](../docs/assets/compare.png)

*同梱のサンプル記事を使った Android 版の表示例。[ダークモードの目次を見る](../docs/assets/contents.png)。*

## お使いの端末に合わせて選ぶ

| 端末・環境 | はじめ方 | 読める内容と提供状況 |
| --- | --- | --- |
| Android 8 以降のスマートフォン、タブレット、折りたたみ端末 | [APK をインストール](../docs/android.md) | LessWrong のサイト、記事、取得可能なコメント、ブックマーク。対応端末ではテキストを含む PDF も読めます |
| Windows PC・Surface | [x64 または ARM64 を選択](../platforms/windows/README.md) | 公開記事のリンクを貼り付けて本文を読み、目次から各節に移動できます |
| ブラウザー・セルフホスト | [Node.js で起動](../portable/README.md) | 公開記事をパソコンで読めます。タブレットからは HTTPS で接続します |
| iPadOS 17 以降 | [Xcode プロジェクト](../platforms/ipados/README.md) | ソースコードのみ。署名済みの iPad アプリは未公開です |
| HarmonyOS NEXT | [DevEco Studio プロジェクト](../platforms/harmonyos/README.md) | ソースコードのみ。読書モードには、ご自身で用意した HTTPS 対応の Web 版が必要です |

Android v1.0.0 は **デバッグ版 APK** です。Windows v1.0.1 のインストーラーはどちらも **未署名** です。インストール前に [SHA-256 ハッシュ値](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/SHA256SUMS.txt)を照合してください。Android 版は OPPO Pad 3 Pro の実機で検証済みです。Windows x64 版は基本動作を確認しました。ARM64 版は実機での検証がまだです。

## Android で記事を読んでみる

1. **まずは原文を読む。** ホームページから記事を開くか、他のアプリから Reader にリンクを共有します。**翻译** の横の矢印をタップして **原文排版** を選ぶと、原文が読みやすく整います。原文を読むだけなら AI サービスのアカウントは不要です。
2. **訳文と読み比べる。** **目标语言**（翻訳先の言語）と翻訳サービスを選びます。英語の原文と中国語訳を並べる場合は **原文与中文对照** をタップします。この項目の言語名は選択に応じて変わります。横向きで幅に余裕があるときは左右に並び、狭い画面では各段落の下に訳文が表示されます。
3. **議論を追い、気になる箇所を残す。** **目录与评论**（目次とコメント）から各節や返信に移動できます。本文をダブルタップすると記事全体を、段落を長押しするとその一節だけを保存できます。**退出阅读模式**（読書モードを終了）で元のウェブページに戻ります。

Reader は、今読んでいる箇所の近くから優先して翻訳します。Android 版では、画面に表示された記事タイトル、脚注、リンクの文言、取得可能な返信も翻訳できます。折りたたまれた返信も対象です。絞り込みやページ送りには LessWrong の機能をそのまま使えます。

## 対応言語・API キー・料金

**アプリの表示は主に中国語です。** 上の 9 言語のガイドはすべて同じアプリを紹介しています。Android 版の翻訳先は簡体字中国語、繁体字中国語、英語、日本語、韓国語です。Windows 版と Web 版では簡体字中国語、繁体字中国語、日本語を選べます。

- **Android 版**では、対象の ChatGPT プラン、またはご自身の API キーで OpenAI、Gemini、Claude、DeepSeek、Kimi、GLM や互換 API を利用できます。モデルと、そのモデルで利用できる推論設定を選べます。サービスから報告されたこの端末のトークン使用量も確認できます。
- **Windows 版と Web 版**は OpenAI API を使います。Windows 版で入力したキーはアプリの終了時に消去されます。セルフホストする Web 版ではキーをサーバー側で管理します。
- **翻訳の利用は任意です。** 翻訳や解説を依頼すると、選択したサービスにテキストが送られ、料金が発生する場合があります。機密情報を含む文書は送信してよいか事前に確認してください。テキスト層のないスキャン PDF は閲覧のみ可能です。

[Android 版の使い方とトラブル対処](../docs/android.md) · [ソースからビルド](../docs/android.md#build-from-source) · [不具合を報告](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [開発や翻訳に参加](../CONTRIBUTING.md)

## プロジェクトとクレジット

LessWrong Reader は、LessWrong および各 AI サービス提供元とは提携していない独立したオープンソースプロジェクトです。コードには [Apache 2.0](../LICENSE) が適用されます。再配布時には該当する権利表示を残してください。フォークを公開する際は、元の [LessWrong Reader](https://github.com/slirens/lesswrong-reader) へのリンクをお願いします。サードパーティーのクレジットは [NOTICE](../NOTICE) に、[フォントのライセンス](../app/src/main/assets/fonts)は各フォントとともに収録しています。

[ドキュメントの言語を選んだ基準](README.md)
