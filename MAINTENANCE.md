# Maintenance procedure

How the library is built and released, for the maintainer and for anyone who
takes it over. Everything needed is in the repository, except the signing
keys, which a successor can replace.

## Build environment

- **Rust**: the version and the targets in `core/rust-toolchain.toml`; `rustup`
  installs them. A new core brings its own.
- **Android NDK**: `ndkVersion` in `build.gradle.kts`. CI reads it there. Keep
  it at the version the core is built with (`.github/actions/android-ndk` in
  the core).
- **Android Gradle Plugin**, **Kotlin**: pinned in the `plugins` block of
  `build.gradle.kts`; Dependabot bumps them. `languageVersion` and `apiVersion`
  stay at 2.1, so the metadata remains readable to the same consumers.
- **Gradle**: `gradle/wrapper/gradle-wrapper.properties`
- **JDK**: 17+ (Temurin 17 in CI)
- **Android SDK**: compileSdk 35, minSdk 24
- **OS**: ubuntu-latest in CI; Linux and macOS both work locally

## Source layout

```
core/                        # Submodule: flint-proxy/concord at a release tag
build-native.sh              # Builds libconcord.so from core/ per ABI into
                             #   src/main/jniLibs/<abi>/ (gitignored)
build.gradle.kts             # Builds libconcord-jni.so and packs the .aar
src/main/cpp/concord_jni.c   # JNI glue over the C API of the core
src/main/kotlin/             # The facade: Concord, PlatformHost, SessionCallback
src/test/                    # Unit tests of the facade, on the host
src/androidTest/             # Tests with the real core, on a device, and the
                             #   example of the README, which they run
consumer-rules.pro           # R8 rules shipped with the .aar
scripts/validate-jni-keep.sh # Kotlin, C and R8 rules agree (before each build)
scripts/check-aar.sh         # Exports, sonames, alignment of the built .aar
scripts/test-node.sh         # The Xray with XHTTP nodes that NodeTest goes through
scripts/core-version.sh      # The release tag that core/ is pinned to
oviron-signing*.pub*         # Public keys of the release signatures
```

`build-native.sh` also fills in the CA bundle the core embeds: the file is
empty in the core's tree, and `tool/fetch_ca_bundle.sh` in the core, which the
script runs, pins the bundle and its SHA-256.

## How a new core comes in

1. Move the submodule to the new release tag of flint-proxy/concord. Dependabot
   opens this pull request when a tagged commit appears on its main branch; by
   hand:

   ```sh
   git -C core fetch --tags origin
   git -C core checkout v<concord>-flint.<n>
   git add core
   ./scripts/core-version.sh   # prints the tag, fails if core/ is at no release
   ```

2. Compare the C API: the doc comments in `core/bins/android/src/abi.rs` and
   `core/crates/ffi/src/abi.rs` are the contract that `concord_jni.c` declares
   by hand. A linker does not notice a changed signature. Compare the JSON API
   too, `git -C core diff <old tag> <new tag> -- schema/api.json`: a method or a
   field Flint uses that is gone or changed raises `bridgeABI` (see "Core
   contract").
3. Update the version matrix in both READMEs, the `concord` badge when the
   upstream version changes, and `CHANGELOG.md`.
4. Merge once CI is green: it builds every ABI and runs the core on an emulator.

## How a release is made

The library is tagged `v<concord>-flint.<n>`: the upstream version of the core
it embeds and a number of its own, which a change of the library alone raises
as well. Versions up to `v0.1.1-flint.3` are taken by the releases in
flint-proxy/concord.

1. Rename `[Unreleased]` in `CHANGELOG.md` to the version, and merge.
2. Tag and push:

   ```sh
   git tag v<concord>-flint.<n>
   git push origin v<concord>-flint.<n>
   ```

3. `release.yml` checks that the core is at a release tag of the same upstream
   version, builds and tests as CI does, attests the `.aar` and publishes it
   with `metadata.json` and `SHA256SUMS`.
4. Sign the release (below). Until then it has no `.asc` and `.sig`, and a
   consumer that requires them refuses it.

## Signing

This repository has no keys. `sign-concord.yml` in flint-proxy/libmihomo-android
signs the `.aar` after checking its attestation: that `release.yml` of this
repository built it from that tag.

```sh
gh workflow run sign-concord.yml -R flint-proxy/libmihomo-android -f tag=v<concord>-flint.<n>
gh run download <run id> -R flint-proxy/libmihomo-android -n signatures -D signatures
gh release upload v<concord>-flint.<n> signatures/* -R flint-proxy/libconcord-android
```

It checks the name of this repository, of the workflow file and the form of the
tag, so renaming any of them needs a change there. The keys and their rotation
are described in its
[MAINTENANCE.md](https://github.com/flint-proxy/libmihomo-android/blob/main/MAINTENANCE.md);
after a rotation replace the two public keys here.

## Core contract

The instrumented tests here cover the library: it loads, the core starts,
sessions, callbacks and the TUN work, and pages open through XHTTP nodes of a
real Xray on Wi-Fi, on mobile data and back. How the core behaves for an app is a
contract of that app. flint-proxy/flint-android has one that both of its cores are
held to. `build.yml` runs it at the end against the `.aar` it has just built, so
a pull request with a new core and a release pass it alike. It runs twice:

- in `main` of that repository, the next Flint;
- in the latest stable Flint. The app offers people a new release of this
  library as soon as it is signed, without an update of the app, and takes only
  the `.so` files from it. So they are tested under the Kotlin side that Flint
  was built with.

`bridgeABI` is what keeps a core from an app it does not work in: Flint offers
only the releases with the `bridgeABI` it was built for. When the second run is
red, the change breaks the Flint people have. Make it compatible; when it has to
stay, raise `EXPECTED_BRIDGE_ABI` in `Concord.kt`, which covers a change of the
core's JSON API as much as one of the JNI boundary. The second run is then
skipped, and the core reaches people with the next version of Flint.

## Reproducibility

The toolchain is pinned: Rust and the crates by the core, the NDK, AGP and
Kotlin here. A build on another host system or in another directory is not
claimed to be byte-identical.

## Contact

- Primary maintainer: oviron (@oviron on GitHub)
- Security disclosures: see `SECURITY.md`
- Issues / questions: GitHub Issues
