import { preferences } from '@kit.ArkData';
import { webview } from '@kit.ArkWeb';
import { LESSWRONG_HOME, lessWrongUrl, parseHttps, readerLinkForPost, readerOrigin } from '../util/ReaderUrls';

const ORIGIN_KEY: string = 'reader_origin';
const ACCESS_REALM: string = 'LessWrong Reader';

@Entry
@Component
struct Index {
  @State private origin: string = '';
  @State private originInput: string = '';
  @State private editing: boolean = true;
  @State private showingSite: boolean = false;
  @State private siteUrl: string = LESSWRONG_HOME;
  @State private error: ResourceStr = '';
  @State private authPending: boolean = false;
  @State private password: string = '';
  private readerController: webview.WebviewController = new webview.WebviewController();
  private siteController: webview.WebviewController = new webview.WebviewController();
  private readerStart: string = '';
  private siteStart: string = '';
  private postAfterSetup: string = '';
  private store?: preferences.Preferences;
  private authHandler?: HttpAuthHandler;

  aboutToAppear(): void {
    const context = this.getUIContext().getHostContext();
    if (context) {
      try {
        this.store = preferences.getPreferencesSync(context, { name: 'reader' });
        const saved = this.store.getSync(ORIGIN_KEY, '');
        if (typeof saved === 'string' && readerOrigin(saved)) {
          this.origin = readerOrigin(saved);
          this.originInput = this.origin;
          this.readerStart = this.origin + '/';
          this.editing = false;
          return;
        }
      } catch (_) {
        this.error = $r('app.string.read_error');
      }
    }
    this.showSite();
    this.editing = false;
  }

  aboutToDisappear(): void {
    this.cancelAuth();
  }

  onBackPress(): boolean {
    if (this.authPending) {
      this.cancelAuth();
      this.editReader();
      return true;
    }
    if (this.editing) {
      this.cancelSettings();
      return true;
    }
    if (this.showingSite && this.origin) {
      this.closeSite();
      return true;
    }
    return false;
  }

  private connect(): void {
    const nextOrigin = readerOrigin(this.originInput);
    if (!nextOrigin) {
      this.error = $r('app.string.invalid');
      return;
    }
    this.readerController = new webview.WebviewController();
    this.cancelAuth();
    this.origin = nextOrigin;
    this.originInput = nextOrigin;
    this.readerStart = readerLinkForPost(nextOrigin, this.postAfterSetup) || nextOrigin + '/';
    this.postAfterSetup = '';
    this.closeSite();
    this.editing = false;
    this.error = '';
    const store = this.store;
    if (store) {
      try {
        store.putSync(ORIGIN_KEY, nextOrigin);
        store.flush().catch(() => {
          this.error = $r('app.string.save_error');
        });
      } catch (_) {
        this.error = $r('app.string.save_error');
      }
    }
  }

  private editReader(): void {
    this.cancelAuth();
    if (this.showingSite) {
      this.siteUrl = this.currentSiteUrl();
    }
    this.originInput = this.origin;
    this.error = '';
    this.editing = true;
  }

  private cancelSettings(): void {
    this.postAfterSetup = '';
    this.error = '';
    this.readerController = new webview.WebviewController();
    if (this.showingSite) {
      this.siteController = new webview.WebviewController();
      this.siteStart = this.siteUrl;
    }
    this.editing = false;
  }

  private showSite(value: string = LESSWRONG_HOME): void {
    const parsed = lessWrongUrl(value);
    if (!parsed) {
      return;
    }
    if (this.showingSite) {
      this.siteController.loadUrl(parsed.href);
    } else {
      this.siteController = new webview.WebviewController();
      this.siteStart = parsed.href;
      this.siteUrl = parsed.href;
      this.showingSite = true;
    }
  }

  private closeSite(): void {
    if (this.showingSite) {
      this.siteUrl = this.currentSiteUrl();
    }
    this.showingSite = false;
  }

  private currentSiteUrl(): string {
    try {
      return lessWrongUrl(this.siteController.getUrl())?.href || this.siteUrl;
    } catch (_) {
      return this.siteUrl;
    }
  }

  private openPost(): void {
    const current = this.currentSiteUrl();
    const link = readerLinkForPost(this.origin, current);
    if (!link) {
      this.error = $r('app.string.need_post');
      return;
    }
    if (!this.origin) {
      this.postAfterSetup = current;
      this.editReader();
      return;
    }
    this.error = '';
    this.closeSite();
    this.readerController.loadUrl(link);
  }

  private handleAuth(event: OnHttpAuthRequestEvent): boolean {
    const selected = parseHttps(this.origin);
    if (!selected || event.realm !== ACCESS_REALM ||
      (event.host !== selected.hostname && event.host !== selected.host)) {
      event.handler.cancel();
      return true;
    }
    this.cancelAuth();
    this.closeSite();
    this.authHandler = event.handler;
    this.authPending = true;
    return true;
  }

  private cancelAuth(): void {
    const handler = this.authHandler;
    this.authHandler = undefined;
    this.authPending = false;
    this.password = '';
    handler?.cancel();
  }

  private signIn(): void {
    const handler = this.authHandler;
    const entered = this.password;
    if (!handler || !entered) {
      return;
    }
    this.authHandler = undefined;
    this.authPending = false;
    this.password = '';
    handler.confirm('reader', entered);
  }

  @Builder
  private action(label: ResourceStr, run: () => void) {
    Button(label)
      .height(48)
      .padding({ left: 14, right: 14 })
      .fontColor($r('app.color.button_text'))
      .backgroundColor($r('app.color.button_bg'))
      .onClick(run)
  }

