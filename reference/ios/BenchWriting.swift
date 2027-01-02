import SwiftUI

/// The system's places to write in: a line, a secret one, one that grows, and a page of text.
struct BenchWriting: View {
    @State private var line = ""
    @State private var secret = "hidden"
    @State private var growing = "A note that grows with what is written in it, up to four lines and then it scrolls."
    @State private var page = "The glass bends what lies under it towards its rim, blurs it a little, parts its colours along the edge and keeps them alive.\n\nOver bright posters the labels stay legible; over dark ones the light lifts the ground."

    var body: some View {
        TextField("Name", text: $line).textFieldStyle(.roundedBorder).inter(17).frame(width: 372).at(24, 90)
        SecureField("Password", text: $secret).textFieldStyle(.roundedBorder).inter(17).frame(width: 372).at(24, 150)
        TextField("Note", text: $growing, axis: .vertical).lineLimit(1...4).textFieldStyle(.roundedBorder).inter(17).frame(width: 372).at(24, 210)
        TextField("Disabled", text: .constant("")).textFieldStyle(.roundedBorder).inter(17).disabled(true).frame(width: 372).at(24, 310)
        TextEditor(text: $page).inter(17).frame(width: 372, height: 150).at(24, 370)
    }
}
