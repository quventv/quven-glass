import SwiftUI

/// The day every scene of dates stands on.
private enum BenchDay {
    static func at(_ day: Int) -> Date { Calendar.current.date(from: DateComponents(year: 2026, month: 12, day: day, hour: 9, minute: 41))! }
}

/// The system's date in pills, which open its month and its wheels.
struct BenchDates: View {
    @State private var date = BenchDay.at(17)

    var body: some View {
        DatePicker(selection: $date) { Text("Recorded").inter(17) }.datePickerStyle(.compact).frame(width: 372).at(24, 100)
        DatePicker(selection: $date, displayedComponents: .date) { Text("Day").inter(17) }.datePickerStyle(.compact).frame(width: 372).at(24, 170)
        DatePicker(selection: $date, displayedComponents: .hourAndMinute) { Text("Time").inter(17) }.datePickerStyle(.compact).frame(width: 372).at(24, 240)
        DatePicker(selection: $date) { Text("Disabled").inter(17) }.datePickerStyle(.compact).disabled(true).frame(width: 372).at(24, 310)
    }
}

/// The system's wheels of a day, of a day with its time and of a time.
struct BenchDateWheels: View {
    @State private var date = BenchDay.at(17)

    var body: some View {
        DatePicker("", selection: $date, displayedComponents: .date).datePickerStyle(.wheel).labelsHidden().frame(width: 372).at(24, 80)
        DatePicker("", selection: $date).datePickerStyle(.wheel).labelsHidden().frame(width: 372).at(24, 320)
        DatePicker("", selection: $date, displayedComponents: .hourAndMinute).datePickerStyle(.wheel).labelsHidden().frame(width: 372).at(24, 560)
    }
}

/// The system's month with its time under it.
struct BenchMonth: View {
    @State private var date = BenchDay.at(17)

    var body: some View { DatePicker("", selection: $date).datePickerStyle(.graphical).labelsHidden().frame(width: 340).at(40, 90) }
}

/// The system's month that takes several days.
struct BenchManyDates: View {
    // The calendar opens on the month of today, whatever days are chosen.
    @State private var days = Set([8, 9, 10, 24].map { day in
        let calendar = Calendar.current
        let chosen = calendar.date(bySetting: .day, value: day, of: calendar.dateInterval(of: .month, for: .now)!.start)!
        return calendar.dateComponents([.calendar, .era, .year, .month, .day], from: chosen)
    })

    // Left to its own height, the calendar lays itself out without end.
    var body: some View { MultiDatePicker("Days", selection: $days).frame(width: 340, height: 360).at(40, 90) }
}
