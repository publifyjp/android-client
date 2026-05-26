# Publify Android Client

This repository is a public source-code fork of the NetBird Android client.

It is used to publish source code corresponding to APK builds distributed by Publify. Operational release procedures, signing material, customer-specific configuration, deployment history, and internal automation are intentionally not stored in this public repository.

## Upstream

- Android client: https://github.com/netbirdio/android-client
- NetBird core submodule: https://github.com/netbirdio/netbird

## Source Layout

- `app/`: Android application module
- `tool/`: Android VPN/tooling library module
- `gomobile/`: generated Android archive location
- `netbird/`: NetBird core submodule

## Build From Source

Install Android Studio or the Android SDK command-line tools, Java 11, the Android NDK version expected by the project, Go, and `gomobile`.

```sh
git clone --recurse-submodules https://github.com/publifyjp/android-client.git
cd android-client
./build-android-lib.sh
./gradlew assembleDebug -PversionCode=1 -PversionName=source-build
```

Release builds require signing configuration and are not produced by this public repository.

## License

See [LICENSE](LICENSE). This fork preserves upstream license terms and notices.
