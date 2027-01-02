import SwiftUI

/// What the system puts beside a page: a panel of details, a sidebar its tabs turn into, or a picture that goes on under a sidebar.
enum BenchBeside: String {
    case inspector
    case tabsAside = "tabs-aside"
    case carried = "sidebar-carried"
}

/// A page with one of the system's panels beside it.
struct BenchAside: View {
    let form: BenchBeside
    @State private var isShown = true
    @State private var tab = 0
    @State private var columns = NavigationSplitViewVisibility.all

    var body: some View {
        switch form {
        case .inspector:
            NavigationStack {
                BenchBackdrop().navigationTitle("Films").toolbarTitleDisplayMode(.inline)
                    .toolbar { ToolbarItem(placement: .topBarTrailing) { Button { isShown.toggle() } label: { BenchIcon("info", 24) } } }
            }
            .inspector(isPresented: $isShown) {
                Form { details }.inspectorColumnWidth(min: 200, ideal: 300, max: 400).presentationDetents([.medium, .large])
            }
        case .tabsAside:
            TabView(selection: $tab) {
                benchTab("Home", "home", 0)
                benchTab("Films", "play", 1)
                TabSection("Lists") {
                    benchTab("Saved", "heart", 2)
                    benchTab("Later", "bookmark", 3)
                }
            }
            .tabViewStyle(.sidebarAdaptable)
        case .carried:
            NavigationSplitView(columnVisibility: $columns) {
                List(0..<8) { Text("Row \($0 + 1)") }.navigationTitle("Library")
            } detail: {
                ScrollView {
                    if let picture = BenchBackdrop.picture(Bench.backdrop) { Image(uiImage: picture).resizable().scaledToFill().frame(height: 420).clipped().backgroundExtensionEffect() }
                }
                .ignoresSafeArea(edges: .top)
            }
        }
    }

    @ViewBuilder private var details: some View {
        Section("File") {
            LabeledContent { Text("4.2 GB") } label: { Text("Size").inter(17) }
            LabeledContent { Text("1 h 48 min") } label: { Text("Length").inter(17) }
        }
        Section("Notes") { Toggle(isOn: $isShown) { Text("Seen").inter(17) } }
    }
}

/// A film of the table, and a shelf of the outline.
private struct BenchRecord: Identifiable {
    let name: String
    let year: Int
    let length: Int
    var inside: [BenchRecord]?
    var id: String { name }

    static let films = [
        BenchRecord(name: "Dune", year: 2021, length: 155), BenchRecord(name: "Alien", year: 1979, length: 117), BenchRecord(name: "Heat", year: 1995, length: 170),
        BenchRecord(name: "Stalker", year: 1979, length: 162), BenchRecord(name: "Ran", year: 1985, length: 162),
    ]
    static let shelves = [
        BenchRecord(name: "Science fiction", year: 0, length: 0, inside: [films[0], films[1]]), BenchRecord(name: "Others", year: 0, length: 0, inside: [films[2], films[4]]),
    ]
}

/// The system's table of several columns, which sorts by the one pressed and chooses the row pressed.
struct BenchTable: View {
    @State private var films = BenchRecord.films
    @State private var order = [KeyPathComparator(\BenchRecord.name)]
    @State private var chosen: String?

    var body: some View {
        Table(films, selection: $chosen, sortOrder: $order) {
            TableColumn("Title", value: \.name)
            TableColumn("Year", value: \.year) { Text(verbatim: "\($0.year)") }
            TableColumn("Length", value: \.length) { Text("\($0.length) min") }
        }
        .onChange(of: order) { films.sort(using: order) }
    }
}

/// The system's outline, whose shelves open in place.
struct BenchOutline: View {
    var body: some View { List(BenchRecord.shelves, children: \.inside) { Text($0.name) }.listStyle(.insetGrouped) }
}

/// The system's pages side by side with the dots that count them.
struct BenchPages: View {
    @State private var page = 0

    var body: some View {
        TabView(selection: $page) {
            ForEach(0..<4) { index in
                ZStack { [Color.indigo, .teal, .orange, .pink][index]; Text("Page \(index + 1)").inter(34) }.tag(index)
            }
        }
        .tabViewStyle(.page)
        .indexViewStyle(.page(backgroundDisplayMode: .always))
        .ignoresSafeArea()
    }
}
