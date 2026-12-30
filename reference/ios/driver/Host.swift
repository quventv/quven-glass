import SwiftUI

/// The empty app a UI test bundle needs as its target; the driver works on other apps.
@main
struct DriverHost: App {
    var body: some Scene {
        WindowGroup { Color.black }
    }
}
