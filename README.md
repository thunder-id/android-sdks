![ThunderID Android SDK](https://raw.githubusercontent.com/thunder-id/android-sdks/main/.github/assets/banners/repo-banner.png)

Android SDK for ThunderID. Provides authentication and user management for native Android applications.

## Installation

### Gradle

![GitHub release](https://img.shields.io/github/v/release/thunder-id/android-sdks)

Make sure your project's `settings.gradle.kts` includes JitPack:

```kotlin
dependencyResolutionManagement {
    repositories {
        maven("https://jitpack.io")
    }
}
```

```kotlin
dependencies {
    implementation("com.github.thunder-id:android-sdks:<latest-release-tag>")
}
```

For Jetpack Compose UI components, also add:

```kotlin
dependencies {
    implementation("com.github.thunder-id.android-sdks:compose:<latest-release-tag>")
}
```

> [!NOTE]
> Replace `<latest-release-tag>` with the [latest release tag](https://github.com/thunder-id/android-sdks/releases) of the `android-sdks` repository.

## Quickstart

Follow the [Android quickstart](https://thunderid.dev/docs/next/getting-started/connect-your-application/android/) to add sign-in to an application. The [quickstart sample](https://github.com/thunder-id/samples/tree/main/quickstarts/quickstart-android) is the finished result.

## APIs

See the [Android SDK API reference](https://thunderid.dev/docs/next/sdks-and-tools/android/overview/).

## Contributing

See the [Contributing Guide](https://thunderid.dev/community/overview) for the ways to contribute, and [Contributing Code](https://thunderid.dev/community/contributing/contributing-code/prerequisites/) for the prerequisites and the development setup.

## License

This project is licensed under the [Apache License 2.0](https://github.com/thunder-id/thunderid/blob/main/LICENSE).
