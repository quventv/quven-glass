import SwiftUI

/// The system's progress in its two shapes, with a known end and without one, and with the words it carries.
struct BenchProgress: View {
    var body: some View {
        ProgressView(value: 0.4).frame(width: 372).at(24, 100)
        ProgressView(value: 0.4) { Text("Copying films").inter(17) } currentValueLabel: { Text("40 of 100").font(.inter(12).monospacedDigit()) }.frame(width: 372).at(24, 140)
        ProgressView { Text("Waiting").inter(17) }.progressViewStyle(.linear).frame(width: 372).at(24, 230)
        HStack(alignment: .top, spacing: 24) {
            ring(0)
            ring(0.4)
            ring(1)
            ProgressView(value: 0.4) { Text("Copying").inter(17) } currentValueLabel: { Text("40%").font(.inter(12).monospacedDigit()) }.progressViewStyle(.circular)
        }.at(24, 320)
        HStack(alignment: .top, spacing: 24) {
            ProgressView().controlSize(.mini)
            ProgressView().controlSize(.small)
            ProgressView().controlSize(.regular)
            ProgressView().controlSize(.large)
            ProgressView { Text("Loading").inter(17) }
        }.at(24, 450)
        HStack(spacing: 24) {
            ProgressView().tint(.green)
            ring(0.4).tint(.green)
        }.at(24, 560)
    }

    private func ring(_ value: Double) -> some View { ProgressView(value: value).progressViewStyle(.circular) }
}

/// The system's slider in every form: plain, by steps with their ticks, from a neutral value, without a thumb, bounded and disabled.
struct BenchSliders: View {
    @State private var level = 0.4
    @State private var stars = 3.0
    @State private var named = 50.0
    @State private var lean = 0.25
    @State private var bare = 0.4
    @State private var bounded = 0.4

    var body: some View {
        Slider(value: $level).frame(width: 372).at(24, 100)
        Slider(value: $stars, in: 0...5, step: 1) { Text("Stars") }.frame(width: 372).at(24, 170)
        Slider(value: $named, in: 0...100) { Text("Size") } ticks: {
            SliderTick(0) { Text("Small") }
            SliderTick(50) { Text("Medium") }
            SliderTick(100) { Text("Large") }
        }.frame(width: 372).at(24, 240)
        Slider(value: $lean, in: -1...1, neutralValue: 0) { Text("Balance") }.frame(width: 372).at(24, 330)
        Slider(value: $bare).sliderThumbVisibility(.hidden).frame(width: 372).at(24, 400)
        Slider(value: $bounded, in: 0...1, enabledBounds: 0.2...0.7) { Text("Bounded") }.frame(width: 372).at(24, 470)
        Slider(value: .constant(0.4)).disabled(true).frame(width: 372).at(24, 540)
        Slider(value: $level) { Text("Volume") } minimumValueLabel: { BenchIcon("moon", 20) } maximumValueLabel: { BenchIcon("plus", 20) }.frame(width: 372).at(24, 610)
        Slider(value: $level).tint(.green).frame(width: 372).at(24, 680)
    }
}
