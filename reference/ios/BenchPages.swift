import SwiftUI

/// Discs and capsules of glass close enough to flow together, each pair in a container of its own.
struct BenchJoins: View {
    var body: some View {
        pair(70, gap: 2).at(24, 90)
        pair(70, gap: 10).at(230, 90)
        pair(70, gap: -14).at(24, 200)
        pair(70, gap: 16).at(230, 200)
        GlassEffectContainer(spacing: 24) {
            HStack(spacing: 6) {
                Color.clear.frame(width: 200, height: 54).glassEffect(.regular, in: Capsule())
                Color.clear.frame(width: 54, height: 54).glassEffect(.regular, in: Circle())
            }
        }.at(24, 320)
        GlassEffectContainer(spacing: 24) {
            VStack(spacing: 6) {
                Color.clear.frame(width: 90, height: 90).glassEffect(.regular, in: Circle())
                Color.clear.frame(width: 44, height: 44).glassEffect(.regular, in: Circle())
            }
        }.at(310, 310)
    }

    private func pair(_ side: CGFloat, gap: CGFloat) -> some View {
        GlassEffectContainer(spacing: 24) {
            HStack(spacing: gap) {
                Color.clear.frame(width: side, height: side).glassEffect(.regular, in: Circle())
                Color.clear.frame(width: side, height: side).glassEffect(.regular, in: Circle())
            }
        }
    }
}

/// Two discs at a distance in a container of a spacing, for how the spacing rounds their neck.
struct BenchSpacings: View {
    var body: some View {
        pair(spacing: 12, gap: 2).at(24, 90)
        pair(spacing: 12, gap: 5).at(230, 90)
        pair(spacing: 40, gap: 2).at(24, 200)
        pair(spacing: 40, gap: 16).at(230, 200)
        pair(spacing: 60, gap: 10).at(24, 310)
        pair(spacing: 8, gap: 1).at(230, 310)
    }

    private func pair(spacing: CGFloat, gap: CGFloat) -> some View {
        GlassEffectContainer(spacing: spacing) {
            HStack(spacing: gap) {
                Color.clear.frame(width: 70, height: 70).glassEffect(.regular, in: Circle())
                Color.clear.frame(width: 70, height: 70).glassEffect(.regular, in: Circle())
            }
        }
    }
}

/// A page of the picture that scrolls, from a place on.
struct BenchScrollingPage: View {
    let from: CGFloat
    @State private var position: ScrollPosition

    init(from: CGFloat) {
        self.from = from
        _position = State(initialValue: ScrollPosition(y: from))
    }

    var body: some View {
        ScrollView {
            // Twice, so a pattern as tall as the screen still reaches under both bars once scrolled.
            if let picture = BenchBackdrop.picture(Bench.backdrop) { VStack(spacing: 0) { Image(uiImage: picture); Image(uiImage: picture) } }
        }
        .scrollIndicators(.hidden)
        .scrollPosition($position)
        .background(.black)
    }
}

/// A page whose content meets a navigation bar and a toolbar with one of the system's scroll edges.
struct BenchEdges: View {
    let style: ScrollEdgeEffectStyle

    var body: some View {
        NavigationStack {
            BenchScrollingPage(from: 200)
                .scrollEdgeEffectStyle(style, for: .all)
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .principal) { Text("Library").inter(17, 600) }
                    ToolbarItem(placement: .bottomBar) { Button {} label: { BenchIcon("share", 24) } }
                    ToolbarSpacer(.flexible, placement: .bottomBar)
                    ToolbarItem(placement: .bottomBar) { Button {} label: { BenchIcon("play", 24) } }
                }
        }
    }
}

/// A page whose content meets a bar of its own height, under the status bar, with the system's scroll edge.
struct BenchBarEdge: View {
    let style: ScrollEdgeEffectStyle
    let height: CGFloat

