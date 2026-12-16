import SwiftUI
import WebKit

struct ReaderArticle: Decodable {
    let title: String
    let author: String
    let blocks: [ReaderBlock]
}

struct ReaderBlock: Decodable, Identifiable {
    enum Kind: String, Decodable { case paragraph, heading, code }

    let id: Int
    let kind: Kind
    let text: String
}

enum ReaderFailure: LocalizedError {
    case notArticle, pageChanged, incomplete, credentials, quota, network, keychain, keyFormat

    var errorDescription: String? {
        switch self {
        case .notArticle: return String(localized: "Could not open this post in the reader. Check the link or visit LessWrong.")
        case .pageChanged: return String(localized: "The page changed. Translate the current post again.")
        case .incomplete: return String(localized: "Could not translate. Check the API key, model and network.")
        case .credentials: return String(localized: "Could not translate. Check the API key, model and network.")
        case .quota: return String(localized: "Rate limit or quota reached. Check usage before retrying.")
        case .network: return String(localized: "Request failed. Check the connection and try again.")
        case .keychain: return String(localized: "Keychain is unavailable.")
        case .keyFormat: return String(localized: "Check the key and model and try again.")
        }
    }
}

struct BrowserView: UIViewRepresentable {
    let webView: WKWebView

    func makeUIView(context: Context) -> WKWebView { webView }
    func updateUIView(_ view: WKWebView, context: Context) {}
}

@MainActor
final class ReaderBrowser: NSObject, ObservableObject, WKNavigationDelegate, WKUIDelegate {
    static let home = URL(string: "https://www.lesswrong.com/")!
    private static let hosts: Set<String> = ["lesswrong.com", "www.lesswrong.com"]
    @Published private(set) var currentURL: URL? = ReaderBrowser.home
    @Published private(set) var canGoBack = false
    @Published private(set) var loading = true
    @Published var failure: String?
    let webView: WKWebView
    private var observations: [NSKeyValueObservation] = []

    override init() {
        let configuration = WKWebViewConfiguration()
        configuration.websiteDataStore = .nonPersistent()
        configuration.preferences.javaScriptCanOpenWindowsAutomatically = false
        webView = WKWebView(frame: .zero, configuration: configuration)
        super.init()
        webView.navigationDelegate = self
        webView.uiDelegate = self
        webView.allowsBackForwardNavigationGestures = true
        observations = [
            webView.observe(\.url, options: [.new]) { [weak self] _, _ in
                Task { @MainActor [weak self] in self?.updateNavigation() }
            },
            webView.observe(\.canGoBack, options: [.new]) { [weak self] _, _ in
                Task { @MainActor [weak self] in self?.updateNavigation() }
            },
            webView.observe(\.isLoading, options: [.new]) { [weak self] _, _ in
                Task { @MainActor [weak self] in self?.updateNavigation() }
            }
        ]
        open(Self.home)
    }

    var canTranslate: Bool {
        guard let url = currentURL, Self.isSiteURL(url) else { return false }
        let path = url.pathComponents
        return path.count >= 3 && path[1] == "posts" && path[2].range(of: "^[A-Za-z0-9]{12,40}$", options: .regularExpression) != nil
    }

    static func isSiteURL(_ url: URL) -> Bool {
        url.scheme?.lowercased() == "https" && hosts.contains(url.host?.lowercased() ?? "") &&
            url.port == nil && url.user == nil && url.password == nil
    }

    func open(_ url: URL) {
        guard Self.isSiteURL(url) else { return }
        webView.load(URLRequest(url: url))
    }

    func goBack() { webView.goBack() }

    func extractArticle() async throws -> ReaderArticle {
        guard canTranslate, !webView.isLoading, let url = webView.url, Self.isSiteURL(url),
              let script = Bundle.main.url(forResource: "extract-article", withExtension: "js"),
              let source = try? String(contentsOf: script, encoding: .utf8) else {
            throw ReaderFailure.notArticle
        }
        let text = try await webView.callAsyncJavaScript("return (\(source))()", arguments: [:], in: nil, contentWorld: .defaultClient)
        guard webView.url == url else { throw ReaderFailure.pageChanged }
        guard let text = text as? String, let data = text.data(using: .utf8),
              let article = try? JSONDecoder().decode(ReaderArticle.self, from: data),
              !article.title.isEmpty, !article.blocks.isEmpty else { throw ReaderFailure.notArticle }
        return article
    }

    func webView(_ webView: WKWebView, decidePolicyFor action: WKNavigationAction,
                 decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
        if action.targetFrame?.isMainFrame == false {
            decisionHandler(.allow)
            return
        }
        guard let url = action.request.url, Self.isSiteURL(url) else {
            decisionHandler(.cancel)
            if action.navigationType == .linkActivated { failure = String(localized: "Hold an external link to copy it.") }
            return
        }
        if action.targetFrame == nil {
            decisionHandler(.cancel)
            open(url)
        } else {
            decisionHandler(.allow)
        }
    }

    func webView(_ webView: WKWebView, decidePolicyFor reply: WKNavigationResponse,
                 decisionHandler: @escaping (WKNavigationResponsePolicy) -> Void) {
        if reply.isForMainFrame, let url = reply.response.url, !Self.isSiteURL(url) {
            decisionHandler(.cancel)
        } else {
            decisionHandler(reply.canShowMIMEType ? .allow : .cancel)
        }
    }

    func webView(_ webView: WKWebView, didFinish navigation: WKNavigation!) { updateNavigation() }

    func webView(_ webView: WKWebView, didFail navigation: WKNavigation!, withError error: Error) {
        reportFailure(error)
    }

    func webView(_ webView: WKWebView, didFailProvisionalNavigation navigation: WKNavigation!, withError error: Error) {
        reportFailure(error)
    }

    private func updateNavigation() {
        if let url = webView.url, Self.isSiteURL(url) { currentURL = url }
        canGoBack = webView.canGoBack
        loading = webView.isLoading
    }

    private func reportFailure(_ error: Error) {
        updateNavigation()
        if (error as? URLError)?.code != .cancelled { failure = String(localized: "Could not open this post in the reader. Check the link or visit LessWrong.") }
    }
}
