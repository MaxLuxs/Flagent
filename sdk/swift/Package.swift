// swift-tools-version:5.1

import PackageDescription

let package = Package(
    name: "FlagentClient",
    platforms: [
        .iOS(.v11),
        .macOS(.v10_13),
        .tvOS(.v11),
        .watchOS(.v4),
    ],
    products: [
        // Products define the executables and libraries produced by a package, and make them visible to other packages.
        .library(
            name: "FlagentClient",
            targets: ["FlagentClient"]
        ),
    ],
    dependencies: [
        // Dependencies declare other packages that this package depends on.
        .package(url: "https://github.com/Flight-School/AnyCodable", .upToNextMajor(from: "0.6.7")),
    ],
    targets: [
        // Targets are the basic building blocks of a package. A target can define a module or a test suite.
        // Targets can depend on other targets in this package, and on products in packages which this package depends on.
        .target(
            name: "FlagentClient",
            dependencies: ["AnyCodable", ],
            path: "Sources/FlagentClient"
        ),
        .testTarget(
            name: "FlagentClientTests",
            dependencies: ["FlagentClient"],
            path: "Tests/FlagentClientTests"
        ),
    ]
)
