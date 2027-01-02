import SwiftUI
import TipKit

/// The system's page with nothing to show, and the two presses it may offer.
struct BenchVacant: View {
    var body: some View {
        ContentUnavailableView {
            Label { Text("No films").inter(22, 700) } icon: { BenchIcon("play", 52) }
        } description: {
            Text("The films of this library appear here once they have been read.").inter(15)
        } actions: {
            Button {} label: { Text("Add a folder").inter(15) }.buttonStyle(.borderedProminent)
            Button {} label: { Text("Read again").inter(15) }
        }
    }
}

/// The system's page for a search that found nothing, in the words the system gives it.
struct BenchVacantSearch: View {
    var body: some View {
        ContentUnavailableView {
            Label { Text("No Results for “Dune”").inter(22, 700) } icon: { Image(systemName: "magnifyingglass") }
        } description: {
            Text("Check the spelling or try a new search.").inter(15)
        }
    }
}

/// The advice the bench gives.
private struct BenchAdvice: Tip {
    var title: Text { Text("Save a film for later").font(.inter(17, 600)) }
    var message: Text? { Text("It waits for you in the list, on every device.").font(.inter(15)) }
    var image: Image? { Image(systemName: "bookmark") }
    var actions: [Action] { [Action(id: "more") { Text("Learn more").font(.inter(17, 600)) }] }
}

/// The system's advice, in the page or beside the press it speaks of.
struct BenchTip: View {
    let isPopover: Bool
    @State private var isReady = false

    var body: some View {
        // A group with nothing in it yet would never begin its task.
        ZStack(alignment: .topLeading) {
            if isReady {
                if isPopover {
                    Button {} label: { Text("Save").inter(17) }.buttonStyle(.bordered).popoverTip(BenchAdvice()).at(160, 300)
                } else {
                    TipView(BenchAdvice()).frame(width: 372).at(24, 100)
                    TipView(BenchAdvice(), arrowEdge: .top).frame(width: 372).at(24, 330)
                }
            }
        }
        .task {
            // An advice dismissed once is never given again, so the bench asks for it whatever was answered before.
            Tips.showAllTipsForTesting()
            try? Tips.configure([.displayFrequency(.immediate)])
            isReady = true
        }
    }
}
