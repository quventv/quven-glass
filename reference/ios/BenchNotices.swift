import SwiftUI
import TipKit

/// The system's page with nothing to show, and the two presses it may offer.
struct BenchVacant: View {
    var body: some View {
        ContentUnavailableView {
            Label { Text("No films") } icon: { BenchIcon("play", 52) }
        } description: {
            Text("The films of this library appear here once they have been read.")
        } actions: {
            Button("Add a folder") {}.buttonStyle(.borderedProminent)
            Button("Read again") {}
        }
    }
}

/// The advice the bench gives.
private struct BenchAdvice: Tip {
    var title: Text { Text("Save a film for later") }
    var message: Text? { Text("It waits for you in the list, on every device.") }
    var image: Image? { Image(systemName: "bookmark") }
    var actions: [Action] { [Action(id: "more", title: "Learn more")] }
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
                    Button("Save") {}.buttonStyle(.bordered).popoverTip(BenchAdvice()).at(160, 300)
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