    var body: some View {
        BenchScrollingPage(from: 200)
            .scrollEdgeEffectStyle(style, for: .all)
            // An empty bar has no edge: the system draws one for what stands in it.
            .safeAreaBar(edge: .top) { HStack { Text("Library").inter(17, 600); Spacer() }.padding(.horizontal, 20).frame(height: height) }
    }
}

/// The system's toolbar at the foot of a page, with groups of three, of two and of one.
struct BenchFootGroups: View {
    var body: some View {
        NavigationStack {
            BenchBackdrop()
                .toolbar(.hidden, for: .navigationBar)
                .toolbar {
                    ToolbarItemGroup(placement: .bottomBar) {
                        Button {} label: { BenchIcon("share", 24) }
                        Button {} label: { BenchIcon("heart", 24) }
                        Button {} label: { BenchIcon("more", 24) }
                    }
                    ToolbarSpacer(.flexible, placement: .bottomBar)
                    ToolbarItemGroup(placement: .bottomBar) {
                        Button {} label: { BenchIcon("heart", 24) }
                        Button {} label: { BenchIcon("play", 24) }
                    }
                    ToolbarSpacer(.fixed, placement: .bottomBar)
                    ToolbarItem(placement: .bottomBar) { Button {} label: { BenchIcon("more", 24) } }
                }
        }
    }
}

/// The system's tab bar over a page that scrolls, which folds it, with a player's strip above it and Search or one more tab at its end.
struct BenchFolding: View {
    let searches: Bool
    @State private var held = 0
    @State private var words = ""

    var body: some View {
        TabView(selection: $held) {
            tab("Home", "home", 0)
            tab("Films", "play", 1)
            tab("Saved", "heart", 2)
            if searches {
                Tab(value: 3, role: .search) { NavigationStack { BenchBackdrop() }.searchable(text: $words, prompt: "Search") }
            } else {
                tab("More", "more", 3)
            }
        }
        .tabBarMinimizeBehavior(.onScrollDown)
        .tabViewBottomAccessory {
            HStack(spacing: 12) {
                BenchIcon("heart", 20)
                Text("Now playing").inter(15, 600)
                Spacer()
                BenchIcon("play", 22)
            }
            .padding(.horizontal, 16)
        }
    }

    private func tab(_ name: String, _ glyph: String, _ value: Int) -> some TabContent<Int> {
        Tab(value: value) { BenchScrollingPage(from: 0).ignoresSafeArea() } label: { Label { Text(name) } icon: { BenchIcon(glyph, 25) } }
    }
}

/// The system's tab bar with a count on one of its tabs.
struct BenchBadges: View {
    @State private var held = 0

    init() {
        // The bench's own typeface, at the size of the system's.
        for state in [UIControl.State.normal, .selected] {
            UITabBarItem.appearance().setBadgeTextAttributes([.font: BenchFont.inter(12, 500)], for: state)
        }
    }

    var body: some View {
        TabView(selection: $held) {
            benchTab("Home", "home", 0)
            benchTab("Films", "play", 1).badge(3)
            benchTab("Saved", "heart", 2).badge(12)
            benchTab("More", "more", 3)
        }
        .tabBarMinimizeBehavior(.never)
    }
}

/// The system's sidebar beside a page of the picture, on an iPad.
struct BenchSidebar: View {
    let lists: Bool

    var body: some View {
        NavigationSplitView(columnVisibility: .constant(.all)) {
            if lists {
                List(["Home", "Films", "Saved"], id: \.self) { Text($0).inter(17) }.navigationTitle("Library")
            } else {
                Color.clear.toolbar(removing: .sidebarToggle)
            }
        } detail: {
            Color.black.overlay(alignment: .topLeading) {
                // Twice across, as an iPad is wider than the picture.
                if let picture = BenchBackdrop.picture(Bench.backdrop) { HStack(spacing: 0) { Image(uiImage: picture); Image(uiImage: picture) } }
            }
            .clipped()
            .ignoresSafeArea()
            .toolbar(.hidden, for: .navigationBar)
        }
        .navigationSplitViewStyle(.balanced)
    }
}
