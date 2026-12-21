// swift-tools-version:5.5
import PackageDescription

let package = Package(
    name: "FlagentSwiftSample",
    platforms: [
        .iOS(.v13),
        .macOS(.v10_15),
        .tvOS(.v13),
    ],
    products: [
        .executable(
            name: "FlagentSwiftSample",
            targets: ["FlagentSwiftSample"]
        ),
    ],
    dependencies: [
        .package(path: "../../../sdk/swift"),
        .package(path: "../../../sdk/swift-enhanced"),
    ],
    targets: [
        .executableTarget(
            name: "FlagentSwiftSample",
            dependencies: [
                .product(name: "FlagentClient", package: "swift"),
                .product(name: "FlagentEnhanced", package: "swift-enhanced"),
            ]
        ),
    ]
)
