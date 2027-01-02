import SwiftUI

/// The scenes that show one of the system's own controls as it stands, each over the picture of the bench or on the page it brings.
enum BenchSystem: String {
    case rowsEdit = "rows-edit"
    case rowsChoose = "rows-choose"
    case rowsSigns = "rows-signs"
    case rowsIndex = "rows-index"
    case plainButtons = "buttons-plain"
    case progress
    case sliders
    case dates
    case datesWheel = "dates-wheel"
    case datesMonth = "dates-month"
    case datesMany = "dates-many"
    case vacant
    case vacantSearch = "vacant-search"
    case tip
    case tipPopover = "tip-popover"
    case boxes
    case palette
    case well
    case writing
    case table
    case outline
    case pages

    /// Whether the scene stands over the picture instead of a page of its own.
    private var isOverPicture: Bool {
        switch self {
        case .plainButtons, .progress, .sliders, .dates, .datesWheel, .datesMonth, .datesMany, .tip, .tipPopover, .boxes, .palette, .well, .writing: true
        case .rowsEdit, .rowsChoose, .rowsSigns, .rowsIndex, .vacant, .vacantSearch, .table, .outline, .pages: false
        }
    }

    /// Returns the scene a name of the launch asks for, with those that come in several forms.
    @MainActor
    static func scene(_ name: String) -> AnyView? {
        if let title = BenchTitle(rawValue: name) { return AnyView(BenchNavigation(title: title)) }
        if let place = BenchSearchPlace(rawValue: name) { return AnyView(BenchSearchField(place: place)) }
        if let form = BenchListForm(rawValue: name) { return AnyView(BenchRows(form: form)) }
        if let beside = BenchBeside(rawValue: name) { return AnyView(BenchAside(form: beside)) }
        guard let one = BenchSystem(rawValue: name) else { return nil }
        return one.isOverPicture ? AnyView(ZStack(alignment: .topLeading) { BenchBackdrop(); one.control }.ignoresSafeArea()) : AnyView(one.control)
    }

    @MainActor @ViewBuilder private var control: some View {
        switch self {
        case .rowsEdit: BenchEditing(chooses: false)
        case .rowsChoose: BenchEditing(chooses: true)
        case .rowsSigns: BenchSigns().ignoresSafeArea()
        case .rowsIndex: BenchIndex()
        case .plainButtons: BenchPlainButtons()
        case .progress: BenchProgress()
        case .sliders: BenchSliders()
        case .dates: BenchDates()
        case .datesWheel: BenchDateWheels()
        case .datesMonth: BenchMonth()
        case .datesMany: BenchManyDates()
        case .vacant: BenchVacant()
        case .vacantSearch: ContentUnavailableView.search(text: "Dune")
        case .tip: BenchTip(isPopover: false)
        case .tipPopover: BenchTip(isPopover: true)
        case .boxes: BenchBoxes()
        case .palette: BenchPalette()
        case .well: BenchWell()
        case .writing: BenchWriting()
        case .table: BenchTable()
        case .outline: BenchOutline()
        case .pages: BenchPages()
        }
    }
}
