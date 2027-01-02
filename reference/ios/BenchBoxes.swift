import SwiftUI

/// The system's boxes round a group of words and round a group of presses.
struct BenchBoxes: View {
    @State private var isOn = true

    var body: some View {
        GroupBox("Playback") {
            Toggle("Skip the titles", isOn: $isOn)
            Text("The titles of an episode are passed over where they are known.").font(.footnote).foregroundStyle(.secondary)
        }.frame(width: 372).at(24, 90)
        GroupBox { GroupBox("Inside") { Text("A box in a box") } } label: { Text("Outside") }.frame(width: 372).at(24, 280)
        ControlGroup { presses }.frame(width: 240).at(24, 460)
        ControlGroup { presses }.controlGroupStyle(.navigation).at(24, 540)
        ControlGroup { presses } label: { Text("Order") }.controlGroupStyle(.menu).at(24, 620)
    }

    @ViewBuilder private var presses: some View {
        Button {} label: { BenchIcon("share", 20) }
        Button {} label: { BenchIcon("heart", 20) }
        Button {} label: { BenchIcon("plus", 20) }
    }
}

/// A menu that carries a row of presses, a row of choices and a palette of colours.
struct BenchPalette: View {
    @State private var colour = 0
    @State private var size = 1

    var body: some View {
        Menu("Options") {
            ControlGroup {
                Button("Share", systemImage: "square.and.arrow.up") {}
                Button("Save", systemImage: "bookmark") {}
                Button("Love", systemImage: "heart") {}
            }
            Picker("Colour", selection: $colour) {
                ForEach(0..<4) { Image(systemName: "circle.fill").tint([Color.red, .green, .blue, .orange][$0]).tag($0) }
            }.pickerStyle(.palette)
            Picker("Size", selection: $size) {
                Text("Small").tag(0)
                Text("Large").tag(1)
            }
            Button("Delete", role: .destructive) {}
        }.buttonStyle(.bordered).at(24, 100)
    }
}

/// The system's colour well, which opens a panel of its own.
struct BenchWell: View {
    @State private var colour = Color(argb: 0xFFE8_540E)

    var body: some View {
        ColorPicker("Colour", selection: $colour).frame(width: 372).at(24, 100)
        ColorPicker("Without opacity", selection: $colour, supportsOpacity: false).frame(width: 372).at(24, 170)
        ColorPicker("Disabled", selection: $colour).disabled(true).frame(width: 372).at(24, 240)
    }
}
