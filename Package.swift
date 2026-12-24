// swift-tools-version:5.5
import PackageDescription

// The same Anyline package as io-anyline-cordova, whose own requirement picks the version: SPM resolves both plugins to one SDK. The
// range covers the major versions Frame Replay was tried with. Anyline 57 needs iOS 15.
let package = Package(
    name: "cordova-plugin-anyline-frame-replay",
    platforms: [.iOS(.v15)],
    products: [
        .library(name: "cordova-plugin-anyline-frame-replay", targets: ["AnylineFrameReplay"])
    ],
    dependencies: [
        .package(url: "https://github.com/apache/cordova-ios.git", from: "8.0.0"),
        .package(url: "https://github.com/Anyline/anyline-ocr-spm-module.git", "56.0.0"..<"58.0.0"),
    ],
    targets: [
        .target(
            name: "AnylineFrameReplay",
            dependencies: [
                .product(name: "Cordova", package: "cordova-ios"),
                .product(name: "AnylinePackage", package: "anyline-ocr-spm-module"),
            ],
            path: "src/ios",
            publicHeadersPath: "."
        )
    ]
)
