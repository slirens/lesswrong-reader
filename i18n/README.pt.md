# LessWrong Reader · Leitura bilíngue no LessWrong

[English](../README.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Русский](README.ru.md) · **Português** · [Bahasa Indonesia](README.id.md) · [한국어](README.ko.md) · [繁體中文](README.zh-TW.md)

**Leia o LessWrong em dois idiomas, parágrafo por parágrafo.** Abra um ensaio no aplicativo para Android, toque em **Traduzir ▾ → Bilíngue** e compare a tradução com o original enquanto lê. Consulte uma nota de rodapé, vá direto para a discussão ou salve um trecho sem precisar copiar o artigo para uma conversa com uma IA.

[APK para Android](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-android-debug.apk) · [Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-x64-setup.exe) · [Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-arm64-setup.exe) · [Hospede o leitor web no seu servidor](../portable/README.md) · [Todas as versões](https://github.com/slirens/lesswrong-reader/releases)

![Exemplo · Do inglês para o português](../docs/assets/compare-pt.png)

*Exemplo · Do inglês para o português · [Modo escuro](../docs/assets/contents-pt.png) · [Experimentar](https://slirens.github.io/lesswrong-reader/pt/)*

## Escolha sua versão

| Dispositivo | Como começar | Recursos |
| --- | --- | --- |
| Android 8 ou superior · celular, tablet ou dobrável | [Instalar o APK](../docs/android.md) | Acesso direto ao site do LessWrong, artigos, comentários disponíveis, favoritos e leitura de PDFs com texto em dispositivos compatíveis |
| Windows · PC ou Surface | [Escolher entre x64 e ARM64](../platforms/windows/README.md) | Cole o link de um artigo público para ler o texto e navegar pelas seções |
| Navegador · servidor próprio | [Executar com Node.js](../portable/README.md) | Artigos públicos no computador ou em um tablet via HTTPS |
| iPadOS 17 ou superior | [Projeto do Xcode](../platforms/ipados/README.md) | Apenas código-fonte. Ainda não há aplicativo assinado para iPad disponível para download |
| HarmonyOS NEXT | [Projeto do DevEco Studio](../platforms/harmonyos/README.md) | Apenas código-fonte. O modo de leitura usa o leitor web que você hospeda em um servidor HTTPS |

O APK para Android v1.0.2 é de depuração. Os instaladores do Windows não têm assinatura digital. Confira os [valores SHA-256](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/SHA256SUMS.txt). O teste em equipamento ARM64 ainda está pendente.

## Leia seu primeiro artigo no Android

1. Abra um artigo público e selecione **Traduzir ▾ → Original** para ler sem fazer login.
2. Escolha português em **Idioma de destino** e toque em **Bilíngue**. **Traduzir** mostra apenas a tradução. **Sair da leitura** volta ao site.
3. Navegue com **Índice e comentários**. Toque duas vezes no texto para salvar o artigo. Para trabalhar com um trecho, toque e segure, arraste as alças e toque em **Seleção**.

O Reader dá prioridade ao trecho que você está lendo. No Android, também pode traduzir os títulos dos artigos visíveis, as notas de rodapé, o texto dos links e as respostas disponíveis, inclusive as recolhidas. O LessWrong continua responsável pelos filtros e pela paginação.

## Idiomas, chaves e custos

Android, Windows e a versão web oferecem os 11 idiomas acima. Os botões principais e o destino inicial seguem o sistema. A escolha fica salva. Selecione **Idioma do sistema** para restaurar o padrão. Algumas telas ainda estão em chinês.

- **No Android**, use um plano elegível do ChatGPT ou sua própria chave de API para OpenAI, Gemini, Claude, DeepSeek, Kimi, GLM ou um serviço compatível. Você pode escolher o modelo, ajustar as opções de raciocínio disponíveis e consultar o consumo de tokens informado pelo provedor para este dispositivo.
- **As versões para Windows e web** usam a API da OpenAI. No Windows, a chave fica disponível apenas durante a sessão. Se você hospedar o leitor web, a chave ficará no servidor.
- **A tradução é opcional.** Quando você pede uma tradução ou explicação, o texto é enviado ao provedor e pode haver cobrança. Verifique se o documento contém informações confidenciais antes de traduzi-lo. Os PDFs digitalizados sem camada de texto estão disponíveis apenas para visualização.

[Guia do Android e solução de problemas](../docs/android.md) · [Compilar a partir do código-fonte](../docs/android.md#build-from-source) · [Relatar um problema](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [Contribuir ou melhorar uma tradução](../CONTRIBUTING.md)

## Projeto e atribuição

O LessWrong Reader é um projeto independente de código aberto, sem vínculo com o LessWrong ou com os provedores de IA. O código é distribuído sob a [licença Apache 2.0](../LICENSE). Ao redistribuí-lo, mantenha os avisos aplicáveis. Se publicar um *fork*, pedimos que inclua um link para o [LessWrong Reader](https://github.com/slirens/lesswrong-reader). Consulte os créditos de terceiros em [NOTICE](../NOTICE) e as [licenças das fontes](../app/src/main/assets/fonts).

[Como escolhemos os idiomas da documentação](README.md)
