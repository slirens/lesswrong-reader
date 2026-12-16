# LessWrong Reader · 원문과 번역문을 함께 읽는 앱

[English](../README.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Русский](README.ru.md) · [Português](README.pt.md) · [Bahasa Indonesia](README.id.md) · **한국어** · [繁體中文](README.zh-TW.md)

**LessWrong 글을 읽다가 낯선 표현이 나오면 영어 원문과 한국어 번역을 문단별로 비교해 보세요.** Android에서 글을 열고 **번역 ▾ → 대역**을 선택하면 됩니다. 채팅창에 링크를 붙여 넣을 필요 없이 각주를 확인하고, 읽던 문단으로 돌아오거나 댓글로 건너뛸 수 있습니다.

[Android APK 다운로드](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-android-debug.apk) · [Windows x64 다운로드](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-x64-setup.exe) · [Windows ARM64 다운로드](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-arm64-setup.exe) · [웹 버전 직접 호스팅](../portable/README.md) · [모든 릴리스](https://github.com/slirens/lesswrong-reader/releases)

![Android 가로 화면에 영어 원문 A better question과 한국어 번역 더 나은 질문이 나란히 표시된 모습](../docs/assets/compare-ko.png)

*앱에서 예시 글을 연 화면입니다. [좁은 화면에서 다크 모드로 목차 보기](../docs/assets/contents-ko.png)*

## 기기에 맞는 버전 선택하기

| 기기 | 설치 및 사용 방법 | 읽을 수 있는 내용 |
| --- | --- | --- |
| Android 8.0 이상 스마트폰, 태블릿, 폴더블 기기 | [APK 설치 안내](../docs/android.md) | LessWrong 홈페이지, 게시글, 불러올 수 있는 댓글과 저장한 글·문단. 최신 PDF 기능을 지원하는 기기에서는 PDF도 가져올 수 있습니다. |
| Windows PC 또는 Surface | [x64 또는 ARM64 선택](../platforms/windows/README.md) | 공개 게시글 링크를 붙여 넣으면 목차에서 원하는 부분으로 이동하고 원문과 번역을 비교할 수 있습니다. |
| 웹 브라우저 | [Node.js로 직접 호스팅](../portable/README.md) | 컴퓨터에서 공개 게시글을 읽거나 태블릿에서 HTTPS로 접속할 수 있습니다. |
| iPadOS 17 이상 | [Xcode 프로젝트](../platforms/ipados/README.md) | 소스 코드를 제공합니다. 서명된 iPad 설치 파일은 아직 없습니다. |
| HarmonyOS NEXT | [DevEco Studio 프로젝트](../platforms/harmonyos/README.md) | 소스 코드를 제공합니다. 읽기 모드를 사용하려면 직접 호스팅하는 HTTPS 서버가 필요합니다. |

v1.0.2의 Android 앱은 **디버그 APK**로 배포되며 Windows 설치 파일 두 개는 모두 **서명되지 않았습니다**. 설치 전에 [SHA-256 체크섬](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/SHA256SUMS.txt)을 확인하세요. Windows ARM64는 실제 기기에서 검증이 필요합니다.

## Android에서 첫 글 읽기

1. **원문 읽기.** 홈페이지에서 글을 열거나 다른 앱에서 링크를 Reader로 공유하세요. **번역** 옆 화살표를 눌러 **원문**을 선택하면 AI 계정 없이도 읽을 수 있습니다.
2. **한국어로 읽기.** **번역 ▾ → 도착어 → 한국어**를 선택하세요. 처음 번역할 때 안내에 따라 서비스를 연결합니다. **번역**을 누르면 번역문만 보이고, **번역 ▾ → 대역**을 선택하면 넓은 가로 화면에서는 두 열로, 세로 화면이나 좁은 창에서는 원문 바로 아래에 번역문이 표시됩니다.
3. **목차와 댓글 보기.** **목차 및 댓글**을 눌러 원하는 절이나 토론으로 이동하세요. **읽기 모드 종료**를 누르면 같은 글의 웹페이지로 돌아갑니다.
4. **다시 읽을 글 저장하기.** 본문을 두 번 탭하면 글 전체가 저장됩니다. 실수로 저장했다면 **실행 취소**를 누르세요. 처음 두 번 탭했을 때와 사이드바에서 **북마크**를 처음 열었을 때 각각 한 번씩 짧은 안내가 나타납니다.

일부만 선택하려면 본문의 단어를 길게 누른 뒤 양쪽 선택 핸들을 드래그하세요. **선택 영역** 또는 **전체 문단**을 고른 다음 **복사**, **공유**, **번역**, **설명**, **저장** 중 원하는 작업을 선택할 수 있습니다.

Reader는 지금 읽는 부분부터 번역합니다. Android에서는 목록에 보이는 글 제목과 각주, 링크 문구, 사이트에서 불러올 수 있는 댓글과 접힌 답글까지 번역할 수 있습니다. 페이지 이동과 필터는 LessWrong에서 쓰던 방식 그대로 이용하세요.

## 번역 언어, 계정 및 비용

Android, Windows, 웹 버전에서 **11개 언어**로 번역할 수 있습니다. 한국어, 영어, 중국어 간체와 번체, 일본어, 스페인어, 독일어, 프랑스어, 러시아어, 포르투갈어, 인도네시아어를 지원합니다.

기본 도착어는 시스템 언어이며, 지원하지 않는 언어일 경우 영어를 사용합니다. 직접 고른 도착어는 앱을 다시 열어도 유지됩니다. **시스템 설정 따르기**를 선택하면 기본값으로 돌아갑니다. Android의 버튼과 메뉴는 도착어와 별개로 시스템 언어를 따릅니다. 사용량, 읽기 설정, PDF 가져오기 화면에는 중국어가 일부 남아 있습니다.

- **Android**에서는 지원되는 ChatGPT 요금제를 이용하거나 OpenAI, Gemini, Claude, DeepSeek, Kimi, GLM 또는 OpenAI 호환 서비스의 API 키를 사용할 수 있습니다. 연결한 서비스에서 제공하는 모델과 해당 모델이 지원하는 추론 옵션을 선택하고 기기에 기록된 토큰 사용량을 확인할 수 있습니다.
- **Windows와 웹 버전**은 OpenAI API를 사용합니다. Windows에서는 앱이 실행되는 동안에만 키를 보관합니다. 직접 호스팅하는 웹 버전은 서버에서 키를 관리합니다.
- **번역과 설명을 요청하면 해당 텍스트가 선택한 서비스로 전송되며 요금이 발생할 수 있습니다.** 문서 내용을 외부로 보내도 되는지 먼저 확인하세요. 텍스트가 없는 스캔 PDF는 페이지별로 볼 수 있지만 문자 인식(OCR)은 아직 지원하지 않습니다.

[Android 사용법과 문제 해결](../docs/android.md) · [소스에서 빌드하기](../docs/android.md#build-from-source) · [문제 신고](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [번역과 개발에 참여하기](../CONTRIBUTING.md)

## 오픈 소스 및 출처 표기

LessWrong Reader는 LessWrong이나 AI 서비스 제공업체와 제휴 관계가 없는 독립 오픈 소스 프로젝트입니다. 코드는 [Apache 2.0 라이선스](../LICENSE)로 배포됩니다. 재배포할 때 관련 고지 사항을 유지하고 공개 포크에는 [원본 저장소 링크](https://github.com/slirens/lesswrong-reader)를 남겨 주세요. 외부 저작물에 대한 정보는 [NOTICE](../NOTICE)와 [글꼴 라이선스](../app/src/main/assets/fonts)에서 확인할 수 있습니다.

[문서 언어 선정 기준](README.md)
