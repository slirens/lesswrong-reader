import SwiftUI
import WebKit

@main
struct ReaderApp: App {
    var body: some Scene {
        WindowGroup { ReaderView() }
    }
}

private enum ReadingMode: String, CaseIterable, Identifiable {
    case original = "Original"
    case translated = "Translation"
    case parallel = "Bilingual"

    var id: Self { self }
}

struct ReaderView: View {
    @StateObject private var browser = ReaderBrowser()
    @AppStorage("reader.language") private var language: TranslationLanguage = .system
    @AppStorage("reader.model") private var model: TranslationModel = .luna
    @FocusState private var addressFocused: Bool
    @State private var address = ReaderBrowser.home.absoluteString
    @State private var article: ReaderArticle?
    @State private var translations: [Int: String] = [:]
    @State private var mode = ReadingMode.translated
    @State private var translating = false
    @State private var error: String?
    @State private var translationTask: Task<Void, Never>?
    @State private var showSettings = false
    @State private var resumeAfterSettings = false

    var body: some View {
        VStack(spacing: 0) {
            toolbar
            Divider()
            ZStack {
                BrowserView(webView: browser.webView)
                    .opacity(article == nil ? 1 : 0)
                    .accessibilityHidden(article != nil)
                if let article {
                    readingView(article)
                }
            }
        }
        .onChange(of: browser.currentURL) { url in
            if !addressFocused, let url { address = url.absoluteString }
        }
        .onChange(of: language.resolved) { _ in resetTranslation() }
        .onChange(of: model) { _ in resetTranslation() }
        .sheet(isPresented: $showSettings, onDismiss: finishSettings) {
            TranslationSettings(language: $language, model: $model)
        }
        .alert("LessWrong Reader", isPresented: Binding(
            get: { error != nil || browser.failure != nil },
            set: { if !$0 { error = nil; browser.failure = nil } }
        )) {
            Button("OK", role: .cancel) { error = nil; browser.failure = nil }
        } message: {
            Text(error ?? browser.failure ?? "")
        }
    }

    private var toolbar: some View {
        HStack(spacing: 8) {
            Button {
                if article != nil { exitReading() } else { browser.goBack() }
            } label: {
                Image(systemName: "chevron.backward").frame(minWidth: 36, minHeight: 44)
            }
            .disabled(article == nil && !browser.canGoBack)
            .accessibilityLabel("Back")
            TextField("Post URL", text: $address)
                .focused($addressFocused)
                .keyboardType(.URL)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .submitLabel(.go)
                .onSubmit(openAddress)
                .padding(.horizontal, 10)
                .frame(minHeight: 44)
                .background(.quaternary, in: RoundedRectangle(cornerRadius: 8))
            if article != nil {
                Button("Exit", action: exitReading)
                    .frame(minHeight: 44)
                    .accessibilityLabel("Exit reader")
            } else {
                Button("Translate", action: beginReading)
                    .buttonStyle(.borderedProminent)
                    .tint(.red)
                    .disabled(browser.loading || translating)
                    .frame(minHeight: 44)
            }
            Menu {
                Button("Home", systemImage: "house") {
                    exitReading()
                    browser.open(ReaderBrowser.home)
                }
                Button("Translation settings", systemImage: "slider.horizontal.3") {
                    stopTranslation()
                    showSettings = true
                }
                if article == nil, browser.canTranslate {
                    Button("Read original", systemImage: "book") { beginReading(translate: false) }
                }
                if article == nil, let url = browser.currentURL {
                    ShareLink(item: url) { Label("Share page", systemImage: "square.and.arrow.up") }
                }
            } label: {
                Image(systemName: "ellipsis").frame(minWidth: 36, minHeight: 44)
            }
            .accessibilityLabel("Tools")
        }
        .padding(.horizontal, 10)
        .padding(.vertical, 4)
    }

