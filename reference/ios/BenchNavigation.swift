import SwiftUI

/// The picture twice over as the page of a bar, so that a title folds over the same colours the library's does, and side by side as often
/// as the window is wide.
private struct BenchPage: View {
    @State private var width: CGFloat = 0

    var body: some View {
        ScrollView {
            if let picture = BenchBackdrop.picture(Bench.backdrop) {
                // Laid over a page that takes the window's width, which the pictures together pass.
                Color.clear.frame(maxWidth: .infinity).frame(height: 2 * picture.size.height).overlay(alignment: .topLeading) {
                    HStack(spacing: 0) {
                        ForEach(0..<max(1, Int((width / picture.size.width).rounded(.up))), id: \.self) { _ in
                            VStack(spacing: 0) { Image(uiImage: picture); Image(uiImage: picture) }
                        }
                    }
                }
                .clipped()
            }
        }
        .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { width = $0 }
        .scrollIndicators(.hidden)
        .background(.black)
    }
}

/// What a navigation bar says beside its title.
enum BenchTitle: String {
    case large = "title"
    case subtitled = "title-subtitle"
    case inline = "title-inline"
    case inlineSubtitled = "title-inline-subtitle"
    case menu = "title-menu"

    var isInline: Bool { self != .large && self != .subtitled }
    var subtitle: String { self == .subtitled || self == .inlineSubtitled ? "2,441 films" : "" }
}

/// The system's navigation bar over a page that scrolls, one page deep so that its back button stands.
struct BenchNavigation: View {
    let title: BenchTitle
    @State private var path = [0]

    var body: some View {
        NavigationStack(path: $path) {
            BenchPage().navigationTitle("Library").navigationDestination(for: Int.self) { _ in pushed }
        }
    }

    private var pushed: some View {
        BenchPage()
            .navigationTitle("Films")
            .navigationSubtitle(title.subtitle)
            .toolbarTitleDisplayMode(title.isInline ? .inline : .large)
            .toolbar { ToolbarItem(placement: .topBarTrailing) { Button {} label: { BenchIcon("more", 24) } } }
            .modifier(BenchTitleMenu(isOffered: title == .menu))
    }
}

/// The menu a title opens, where it has one.
private struct BenchTitleMenu: ViewModifier {
    let isOffered: Bool

    func body(content: Content) -> some View {
        if isOffered {
            content.toolbarTitleMenu {
                Button("Rename") {}
                Button("Duplicate") {}
                Button("Delete", role: .destructive) {}
            }
        } else {
            content
        }
    }
}

/// Where a search field stands by itself, outside a tab bar.
enum BenchSearchPlace: String {
    case underTitle = "field-title"
    case inBar = "field-bar"
    case atFoot = "field-foot"
    case scoped = "field-scopes"
    case tokens = "field-tokens"
}

/// The system's search field over a page that scrolls.
struct BenchSearchField: View {
    let place: BenchSearchPlace
    @State private var words = ""
    @State private var scope = 0
    @State private var tokens = [BenchToken(name: "Drama"), BenchToken(name: "1982")]

    var body: some View {
        NavigationStack {
            switch place {
            case .underTitle: page.searchable(text: $words, placement: .navigationBarDrawer(displayMode: .always), prompt: "Films, series, actors")
            case .inBar: page.searchable(text: $words, placement: .toolbar, prompt: "Films, series, actors")
            case .atFoot:
                page.searchable(text: $words, prompt: "Films, series, actors").toolbar {
                    ToolbarItem(placement: .bottomBar) { Button {} label: { BenchIcon("heart", 24) } }
                    ToolbarSpacer(.fixed, placement: .bottomBar)
                    DefaultToolbarItem(kind: .search, placement: .bottomBar)
                }
            case .scoped:
                page.searchable(text: $words, placement: .navigationBarDrawer(displayMode: .always), prompt: "Films, series, actors")
                    .searchScopes($scope, activation: .onSearchPresentation) {
                        Text("All").tag(0)
                        Text("Films").tag(1)
                        Text("Series").tag(2)
                    }
            case .tokens:
                page.searchable(text: $words, tokens: $tokens, placement: .navigationBarDrawer(displayMode: .always), prompt: "Films, series, actors") { Text($0.name) }
            }
        }
    }

    private var page: some View { BenchPage().navigationTitle("Films").toolbarTitleDisplayMode(.large) }
}

/// A word already chosen in a search field.
private struct BenchToken: Identifiable {
    let name: String
    var id: String { name }
}