  @Builder
  private settings() {
    Scroll() {
      Column({ space: 16 }) {
        Text('LessWrong Reader')
          .fontSize(28)
          .fontWeight(FontWeight.Bold)
          .fontColor($r('app.color.text_primary'))
        Text($r('app.string.intro'))
          .fontSize(16)
          .fontColor($r('app.color.text_secondary'))
        TextInput({ text: this.originInput, placeholder: 'https://reader.example.com' })
          .type(InputType.URL)
          .accessibilityText($r('app.string.origin'))
          .height(52)
          .maxLength(2048)
          .onChange((value) => { this.originInput = value; this.error = ''; })
          .onSubmit(() => this.connect())
        if (this.error) {
          Text(this.error)
            .fontColor($r('app.color.text_error'))
        }
        this.action($r('app.string.connect'), () => this.connect())
        this.action($r('app.string.cancel_button'), () => this.cancelSettings())
      }
      .alignItems(HorizontalAlign.Start)
      .constraintSize({ maxWidth: 520 })
      .width('100%')
      .padding(24)
    }
    .layoutWeight(1)
    .width('100%')
  }

  @Builder
  private signInForm() {
    Scroll() {
      Column({ space: 16 }) {
        Text($r('app.string.sign_in'))
          .fontSize(24)
          .fontWeight(FontWeight.Bold)
          .fontColor($r('app.color.text_primary'))
        Text(this.origin)
          .fontSize(15)
          .fontColor($r('app.color.text_secondary'))
        TextInput({ text: this.password, placeholder: $r('app.string.password') })
          .type(InputType.Password)
          .enableAutoFill(false)
          .accessibilityText($r('app.string.password'))
          .height(52)
          .onChange((value) => { this.password = value; })
          .onSubmit(() => this.signIn())
        this.action($r('app.string.go_on'), () => this.signIn())
        this.action($r('app.string.cancel_button'), () => this.editReader())
      }
      .alignItems(HorizontalAlign.Start)
      .constraintSize({ maxWidth: 520 })
      .width('100%')
      .padding(24)
    }
    .align(Alignment.Top)
    .width('100%')
    .height('100%')
    .backgroundColor($r('app.color.surface'))
  }

  @Builder
  private readerWeb() {
    Web({ src: this.readerStart, controller: this.readerController })
      .width('100%')
      .height('100%')
      .javaScriptAccess(true)
      .domStorageAccess(true)
      .fileAccess(false)
      .mixedMode(MixedMode.None)
      .multiWindowAccess(true)
      .onLoadIntercept((event) => {
        if (!event || !event.data.isMainFrame()) {
          return false;
        }
        const target = event.data.getRequestUrl();
        if (parseHttps(target)?.origin === this.origin) {
          return false;
        }
        if (lessWrongUrl(target)) {
          this.showSite(target);
        }
        return true;
      })
      .onWindowNew((event) => {
        event?.handler.setWebController(null);
        if (event?.isUserTrigger) {
          this.showSite(event.targetUrl);
        }
      })
      .onHttpAuthRequest((event) => event ? this.handleAuth(event) : false)
      .onErrorReceive((event) => {
        if (event?.request.isMainFrame()) {
          this.error = $r('app.string.network_error');
        }
      })
  }

  @Builder
  private siteWeb() {
    Web({ src: this.siteStart, controller: this.siteController })
      .width('100%')
      .height('100%')
      .javaScriptAccess(true)
      .domStorageAccess(true)
      .fileAccess(false)
      .mixedMode(MixedMode.None)
      .multiWindowAccess(true)
      .onLoadIntercept((event) => {
        return event?.data.isMainFrame() === true && !lessWrongUrl(event.data.getRequestUrl());
      })
      .onWindowNew((event) => {
        event?.handler.setWebController(null);
        if (event?.isUserTrigger) {
          this.showSite(event.targetUrl);
        }
      })
      .onPageEnd((event) => {
        if (event && lessWrongUrl(event.url)) {
          this.siteUrl = event.url;
          this.error = '';
        }
      })
  }

  build() {
    Column() {
      if (this.editing) {
        this.settings()
      } else {
        Row({ space: 8 }) {
          if (this.showingSite) {
            if (this.origin) {
              this.action($r('app.string.back'), () => this.closeSite())
            } else {
              this.action($r('app.string.settings'), () => this.editReader())
            }
            this.action($r('app.string.open_post'), () => this.openPost())
          } else if (!this.authPending) {
            this.action('LessWrong', () => this.showSite(this.siteUrl))
            this.action($r('app.string.settings'), () => this.editReader())
          }
        }
        .width('100%')
        .padding({ top: 6, bottom: 6, left: 12, right: 12 })
        if (this.error && !this.authPending) {
          Text(this.error)
            .fontColor($r('app.color.text_error'))
            .padding({ left: 12, bottom: 6 })
        }
        Stack() {
          if (this.origin) {
            Stack() {
              this.readerWeb()
            }
            .width('100%')
            .height('100%')
            .visibility(this.authPending || this.showingSite ? Visibility.Hidden : Visibility.Visible)
          }
          if (this.showingSite) {
            this.siteWeb()
          }
          if (this.authPending) {
            this.signInForm()
          }
        }
        .width('100%')
        .layoutWeight(1)
      }
    }
    .width('100%')
    .height('100%')
    .backgroundColor($r('app.color.surface'))
  }
}
