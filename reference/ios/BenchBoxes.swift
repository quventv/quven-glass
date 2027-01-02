import SwiftUI

/// The system's boxes round a group of words and round a group of presses.
struct BenchBoxes: View {
    @State private var isOn = true

    var body: some View {
        GroupBox {
            Toggle(isOn: $isOn) { Text("Skip the titles").inter(17) }
            Text("The titles of an episode are passed over where they are known.").inter(13).foregroundStyle(.secondary)
        } label: { Text("Playback").inter(17, 600) }.frame(width: 372).at(24, 90)
        GroupBox { GroupBox { Text("A box in a box").inter(17) } label: { Text("Inside").inter(17, 600) } } label: { Text("Outside").inter(17, 600) }.frame(width: 372).at(24, 280)
        ControlGroup { presses }.frame(width: 240).at(24, 460)
        ControlGroup { presses }.controlGroupStyle(.navigation).at(24, 540)
        ControlGroup { presses } label: { Text("Order").inter(17) }.controlGroupStyle(.menu).at(24, 620)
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
        Menu {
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
        } label: { Text("Options").inter(17) }.buttonStyle(.bordered).at(24, 100)
    }
}

/// The system's colour well, which opens a panel of its own.
struct BenchWell: View {
    @State private var colour = Color(argb: 0xFFE8_540E)

    var body: some View {
        ColorPicker(selection: $colour) { Text("Colour").inter(17) }.frame(width: 372).at(24, 100)
        ColorPicker(selection: $colour, supportsOpacity: false) { Text("Without opacity").inter(17) }.frame(width: 372).at(24, 170)
        ColorPicker(selection: $colour) { Text("Disabled").inter(17) }.disabled(true).frame(width: 372).at(24, 240)
    }
}
