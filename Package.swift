// swift-tools-version:5.5
import PackageDescription

let package = Package(
    name: "Flagent",
    platforms: [
        .iOS(.v13),
        .macOS(.v10_15),
        .tvOS(.v13),
        .watchOS(.v6),
    ],
    products: [
        .library(name: "FlagentClient", targets: ["FlagentClient"]),
        .library(name: "FlagentEnhanced", targets: ["FlagentEnhanced"]),
        .library(name: "FlagentDebugUI", targets: ["FlagentDebugUI"]),
    ],
    dependencies: [
        .package(url: "https://github.com/Flight-School/AnyCodable", .upToNextMajor(from: "0.6.7")),
    ],
    targets: [
        .target(
            name: "FlagentClient",
            dependencies: ["AnyCodable"],
            path: "sdk/swift/Sources/FlagentClient"
        ),
        .target(
            name: "FlagentEnhanced",
            dependencies: ["FlagentClient", "AnyCodable"],
            path: "sdk/swift-enhanced/Sources/FlagentEnhanced"
        ),
        .target(
            name: "FlagentDebugUI",
            dependencies: ["FlagentClient", "FlagentEnhanced", "AnyCodable"],
            path: "sdk/swift-debug-ui/Sources/FlagentDebugUI"
        ),
        .testTarget(
            name: "FlagentClientTests",
            dependencies: ["FlagentClient"],
            path: "sdk/swift/Tests/FlagentClientTests"
        ),
        .testTarget(
            name: "FlagentEnhancedTests",
            dependencies: ["FlagentEnhanced", "FlagentClient"],
            path: "sdk/swift-enhanced/Tests/FlagentEnhancedTests"
        ),
        .testTarget(
            name: "FlagentDebugUITests",
            dependencies: ["FlagentDebugUI"],
            path: "sdk/swift-debug-ui/Tests/FlagentDebugUITests"
        ),
    ]
)
