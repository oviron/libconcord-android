<div align="center">

<a href="https://github.com/flint-proxy"><img src="https://raw.githubusercontent.com/flint-proxy/.github/main/brand/banner-libconcord-android.jpg" alt="libconcord-android: ядро Concord как Android-библиотека" width="100%"></a>

**Самостоятельная Android JNI-библиотека с прокси-ядром `concord` (`libconcord.so`, выравнивание 16 КБ) и небольшим Kotlin-фасадом.**

[English](README.md) · **Русский**

<p>
  <a href="https://github.com/flint-proxy/libconcord-android/releases"><img src="https://img.shields.io/github/v/release/flint-proxy/libconcord-android?include_prereleases&style=flat-square&color=FF6B00&logo=github" alt="Последний релиз"></a>
  <a href="https://github.com/flint-proxy/libconcord-android/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/flint-proxy/libconcord-android/ci.yml?branch=main&style=flat-square&logo=githubactions&logoColor=white&label=CI" alt="Статус CI"></a>
  <a href="https://github.com/flint-proxy/libconcord-android/releases"><img src="https://img.shields.io/badge/Android-API%2024%2B%20%C2%B7%2016%20KB%20aligned-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android API 24+ 16 KB aligned"></a>
  <a href="https://github.com/concord-net/concord"><img src="https://img.shields.io/badge/concord-v0.1.1-162B3D?style=flat-square" alt="concord v0.1.1"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/flint-proxy/libconcord-android?style=flat-square&color=2B6CB0" alt="Лицензия GPL-3.0"></a>
</p>

<p>
  <a href="#состав-релиза-и-проверка">Релизы и проверка</a> ·
  <a href="#ядро">Ядро</a> ·
  <a href="#интеграция">Интеграция</a> ·
  <a href="#справочник-api">API</a> ·
  <a href="#сборка-из-исходников">Сборка</a> ·
  <a href="#экосистема-flint">Экосистема</a>
</p>

</div>

---

