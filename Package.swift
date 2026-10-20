// swift-tools-version:5.5
import PackageDescription

// The same Anyline package and the same lower bound as io-anyline-cordova, so SPM resolves both plugins to one SDK. Frame Replay is
// part of every 56.x release.
let package = Package(
    name: "cordova-plugin-anyline-frame-replay",
    platforms: [.iOS(.v13)],
    products: [
        .library(name: "cordova-plugin-anyline-frame-replay", targets: ["AnylineFrameReplay"])
    ],
    dependencies: [
        .package(url: "https://github.com/apache/cordova-ios.git", from: "8.0.0"),
        .package(url: "https://github.com/Anyline/anyline-ocr-spm-module.git", from: "56.0.0"),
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