    private func readingView(_ article: ReaderArticle) -> some View {
        VStack(spacing: 0) {
            HStack {
                Picker("Reading mode", selection: $mode) {
                    ForEach(ReadingMode.allCases) { Text(LocalizedStringKey($0.rawValue)).tag($0) }
                }
                .pickerStyle(.segmented)
                .frame(maxWidth: 320)
                Spacer()
                if translating {
                    ProgressView().accessibilityLabel("Translating…")
                    Button("Pause") { stopTranslation() }
                } else if translations[0] == nil || article.blocks.contains(where: { $0.kind != .code && translations[$0.id] == nil }) {
                    Button(translations.isEmpty ? String(localized: "Translate") : String(localized: "Resume")) { startTranslation(article) }
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 8)
            Divider()
            ScrollViewReader { proxy in
                ScrollView {
                    LazyVStack(alignment: .leading, spacing: 18) {
                        titleView(article)
                        let headings = article.blocks.filter { $0.kind == .heading }
                        if !headings.isEmpty {
                            Menu("Contents") {
                                ForEach(headings) { block in
                                    Button(translations[block.id] ?? block.text) {
                                        withAnimation { proxy.scrollTo(block.id, anchor: .top) }
                                    }
                                }
                            }
                        }
                        ForEach(article.blocks) { block in
                            blockView(block).id(block.id)
                        }
                    }
                    .padding(.horizontal, 20)
                    .padding(.vertical, 24)
                    .frame(maxWidth: 860)
                    .frame(maxWidth: .infinity)
                }
            }
        }
        .background(Color(uiColor: .systemBackground))
    }

    private func titleView(_ article: ReaderArticle) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(mode == .translated ? (translations[0] ?? article.title) : article.title)
                .font(.system(.largeTitle, design: .serif, weight: .bold))
                .accessibilityAddTraits(.isHeader)
                .textSelection(.enabled)
            if mode == .parallel, let translation = translations[0] {
                Text(translation).font(.title3).foregroundStyle(.secondary)
            }
            if !article.author.isEmpty {
                Text(article.author).foregroundStyle(.secondary)
            }
        }
    }

    private func blockView(_ block: ReaderBlock) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(mode == .translated ? (translations[block.id] ?? block.text) : block.text)
                .font(block.kind == .heading ? .title3.bold() : block.kind == .code ? .body.monospaced() : .body)
                .accessibilityAddTraits(block.kind == .heading ? .isHeader : [])
            if mode == .parallel, let translation = translations[block.id] {
                Text(translation).foregroundStyle(.secondary)
            }
        }
        .textSelection(.enabled)
    }

    private func openAddress() {
        guard let url = URL(string: address.trimmingCharacters(in: .whitespacesAndNewlines)),
              ReaderBrowser.isSiteURL(url) else {
            error = String(localized: "Enter a public LessWrong post URL starting with https://.")
            return
        }
        addressFocused = false
        exitReading()
        browser.open(url)
    }

    private func beginReading() {
        beginReading(translate: true)
    }

    private func beginReading(translate: Bool) {
        guard browser.canTranslate else {
            error = String(localized: "Open a LessWrong post first.")
            return
        }
        guard translationTask == nil else { return }
        translating = true
        translationTask = Task {
            defer {
                if !Task.isCancelled { translationTask = nil; translating = false }
            }
            do {
                let extracted = try await browser.extractArticle()
                try Task.checkCancellation()
                mode = translate ? .translated : .original
                article = extracted
                translations = [:]
                if translate { try await translateArticle(extracted) }
            } catch is CancellationError {
                return
            } catch {
                if !Task.isCancelled { self.error = error.localizedDescription }
            }
        }
    }

    private func startTranslation(_ article: ReaderArticle) {
        guard translationTask == nil else { return }
        translating = true
        if mode == .original { mode = .translated }
        translationTask = Task {
            defer {
                if !Task.isCancelled { translationTask = nil; translating = false }
            }
            do {
                try await translateArticle(article)
            } catch is CancellationError {
                return
            } catch {
                if !Task.isCancelled { self.error = error.localizedDescription }
            }
        }
    }

    private func translateArticle(_ article: ReaderArticle) async throws {
        guard let key = try TranslationKey.load() else {
            resumeAfterSettings = true
            showSettings = true
            return
        }
        let api = TranslationAPI(key: key, model: model, language: language.resolved)
        let title = ReaderBlock(id: 0, kind: .heading, text: article.title)
        let pending = ([title] + article.blocks).filter { $0.kind != .code && translations[$0.id] == nil }
        var next = 0
        while next < pending.count {
            try Task.checkCancellation()
            var batch: [ReaderBlock] = []
            var byteCount = 0
            let blockLimit = next == 0 && translations.isEmpty ? 2 : 6
            while next < pending.count, batch.count < blockLimit {
                let block = pending[next]
                if !batch.isEmpty && byteCount + block.text.utf8.count > 8_000 { break }
                batch.append(block)
                byteCount += block.text.utf8.count
                next += 1
            }
            let translated = try await api.translate(batch)
            try Task.checkCancellation()
            translations.merge(translated) { _, new in new }
        }
    }

    private func stopTranslation() {
        translationTask?.cancel()
        translationTask = nil
        translating = false
    }

    private func exitReading() {
        resetTranslation()
        article = nil
        resumeAfterSettings = false
    }

    private func resetTranslation() {
        stopTranslation()
        translations = [:]
    }

    private func finishSettings() {
        guard resumeAfterSettings else { return }
        resumeAfterSettings = false
        if let article, (try? TranslationKey.load()) != nil { startTranslation(article) }
    }
}

private struct TranslationSettings: View {
    @Environment(\.dismiss) private var dismiss
    @Binding var language: TranslationLanguage
    @Binding var model: TranslationModel
    @State private var hasKey = false
    @State private var apiKey = ""
    @State private var error: String?

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    SecureField(hasKey ? String(localized: "New API key") : String(localized: "API key"), text: $apiKey)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                    Button("Save key") {
                        updateKey { try TranslationKey.save(apiKey.trimmingCharacters(in: .whitespacesAndNewlines)) }
                    }
                    .disabled(apiKey.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                    if hasKey {
                        Button("Remove saved key", role: .destructive) { updateKey(TranslationKey.remove) }
                    }
                    if let error { Text(error).foregroundStyle(.red) }
                } header: {
                    Text("OpenAI API")
                } footer: {
                    Text("Your key is stored in Keychain. Translation sends text to api.openai.com and uses your API quota.")
                }
                Section("Preferences") {
                    Picker("Target language", selection: $language) {
                        ForEach(TranslationLanguage.allCases) { Text($0.label).tag($0) }
                    }
                    Picker("Model", selection: $model) {
                        ForEach(TranslationModel.allCases) { Text($0.label).tag($0) }
                    }
                }
            }
            .navigationTitle("Translation settings")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { Button("Done") { dismiss() } }
        }
        .task {
            do { hasKey = try TranslationKey.load() != nil } catch { self.error = error.localizedDescription }
        }
    }

    private func updateKey(_ operation: () throws -> Void) {
        do {
            try operation()
            apiKey = ""
            hasKey = try TranslationKey.load() != nil
            error = nil
        } catch { self.error = error.localizedDescription }
    }
}
