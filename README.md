<div align="center">

<a href="https://github.com/flint-proxy"><img src="https://raw.githubusercontent.com/flint-proxy/.github/main/brand/banner-libconcord-android.jpg" alt="libconcord-android: the Concord core as an Android library" width="100%"></a>

**Standalone Android JNI library embedding the `concord` proxy core (`libconcord.so`, 16 KB page-aligned) with a small Kotlin facade.**

**English** · [Русский](README.ru.md)

<p>
  <a href="https://github.com/flint-proxy/libconcord-android/releases"><img src="https://img.shields.io/github/v/release/flint-proxy/libconcord-android?include_prereleases&style=flat-square&color=FF6B00&logo=github" alt="Latest Release"></a>
  <a href="https://github.com/flint-proxy/libconcord-android/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/flint-proxy/libconcord-android/ci.yml?branch=main&style=flat-square&logo=githubactions&logoColor=white&label=CI" alt="CI Status"></a>
  <a href="https://github.com/flint-proxy/libconcord-android/releases"><img src="https://img.shields.io/badge/Android-API%2024%2B%20%C2%B7%2016%20KB%20aligned-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android API 24+ 16 KB aligned"></a>
  <a href="https://github.com/concord-net/concord"><img src="https://img.shields.io/badge/concord-v0.1.1-162B3D?style=flat-square" alt="concord v0.1.1"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/flint-proxy/libconcord-android?style=flat-square&color=2B6CB0" alt="GPL-3.0 License"></a>
</p>

<p>
  <a href="#whats-in-each-release">Releases &amp; Verification</a> ·
  <a href="#core">Core</a> ·
  <a href="#integration">Integration</a> ·
  <a href="#api-reference">API</a> ·
  <a href="#building-from-source">Build</a> ·
  <a href="#flint-ecosystem">Ecosystem</a>
</p>

</div>

---