Готовый `.aar` для Android-приложения, которому нужно настраиваемое прокси-ядро (VPN-клиент, проверка сети), — без собственной сборки на Rust и NDK. [Concord](https://github.com/concord-net/concord) — прокси-ядро на Rust, которое читает профили Clash; библиотека содержит его `libconcord.so` для трёх ABI, JNI-прослойку и Kotlin-фасад из одного объекта и двух интерфейсов.

Фасад только передаёт сообщения: приложение говорит с ядром на его собственном протоколе JSON-RPC, а профили, пресеты и маршрутизация остаются на стороне приложения.

## Ядро

В каждом релизе — **[flint-proxy/concord](https://github.com/flint-proxy/concord)**, форк, который следует за [concord-net/concord](https://github.com/concord-net/concord) и добавляет:

- ClientHello Chrome 155 (`client-fingerprint: chrome155`), обновлённый `firefox` и `reality-opts.client-version`;
- значения XHTTP по умолчанию как в Xray-core; параметры запроса в пути XHTTP уходят так, как записаны;
- нумерованные конфиги (`generation` в `config.apply` и `config.patch`, метод `config.fence`): опоздавшее применение не заменит более новое; и `geo.updateUsed` — обновление тех гео-баз, которые читает профиль;
- группа прокси уходит с мёртвого узла и при малом трафике.

Ядро подключено git-сабмодулем `core`, закреплённым на теге релиза форка. Тег библиотеки — `v<concord>-flint.<n>`: версия Concord у апстрима, затем номер нашей сборки на ней.

## Состав релиза и проверка

К каждому тегу `v*-flint.*` в GitHub Releases прикладываются пять файлов:

| Файл | Назначение |
| :--- | :--- |
| `libconcord-android-<tag>.aar` | Библиотека для трёх ABI (`arm64-v8a`, `armeabi-v7a`, `x86_64`) и Kotlin-фасад |
| `libconcord-android-<tag>.aar.sig` | Гибридная подпись Ed25519 + ML-DSA-65 (FIPS 204) |
| `libconcord-android-<tag>.aar.asc` | Отделённая подпись OpenPGP |
| `libconcord-android-<tag>.metadata.json` | Манифест: версия ядра, `bridgeABI`, список ABI, SHA-256 файла `.aar` |
| `SHA256SUMS` | Контрольная сумма SHA-256 файла `.aar` |

Подписи появляются после публикации релиза, когда `.aar` проверен по аттестации сборки. Они сделаны ключами [libmihomo-android](https://github.com/flint-proxy/libmihomo-android/blob/main/README.ru.md); гибридную проверяет `tools/sign-aar` оттуда же.

Проверка перед подключением:

```sh
sha256sum -c SHA256SUMS

# Собрано релизным workflow этого репозитория из этого тега
# (до v0.1.1-flint.5 включительно он назывался oviron/libconcord-android:
# вместо -R укажите --owner oviron, а в --signer-workflow — прежнее имя)
gh attestation verify libconcord-android-<tag>.aar -R flint-proxy/libconcord-android \
  --signer-workflow flint-proxy/libconcord-android/.github/workflows/release.yml \
  --source-ref refs/tags/<tag>

# Подпись OpenPGP (ключ импортируется один раз)
gpg --import oviron-signing.pub.asc
gpg --verify libconcord-android-<tag>.aar.asc libconcord-android-<tag>.aar
# Ожидается: Good signature from "oviron <awdonkin@gmail.com>"

# Гибридная постквантовая подпись (Ed25519 + ML-DSA-65; нужен Go 1.27+)
git clone https://github.com/flint-proxy/libmihomo-android.git
(cd libmihomo-android/tools/sign-aar && go run . -verify \
  -pub /path/to/oviron-signing-hybrid.pub /path/to/libconcord-android-<tag>.aar)
```

Оба открытых ключа лежат в корне репозитория. Отпечаток ключа OpenPGP: `1139 C91B 6525 883E 6783 DCF0 4A94 DA48 8A4C 5033`. Прежде чем доверять ему, сверьте его с профилем мейнтейнера на GitHub (`https://github.com/oviron`) или с `keys.openpgp.org`.

<details>
<summary><b>Матрица версий</b></summary>

| Библиотека | Ядро Concord | `bridgeABI` |
| :--- | :--- | :---: |
| `v0.1.1-flint.8` | `v0.1.1-flint.8` | 1 |
| `v0.1.1-flint.6` | `v0.1.1-flint.6` | 1 |
| `v0.1.1-flint.5` | `v0.1.1-flint.5` | 1 |
| `v0.1.1-flint.4` | `v0.1.1-flint.4` | 1 |
| `v0.1.1-flint.3` | `v0.1.1-flint.3` | 1 |
| `v0.1.1-flint.2` | `v0.1.1-flint.2` | 1 |
| `v0.1.1-flint.1` | `v0.1.1-flint.1` | 1 |

Релизы до `v0.1.1-flint.3` включительно вышли в [flint-proxy/concord](https://github.com/flint-proxy/concord/releases), где библиотека жила раньше, и остаются там.

</details>

## Что внутри `.aar`

- **`libconcord.so`** — ядро Concord, 32–54 МБ в зависимости от ABI (`DT_SONAME libconcord.so`).
- **`libconcord-jni.so`** — прослойка на C, около 10 КБ, между `external fun` объекта `Concord` и C API ядра. Она же подключает потоки ядра к JVM.
- **`classes.jar`** — `Concord` (фасад), `PlatformHost` (защита сокетов и владельцы соединений) и `SessionCallback` (сообщения ядра).
- Правила R8 для классов, которые нативный код ищет по имени; своих правил приложению писать не нужно.

## Требования

- **minSdk 24** (Android 7.0+).
- **ABI:** `arm64-v8a`, `armeabi-v7a`, `x86_64` (32-битного `x86` нет).
- **Kotlin 2.1+** в приложении.
- **Распакованные нативные библиотеки.** `Concord.load` открывает их как файлы, а AGP по умолчанию оставляет их внутри APK, поэтому приложение включает `useLegacyPackaging` (ниже).
- Обе библиотеки выровнены по 16 КБ, как требуют устройства с Android 15+ и страницами 16 КБ.

## Интеграция

### Gradle (файловая зависимость)

Закрепите точную версию и её SHA-256 — то и другое есть в [релизе](https://github.com/flint-proxy/libconcord-android/releases), — а сборка скачает и проверит файл:

```kotlin
// app/build.gradle.kts
import java.security.MessageDigest

val concordVersion = "<version>" // тег без «v»
val concordSha256 = "<sha256>"   // из SHA256SUMS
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

### Вызов из Kotlin

Ядро отвечает на запросы JSON-RPC 2.0 в сессиях. Эта сессия отправляет запрос и ждёт ответа:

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

А этот `VpnService` запускает профиль Clash для всего устройства:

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

Объявите сервис в манифесте и запускайте его, когда `VpnService.prepare(context)` вернёт null:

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

CI компилирует этот код и выполняет его на эмуляторе: он лежит в [`src/androidTest`](src/androidTest/kotlin/io/github/oviron/libconcord/example). Полноценное приложение на этой библиотеке — **[flint-proxy/flint-android](https://github.com/flint-proxy/flint-android/blob/main/README.ru.md)**.

### Потоки и жизненный цикл

- На процесс приходится одно ядро. Оно запускается в `Concord.load` и живёт до конца процесса; `engine.stop` и `tun.stop` останавливают его работу.
- `PlatformHost` и `SessionCallback` вызываются в потоках ядра. Не блокируйте их и не ждите там ответа ядра.
- Исключение из колбэка до ядра не доходит: `protect` тогда считается `false`, владелец соединения — неизвестным, а `onMessage` — `false`, и сессия закрывается.
- Задайте `PlatformHost` до запуска TUN. Незащищённый сокет уходит обратно в VPN; открытые раньше сокеты ядро защищает при запуске TUN.
- Неудачный запрос получает в ответ `error`, сессия остаётся открытой. Сессий может быть несколько сразу.

## Справочник API

`io.github.oviron.libconcord.Concord`:

| Метод | Действие |
| :--- | :--- |
| `load(dir)` | Загружает `libconcord.so` и `libconcord-jni.so` из каталога `dir` и запускает ядро. После успешной загрузки ничего не делает. Исключений не бросает: см. `assertReady`. |
| `isLoaded(): Boolean` | `true`, если `load` завершился успешно. |
| `assertReady()` | Бросает `IllegalStateException`, если ядро не загружено; причина — ошибка, на которой остановился `load`. |
| `setPlatformHost(host): Int` | Задаёт `PlatformHost`, к которому обращается ядро, и отпускает прежний; `null` убирает его. Возвращает 0 или -1 при ошибке. |
| `openCallback(callback): Long` | Открывает сессию, сообщения которой приходят в `callback`. Возвращает сессию или 0 при ошибке. |
| `send(session, payload): Int` | Отправляет одно сообщение JSON-RPC. Возвращает 0, если такой сессии нет. |
| `close(session)` | Закрывает сессию. |
| `adoptFd(fd): Long` | Передаёт ядру отсоединённый дескриптор TUN; дальше его закрывает ядро. Возвращает номер, который `tun.start` принимает как `{"kind": "inherited", "handle": …}`, или 0 при ошибке. |
| `EXPECTED_BRIDGE_ABI` | Версия границы между фасадом и нативными библиотеками, `bridgeABI` в `metadata.json`. Приложение, которое скачивает библиотеку отдельно, сравнивает их. |

Все методы, кроме `load`, `isLoaded` и `close`, до успешного `load` бросают `IllegalStateException`.

`PlatformHost` реализует приложение:

| Метод | Ответ |
| :--- | :--- |
| `protect(fd): Boolean` | Выводит сокет ядра из VPN: `VpnService.protect(fd)`. |
| `resolveUid(protocol, source, target): Int` | uid владельца соединения или -1. `protocol` — 6 для TCP и 17 для UDP, адреса — `host:port`. На Android 10+ его знает `ConnectivityManager.getConnectionOwnerUid`. |
| `resolvePackage(uid): String` | Пакет по uid или пустая строка. По нему работают правила для процессов. |

`SessionCallback.onMessage(bytes): Boolean` получает сообщения сессии по одному; `false` в ответ закрывает её.

### Протокол ядра

Первый запрос сессии — `core.hello`; затем `core.init` задаёт домашний каталог, а `config.apply` применяет профиль. Все методы, их параметры и ответы описаны в [`schema/api.json`](https://github.com/flint-proxy/concord/blob/main/schema/api.json) ядра, а то, на что приложение опирается сверх схемы, — в его [`embedding.md`](https://github.com/flint-proxy/concord/blob/main/.agents/embedding.md). Читайте их на теге того ядра, что входит в ваш релиз.

> [!NOTE]
> Версия следует за Concord, а не за API библиотеки: закрепляйте точный тег и смотрите `CHANGELOG.md` перед обновлением. Несовместимое изменение нативной границы или ответов ядра приложению повышает `bridgeABI`.

## Сборка из исходников

```sh
git clone --recurse-submodules https://github.com/flint-proxy/libconcord-android.git
cd libconcord-android

export ANDROID_HOME=$HOME/Library/Android/sdk
export ANDROID_NDK=$ANDROID_HOME/ndk/28.2.13676358
./build-native.sh              # libconcord.so для трёх ABI, в src/main/jniLibs
./gradlew :assembleRelease     # build/outputs/aar/libconcord-android-release.aar
./scripts/check-aar.sh build/outputs/aar/libconcord-android-release.aar
```

Нужны `rustup` (он сам ставит версию Rust, закреплённую в ядре), JDK 17+ и Android SDK. Релизная сборка ядра занимает минуты на каждый ABI; для одного ABI — `ABIS=arm64-v8a ./build-native.sh` и `./gradlew :assembleRelease -Pabis=arm64-v8a`.

Как выходит релиз, как он подписывается и как приходит новое ядро — в [MAINTENANCE.md](MAINTENANCE.md).

## Экосистема Flint

Часть [Flint](https://github.com/flint-proxy): приложения для macOS, Windows, Linux, Android и роутеров на двух ядрах, mihomo и Concord. Все репозитории и их связи — на [странице организации](https://github.com/flint-proxy#how-the-repositories-fit-together).

## Лицензия и безопасность

Лицензия — **GNU GPL-3.0** (см. [LICENSE](LICENSE)). Concord распространяется под GPL-3.0-or-later и вкомпонован в `libconcord.so`, поэтому на приложение с ним распространяется GPL; код, который Concord взял из других проектов, перечислен в его [THIRD_PARTY_NOTICES.md](https://github.com/flint-proxy/concord/blob/main/THIRD_PARTY_NOTICES.md).

Об ошибках пишите в GitHub Issues, об уязвимостях — по [SECURITY.md](SECURITY.md). Коммиты подписываются по DCO (`git commit -s`): см. [CONTRIBUTING.md](CONTRIBUTING.md) и [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).
