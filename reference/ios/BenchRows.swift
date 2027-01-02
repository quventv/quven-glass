import SwiftUI
import UIKit

/// The system's forms of a list.
enum BenchListForm: String {
    case plain = "rows-plain"
    case inset = "rows-inset"
    case sidebar = "rows-sidebar"
    case form = "rows-form"
}

/// Rows of every kind in one of the system's lists, with the headers, the footers and the hairlines it draws.
struct BenchRows: View {
    let form: BenchListForm
    @State private var isOn = true
    @State private var chosen = 1

    var body: some View {
        NavigationStack {
            listed.navigationTitle("Films").toolbarTitleDisplayMode(.inline).navigationDestination(for: Int.self) { Text("Page \($0)") }
        }
    }

    @ViewBuilder private var listed: some View {
        switch form {
        case .plain: List { rows }.listStyle(.plain)
        case .inset: List { rows }.listStyle(.insetGrouped)
        case .sidebar: List { rows }.listStyle(.sidebar)
        case .form: Form { rows }
        }
    }

    @ViewBuilder private var rows: some View {
        Section {
            Text("One line")
            VStack(alignment: .leading) {
                Text("Two lines")
                Text("The second, quieter").inter(15).foregroundStyle(.secondary)
            }
            Label { Text("With a glyph").inter(17) } icon: { BenchIcon("heart", 24) }
            NavigationLink("Opens a page", value: 1)
            LabeledContent { Text("Value") } label: { Text("Labelled").inter(17) }
            NavigationLink(value: 2) { LabeledContent { Text("Value") } label: { Text("Labelled, opens").inter(17) } }
        } header: { Text("Header") } footer: { Text("A footer tells what the rows above it do, over as many lines as it needs.") }
        Section("Choices") {
            Toggle(isOn: $isOn) { Text("Switch").inter(17) }
            Picker("Inline", selection: $chosen) { ForEach(0..<3) { Text("Choice \($0 + 1)").tag($0) } }.pickerStyle(.inline).labelsHidden()
            Button("Press") {}
            Button("Delete", role: .destructive) {}
        }
        Section("More") { ForEach(0..<12) { Text("Row \($0 + 1)") } }
    }
}

/// Rows that are deleted, moved and chosen once editing begins.
struct BenchEditing: View {
    /// Whether rows are chosen by their circles instead of deleted.
    let chooses: Bool
    @State private var rows = Array(1...14)
    @State private var chosen: Set<Int> = []

    var body: some View {
        NavigationStack {
            Group {
                if chooses {
                    List(selection: $chosen) { ForEach(rows, id: \.self) { Text("Row \($0)") }.onMove(perform: move) }
                } else {
                    List { ForEach(rows, id: \.self) { Text("Row \($0)") }.onDelete { rows.remove(atOffsets: $0) }.onMove(perform: move) }
                }
            }
            .listStyle(.insetGrouped)
            .navigationTitle("Films")
            .toolbarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .topBarTrailing) { EditButton().inter(17, 500) } }
        }
    }

    private func move(_ from: IndexSet, _ to: Int) { rows.move(fromOffsets: from, toOffset: to) }
}

/// The add and the delete signs of an edited list, which the system offers to a collection of its own cells alone.
struct BenchSigns: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UICollectionViewController { Signs() }

    func updateUIViewController(_ controller: UICollectionViewController, context: Context) {}

    private final class Signs: UICollectionViewController {
        private var source: UICollectionViewDiffableDataSource<Int, Int>?

        init() { super.init(collectionViewLayout: UICollectionViewCompositionalLayout.list(using: .init(appearance: .insetGrouped))) }

        @available(*, unavailable) required init?(coder: NSCoder) { nil }

        override func viewDidLoad() {
            super.viewDidLoad()
            let cell = UICollectionView.CellRegistration<UICollectionViewListCell, Int> { cell, _, row in
                var words = UIListContentConfiguration.cell()
                words.text = row < 2 ? "Add a row" : "Row \(row)"
                cell.contentConfiguration = words
                cell.accessories = row < 2 ? [.insert(displayed: .always)] : [.delete(displayed: .always), .reorder(displayed: .always), .detail(displayed: .always)]
            }
            let source = UICollectionViewDiffableDataSource<Int, Int>(collectionView: collectionView) { $0.dequeueConfiguredReusableCell(using: cell, for: $1, item: $2) }
            source.reorderingHandlers.canReorderItem = { $0 >= 2 }
            var rows = NSDiffableDataSourceSnapshot<Int, Int>()
            rows.appendSections([0])
            rows.appendItems(Array(0..<9))
            source.apply(rows, animatingDifferences: false)
            self.source = source
            isEditing = true
        }
    }
}

/// A list long enough for the letters along its side.
struct BenchIndex: View {
    private static let letters = (65...90).map { String(UnicodeScalar($0)) }

    var body: some View {
        List(Self.letters, id: \.self) { letter in
            Section(letter) { ForEach(1..<4) { Text("\(letter) \($0)") } }.sectionIndexLabel(letter)
        }
        .listStyle(.plain)
        .listSectionIndexVisibility(.visible)
    }
}

/// The system's buttons without glass: each style at rest, tinted, disabled and deleting, then its sizes and shapes.
struct BenchPlainButtons: View {
    @State private var isOn = true
    @State private var isOff = false

    var body: some View {
        styled(.bordered).at(24, 90)
        styled(.borderedProminent).at(24, 200)
        styled(.borderless).at(24, 310)
        styled(.plain).at(24, 420)
        HStack(spacing: 12) {
            sized(.mini)
            sized(.small)
            sized(.regular)
            sized(.large)
        }.at(24, 530)
        HStack(spacing: 12) {
            Button("Capsule") {}.buttonBorderShape(.capsule)
            Button("Rounded") {}.buttonBorderShape(.roundedRectangle)
            Button {} label: { BenchIcon("heart", 20) }.buttonBorderShape(.circle)
        }.buttonStyle(.bordered).at(24, 610)
        HStack(spacing: 12) {
            Toggle("On", isOn: $isOn)
            Toggle("Off", isOn: $isOff)
            PasteButton(payloadType: String.self) { _ in }
        }.toggleStyle(.button).at(24, 690)
        HStack(spacing: 12) {
            Button(role: .close) {}
            Button(role: .confirm) {}
            Button(role: .cancel) {} label: { Text("Cancel") }
        }.buttonStyle(.bordered).at(24, 770)
    }

    private func styled(_ style: some PrimitiveButtonStyle) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 12) {
                Button("Press") {}
                Button("Disabled") {}.disabled(true)
                Button("Delete", role: .destructive) {}
            }
            HStack(spacing: 12) {
                Button("Tinted") {}
                Button("Disabled") {}.disabled(true)
            }.tint(.green)
        }.buttonStyle(style)
    }

    private func sized(_ size: ControlSize) -> some View { Button("Size") {}.buttonStyle(.bordered).controlSize(size) }
}