Drop the `.aar` into an Android app that needs a configurable proxy core (VPN clients, network testing) without setting up a Rust and NDK build of your own. [Concord](https://github.com/concord-net/concord) is a proxy core written in Rust that reads Clash profiles; this library is its `libconcord.so` for three ABIs, the JNI glue and a Kotlin facade of one object and two interfaces.

The facade carries bytes, not opinions: an app talks to the core in the core's own JSON-RPC protocol, and profiles, presets and routing stay with the app.

## Core

Each release embeds **[flint-proxy/concord](https://github.com/flint-proxy/concord)**, a fork that follows [concord-net/concord](https://github.com/concord-net/concord) and adds:

- the ClientHello of Chrome 155 (`client-fingerprint: chrome155`), an updated `firefox` one, and `reality-opts.client-version`;
- XHTTP options that default as in Xray-core, and a query in the XHTTP path sent as written;
- numbered configs (`generation` in `config.apply` and `config.patch`, and `config.fence`), so a late apply cannot replace a newer one, and `geo.updateUsed`, which updates the geo databases the profile reads;
- a proxy group leaves a dead node also when there is little traffic.

The core is the git submodule `core`, pinned to a release tag of the fork. The library is tagged `v<concord>-flint.<n>`: the upstream version of Concord, then our build on it.

## What's in each release

Each `v*-flint.*` tag attaches five files to its GitHub Release:

| File | Description |
| :--- | :--- |
| `libconcord-android-<tag>.aar` | Android library: three ABIs (`arm64-v8a`, `armeabi-v7a`, `x86_64`) and the Kotlin facade |
| `libconcord-android-<tag>.aar.sig` | Hybrid Ed25519 + ML-DSA-65 (FIPS 204) detached signature |
| `libconcord-android-<tag>.aar.asc` | OpenPGP detached signature |
| `libconcord-android-<tag>.metadata.json` | Machine-readable manifest: core version, `bridgeABI`, ABIs, SHA-256 of the `.aar` |
| `SHA256SUMS` | SHA-256 checksum of the `.aar` |

The two signatures are added after the release is published, once the `.aar` has been checked against its build attestation. They are made with the keys of [libmihomo-android](https://github.com/flint-proxy/libmihomo-android), whose `tools/sign-aar` also verifies the hybrid one.

Verify before consuming:

```sh
sha256sum -c SHA256SUMS

# Built by the release workflow of this repository, from this tag
# (up to v0.1.1-flint.5 it was oviron/libconcord-android: put --owner oviron
# in place of -R, and that name in --signer-workflow)
gh attestation verify libconcord-android-<tag>.aar -R flint-proxy/libconcord-android \
  --signer-workflow flint-proxy/libconcord-android/.github/workflows/release.yml \
  --source-ref refs/tags/<tag>

# OpenPGP signature (one-time key import)
gpg --import oviron-signing.pub.asc
gpg --verify libconcord-android-<tag>.aar.asc libconcord-android-<tag>.aar
# Expected: Good signature from "oviron <awdonkin@gmail.com>"

# Hybrid post-quantum signature (Ed25519 + ML-DSA-65; requires Go 1.27+)
git clone https://github.com/flint-proxy/libmihomo-android.git
(cd libmihomo-android/tools/sign-aar && go run . -verify \
  -pub /path/to/oviron-signing-hybrid.pub /path/to/libconcord-android-<tag>.aar)
```

Both public keys are in the root of this repository. OpenPGP fingerprint: `1139 C91B 6525 883E 6783 DCF0 4A94 DA48 8A4C 5033`. Cross-check it against the maintainer's GitHub profile (`https://github.com/oviron`) or `keys.openpgp.org` before trusting it.

<details>
<summary><b>Version matrix</b></summary>

| Library | Concord core | `bridgeABI` |
| :--- | :--- | :---: |
| `v0.1.1-flint.8` | `v0.1.1-flint.8` | 1 |
| `v0.1.1-flint.6` | `v0.1.1-flint.6` | 1 |
| `v0.1.1-flint.5` | `v0.1.1-flint.5` | 1 |
| `v0.1.1-flint.4` | `v0.1.1-flint.4` | 1 |
| `v0.1.1-flint.3` | `v0.1.1-flint.3` | 1 |
| `v0.1.1-flint.2` | `v0.1.1-flint.2` | 1 |
| `v0.1.1-flint.1` | `v0.1.1-flint.1` | 1 |

Releases up to `v0.1.1-flint.3` were made in [flint-proxy/concord](https://github.com/flint-proxy/concord/releases), where the library lived before, and stay there.

</details>

## What's inside the `.aar`

- **`libconcord.so`** — the Concord core, 32–54 MB depending on the ABI (`DT_SONAME libconcord.so`).
- **`libconcord-jni.so`** — C shim of about 10 KB between the `external fun`s of `Concord` and the C API of the core. It attaches the core's threads to the JVM.
- **`classes.jar`** — `Concord` (the facade), `PlatformHost` (socket protection and connection owners) and `SessionCallback` (messages from the core).
- R8 rules for the classes the native code looks up by name; the app needs none of its own.

## Requirements

- **minSdk 24** (Android 7.0+).
- **ABIs:** `arm64-v8a`, `armeabi-v7a`, `x86_64` (no 32-bit `x86`).
- **Kotlin 2.1+** in the host app.
- **Unpacked native libraries.** `Concord.load` opens them as files, while AGP by default leaves them inside the APK, so the app sets `useLegacyPackaging` (below).
- Both libraries are 16 KB-aligned, as Android 15+ devices with 16 KB pages need.

## Integration

### Gradle (file dependency)

Pin an exact version and its SHA-256, both from the [release](https://github.com/flint-proxy/libconcord-android/releases), and let the build download and check it:

```kotlin
// app/build.gradle.kts
import java.security.MessageDigest

val concordVersion = "<version>" // the tag without "v"
val concordSha256 = "<sha256>"   // from SHA256SUMS
val concordAar = layout.buildDirectory.file("libs/libconcord-android-v$concordVersion.aar")

val downloadConcord = tasks.register("downloadConcord") {
    inputs.property("sha256", concordSha256)
    outputs.file(concordAar)
    doLast {
        val url = "https://github.com/flint-proxy/libconcord-android/releases/download/v$concordVersion/libconcord-android-v$concordVersion.aar"
        val bytes = uri(url).toURL().openStream().use { it.readBytes() }
        val actual = MessageDigest.getInstance("SHA-256")
            .digest(bytes).joinToString("") { "%02x".format(it) }
        check(actual == concordSha256) { "libconcord-android: SHA-256 is $actual, expected $concordSha256" }
        concordAar.get().asFile.writeBytes(bytes)
    }
}

android {
    packaging {
        jniLibs.useLegacyPackaging = true
    }
}

dependencies {
    implementation(files(concordAar).builtBy(downloadConcord))
}
```

### Usage from Kotlin

The core answers JSON-RPC 2.0 requests on sessions. This one sends a request and waits for its answer:

```kotlin
import io.github.oviron.libconcord.Concord
import io.github.oviron.libconcord.SessionCallback
import org.json.JSONObject
import java.io.Closeable
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/** A session with the core: JSON-RPC 2.0 requests and their answers. */
class CoreSession : SessionCallback, Closeable {
    private val pending = ConcurrentHashMap<Long, CompletableFuture<JSONObject>>()
    private val lastId = AtomicLong()
    private val session = Concord.openCallback(this)

    init {
        check(session != 0L) { "The core is not running" }
        call(
            "core.hello",
            JSONObject()
                .put("protocol", JSONObject().put("min", 1).put("max", 1))
                .put("client", JSONObject().put("name", "example").put("version", "1.0")),
        )
    }

    // Runs on a thread of the core: hand the message over and return.
    override fun onMessage(bytes: ByteArray): Boolean {
        val message = JSONObject(String(bytes))
        pending.remove(message.optLong("id"))?.complete(message)
        return true
    }

    /** Sends a request and waits for its result; not for the main thread. */
    fun call(method: String, params: JSONObject = JSONObject()): JSONObject {
        val id = lastId.incrementAndGet()
        val answer = CompletableFuture<JSONObject>()
        pending[id] = answer
        val request = JSONObject().put("jsonrpc", "2.0").put("id", id).put("method", method).put("params", params)
        check(Concord.send(session, request.toString().toByteArray()) != 0) { "The session is closed" }
        val message = answer.get(30, TimeUnit.SECONDS)
        message.optJSONObject("error")?.let { error("$method: $it") }
        return message.getJSONObject("result")
    }

    override fun close() = Concord.close(session)
}
```

And this `VpnService` runs a Clash profile for the whole device:

```kotlin
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.util.Log
import io.github.oviron.libconcord.Concord
import io.github.oviron.libconcord.PlatformHost
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.concurrent.thread

/** Runs the profile in `filesDir/config.yaml` for the whole device. */
class ExampleVpnService : VpnService(), PlatformHost {
    private var core: CoreSession? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        thread {
            if (intent?.action == ACTION_STOP) {
                disconnect()
            } else {
                runCatching(::connect).onFailure {
                    Log.e("Example", "Not connected", it)
                    disconnect()
                }
            }
        }
        return START_NOT_STICKY
    }

    // The person turned the VPN off in the settings, or started another one.
    override fun onRevoke() {
        thread(block = ::disconnect)
    }

    @Synchronized
    private fun connect() {
        // 1. Load the libraries and start the core, once per process.
        Concord.load(applicationInfo.nativeLibraryDir)
        Concord.assertReady()

        // 2. Let the core keep its own connections out of the VPN.
        check(Concord.setPlatformHost(this) == 0) { "The core took no host" }

        // 3. Open a session, name the core's home directory, apply the profile.
        val core = CoreSession().also { core = it }
        core.call("core.init", JSONObject().put("home", filesDir.path).put("sdkInt", Build.VERSION.SDK_INT))
        val profile = JSONObject().put("path", File(filesDir, "config.yaml").path)
        core.call("config.apply", JSONObject().put("source", JSONObject().put("whole", profile)))
        core.call("engine.start")

        // 4. Create the VPN and hand its descriptor over; the core closes it.
        val tun = Builder()
            .setSession("Example")
            .setMtu(MTU)
            .addAddress("172.19.0.1", 30)
            .addRoute("0.0.0.0", 0)
            .addDnsServer(DNS)
            .establish() ?: error("The person has not allowed the VPN")
        val source = JSONObject().put("kind", "inherited").put("handle", Concord.adoptFd(tun.detachFd()))
        core.call(
            "tun.start",
            JSONObject()
                .put("source", source)
                .put("mtu", MTU)
                .put("address", JSONArray().put("172.19.0.1/30"))
                .put("dns", JSONArray().put(DNS)),
        )
    }

    // The system holds the service while the VPN is up: stopService alone does
    // not end it, stopping the TUN does.
    @Synchronized
    private fun disconnect() {
        core?.use {
            runCatching { it.call("tun.stop") }
            runCatching { it.call("engine.stop") }
        }
        core = null
        if (Concord.isLoaded()) Concord.setPlatformHost(null)
        stopSelf()
    }

    // VpnService.protect(fd) already answers for PlatformHost.protect(fd).

    override fun resolveUid(protocol: Int, source: String, target: String): Int = -1

    override fun resolvePackage(uid: Int): String = packageManager.getNameForUid(uid).orEmpty()

    companion object {
        const val ACTION_STOP = "stop"
        private const val MTU = 1500
        private const val DNS = "172.19.0.2"
    }
}
```

Declare the service in the manifest and start it once `VpnService.prepare(context)` returns null:

```xml
<service
    android:name=".ExampleVpnService"
    android:exported="false"
    android:permission="android.permission.BIND_VPN_SERVICE">
    <intent-filter>
        <action android:name="android.net.VpnService" />
    </intent-filter>
</service>
```

CI compiles this code and runs it on an emulator: it is [`src/androidTest`](src/androidTest/kotlin/io/github/oviron/libconcord/example). A complete app on this library is **[flint-proxy/flint-android](https://github.com/flint-proxy/flint-android)**.

### Threading & Lifecycle

- There is one core per process. It starts in `Concord.load` and runs until the process ends; `engine.stop` and `tun.stop` stop its work.
- `PlatformHost` and `SessionCallback` are called on threads of the core. Do not block them, and do not wait there for an answer of the core.
- An exception thrown from a callback does not reach the core: `protect` then counts as `false`, an owner lookup as unknown, and `onMessage` as `false`, which ends the session.
- Set the `PlatformHost` before starting the TUN. A socket that is not protected goes back into the VPN; the core protects the ones it opened earlier when the TUN starts.
- A request that fails answers with an `error` and leaves the session open. Several sessions can be open at once.

## API Reference

`io.github.oviron.libconcord.Concord`:

| Method | Effect |
| :--- | :--- |
| `load(dir)` | Loads `libconcord.so` and `libconcord-jni.so` from the directory `dir` and starts the core. Does nothing once it has succeeded. Never throws: see `assertReady`. |
| `isLoaded(): Boolean` | `true` once `load` has succeeded. |
| `assertReady()` | Throws `IllegalStateException` if the core is not loaded, with what `load` failed on as its cause. |
| `setPlatformHost(host): Int` | Sets the `PlatformHost` the core asks, releasing the one before; `null` clears it. Returns 0, or -1 on failure. |
| `openCallback(callback): Long` | Opens a session whose messages go to `callback`. Returns the session, or 0 on failure. |
| `send(session, payload): Int` | Sends one JSON-RPC message. Returns 0 if there is no such session. |
| `close(session)` | Closes a session. |
| `adoptFd(fd): Long` | Hands a detached TUN descriptor over to the core, which closes it from then on. Returns the handle that `tun.start` takes as `{"kind": "inherited", "handle": …}`, or 0 on failure. |
| `EXPECTED_BRIDGE_ABI` | The version of the boundary between the facade and the native libraries, `bridgeABI` in `metadata.json`. An app that downloads the library separately compares the two. |

Every method except `load`, `isLoaded` and `close` throws `IllegalStateException` before a successful `load`.

`PlatformHost`, implemented by the app:

| Method | Answer |
| :--- | :--- |
| `protect(fd): Boolean` | Keeps a socket of the core out of the VPN: `VpnService.protect(fd)`. |
| `resolveUid(protocol, source, target): Int` | The uid that owns the connection, or -1. `protocol` is 6 for TCP and 17 for UDP, the addresses are `host:port`. On Android 10+ `ConnectivityManager.getConnectionOwnerUid` knows. |
| `resolvePackage(uid): String` | The package of a uid, or an empty string. Process rules match on it. |

`SessionCallback.onMessage(bytes): Boolean` receives one message of a session, one at a time; return `false` to end the session.

### Core protocol

The first request of a session is `core.hello`; `core.init` then names the home directory, and `config.apply` applies a profile. Every method, its parameters and its results are in [`schema/api.json`](https://github.com/flint-proxy/concord/blob/main/schema/api.json) of the core, what a host relies on beyond that in its [`embedding.md`](https://github.com/flint-proxy/concord/blob/main/.agents/embedding.md). Read them at the tag of the core that your release embeds.

> [!NOTE]
> The version follows Concord, not the API of the library: pin an exact tag and read `CHANGELOG.md` before upgrading. A breaking change of the native boundary, or of what the core answers to an app, raises `bridgeABI`.

## Building from Source

```sh
git clone --recurse-submodules https://github.com/flint-proxy/libconcord-android.git
cd libconcord-android

export ANDROID_HOME=$HOME/Library/Android/sdk
export ANDROID_NDK=$ANDROID_HOME/ndk/28.2.13676358
./build-native.sh              # libconcord.so for all three ABIs, into src/main/jniLibs
./gradlew :assembleRelease     # build/outputs/aar/libconcord-android-release.aar
./scripts/check-aar.sh build/outputs/aar/libconcord-android-release.aar
```

It needs `rustup`, which installs the toolchain the core pins, JDK 17+ and the Android SDK. A release build of the core takes minutes per ABI; for one ABI use `ABIS=arm64-v8a ./build-native.sh` and `./gradlew :assembleRelease -Pabis=arm64-v8a`.

See [MAINTENANCE.md](MAINTENANCE.md) for the release pipeline, signing and how a new core comes in.

## Flint Ecosystem

Part of [Flint](https://github.com/flint-proxy): apps for macOS, Windows, Linux, Android and routers on two cores, mihomo and Concord. The [organization page](https://github.com/flint-proxy#how-the-repositories-fit-together) shows every repository and what depends on what.

## License & Security

Licensed under **GNU GPL-3.0** (see [LICENSE](LICENSE)). Concord is GPL-3.0-or-later and is linked into `libconcord.so`, so an app that ships it is subject to the GPL; the code Concord takes from other projects is listed in its [THIRD_PARTY_NOTICES.md](https://github.com/flint-proxy/concord/blob/main/THIRD_PARTY_NOTICES.md).

Report bugs in GitHub Issues; for security vulnerabilities see [SECURITY.md](SECURITY.md). Contributions require DCO sign-off (`git commit -s`): see [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).
