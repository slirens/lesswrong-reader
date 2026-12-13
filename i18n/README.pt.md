# LessWrong Reader · Leitura bilíngue no LessWrong

[English](../README.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Русский](README.ru.md) · **Português** · [Bahasa Indonesia](README.id.md)

**Leia o LessWrong em dois idiomas, parágrafo por parágrafo.** Abra um ensaio no aplicativo para Android, toque em **翻译** e compare a tradução com o original enquanto lê. Consulte uma nota de rodapé, vá direto para a discussão ou salve um trecho sem precisar copiar o artigo para uma conversa com uma IA.

[APK para Android](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.0-android-debug.apk) · [Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.1-windows-x64-setup.exe) · [Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.1-windows-arm64-setup.exe) · [Hospede o leitor web no seu servidor](../portable/README.md) · [Todas as versões](https://github.com/slirens/lesswrong-reader/releases)

![Tela de leitura no Android com o ensaio de exemplo “Why Agents Fail Silently” em inglês ao lado da tradução para o chinês](../docs/assets/compare.png)

*Prévia no Android com o texto de exemplo incluído no aplicativo. [Veja o sumário no modo escuro](../docs/assets/contents.png).*

## Escolha sua versão

| Dispositivo | Como começar | Recursos |
| --- | --- | --- |
| Android 8 ou superior · celular, tablet ou dobrável | [Instalar o APK](../docs/android.md) | Acesso direto ao site do LessWrong, artigos, comentários disponíveis, favoritos e leitura de PDFs com texto em dispositivos compatíveis |
| Windows · PC ou Surface | [Escolher entre x64 e ARM64](../platforms/windows/README.md) | Cole o link de um artigo público para ler o texto e navegar pelas seções |
| Navegador · servidor próprio | [Executar com Node.js](../portable/README.md) | Artigos públicos no computador ou em um tablet via HTTPS |
| iPadOS 17 ou superior | [Projeto do Xcode](../platforms/ipados/README.md) | Apenas código-fonte. Ainda não há aplicativo assinado para iPad disponível para download |
| HarmonyOS NEXT | [Projeto do DevEco Studio](../platforms/harmonyos/README.md) | Apenas código-fonte. O modo de leitura usa o leitor web que você hospeda em um servidor HTTPS |

A versão v1.0.0 para Android é um **APK de depuração**. Os dois instaladores da versão v1.0.1 para Windows **não têm assinatura digital**. Confira os [hashes SHA-256](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/SHA256SUMS.txt) antes de instalar. A versão para Android foi testada em um OPPO Pad 3 Pro. A versão para Windows x64 passou por testes básicos de funcionamento. Os testes em um dispositivo ARM64 ainda estão pendentes.

## Leia seu primeiro artigo no Android

1. **Comece pelo original.** Abra um artigo na página inicial ou compartilhe um link com o Reader. Toque na seta ao lado de **翻译** e escolha **原文排版** para ler sem distrações. Você pode ler o original sem uma conta em um serviço de IA.
2. **Compare os textos.** Escolha **目标语言** (idioma de destino) e um serviço de tradução. Para ler em inglês e chinês, selecione **原文与中文对照**. O nome dessa opção muda conforme o idioma escolhido. Em janelas largas na horizontal, os textos aparecem em duas colunas. Em janelas estreitas, a tradução fica logo abaixo de cada parágrafo.
3. **Acompanhe a discussão.** Toque em **目录与评论** para acessar as seções e as respostas. Toque duas vezes no corpo do artigo para salvá-lo nos favoritos ou mantenha um parágrafo pressionado para salvar apenas aquele trecho. Toque em **退出阅读模式** para voltar à página do site.

O Reader dá prioridade ao trecho que você está lendo. No Android, também pode traduzir os títulos dos artigos visíveis, as notas de rodapé, o texto dos links e as respostas disponíveis, inclusive as recolhidas. O LessWrong continua responsável pelos filtros e pela paginação.

## Idiomas, chaves e custos

**A interface está principalmente em chinês.** Os nove guias descrevem o mesmo aplicativo. O português está disponível na documentação. No Android, é possível traduzir para chinês simplificado, chinês tradicional, inglês, japonês e coreano. As versões para Windows e web oferecem chinês simplificado, chinês tradicional e japonês.

- **No Android**, use um plano elegível do ChatGPT ou sua própria chave de API para OpenAI, Gemini, Claude, DeepSeek, Kimi, GLM ou um serviço compatível. Você pode escolher o modelo, ajustar as opções de raciocínio disponíveis e consultar o consumo de tokens informado pelo provedor para este dispositivo.
- **As versões para Windows e web** usam a API da OpenAI. No Windows, a chave fica disponível apenas durante a sessão. Se você hospedar o leitor web, a chave ficará no servidor.
- **A tradução é opcional.** Quando você pede uma tradução ou explicação, o texto é enviado ao provedor e pode haver cobrança. Verifique se o documento contém informações confidenciais antes de traduzi-lo. Os PDFs digitalizados sem camada de texto estão disponíveis apenas para visualização.

[Guia do Android e solução de problemas](../docs/android.md) · [Compilar a partir do código-fonte](../docs/android.md#build-from-source) · [Relatar um problema](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [Contribuir ou melhorar uma tradução](../CONTRIBUTING.md)

## Projeto e atribuição

O LessWrong Reader é um projeto independente de código aberto, sem vínculo com o LessWrong ou com os provedores de IA. O código é distribuído sob a [licença Apache 2.0](../LICENSE). Ao redistribuí-lo, mantenha os avisos aplicáveis. Se publicar um *fork*, pedimos que inclua um link para o [LessWrong Reader](https://github.com/slirens/lesswrong-reader). Consulte os créditos de terceiros em [NOTICE](../NOTICE) e as [licenças das fontes](../app/src/main/assets/fonts).

[Como escolhemos os idiomas da documentação](README.md)
