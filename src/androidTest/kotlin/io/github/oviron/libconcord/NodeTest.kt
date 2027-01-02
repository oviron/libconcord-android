package io.github.oviron.libconcord

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.VpnService
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.oviron.libconcord.example.CoreSession
import io.github.oviron.libconcord.example.ExampleVpnService
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.NetworkInterface
import java.net.URL

/**
 * The VPN of the example over XHTTP nodes of a real Xray, which scripts/test-node.sh starts.
 * The argument `node` is the address of its web server; without it there is nothing to test.
 */
@RunWith(AndroidJUnit4::class)
class NodeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val service = Intent(context, ExampleVpnService::class.java)

    @Before
    fun connect() {
        val node = InstrumentationRegistry.getArguments().getString("node")
        assumeTrue("no node", node != null)
        shell("appops set ${context.packageName} ACTIVATE_VPN allow")
        assertNull("the VPN is not allowed", VpnService.prepare(context))
        shell("svc data enable")
        useWifi(true)
        File(context.filesDir, "config.yaml").writeBytes(fetch("$node/config.yaml"))
        context.startService(service)
        assertTrue("the VPN is not up", eventually(::isVpnUp))
    }

    @After
    fun disconnect() {
        context.startService(Intent(service).setAction(ExampleVpnService.ACTION_STOP))
        shell("svc wifi enable")
        assertTrue("the VPN is still up", eventually { !isVpnUp() })
    }

    @Test
    fun pagesOpenThroughXhttpNodesBeforeAndAfterTheNetworkChanges() {
        pagesOpen("on Wi-Fi")
        CoreSession().use { core ->
            for (wifi in listOf(false, true)) {
                useWifi(wifi)
                core.call("network.update", JSONObject().put("interfaceChanged", true))
                pagesOpen(if (wifi) "back on Wi-Fi" else "on mobile data")
            }
            core.call("core.stats")
        }
    }

    // Only the far side of a node knows these names.
    private fun pagesOpen(network: String) {
        for (name in listOf("tls.test", "reality.test")) {
            var last: Throwable? = null
            val opened = eventually {
                runCatching { fetch("http://$name/page") }
                    .onSuccess { assertEquals("$name $network", PAGE_BYTES, it.size) }
                    .onFailure { last = it }
                    .isSuccess
            }
            assertTrue("$name did not open $network: $last", opened)
        }
    }

    private fun fetch(url: String): ByteArray {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.setRequestProperty("Connection", "close")
        return try {
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

    private fun useWifi(on: Boolean) {
        shell("svc wifi ${if (on) "enable" else "disable"}")
        val wanted = if (on) NetworkCapabilities.TRANSPORT_WIFI else NetworkCapabilities.TRANSPORT_CELLULAR
        assertTrue(
            "the device did not change its network",
            eventually { hasNetwork(wanted) && hasNetwork(NetworkCapabilities.TRANSPORT_WIFI) == on },
        )
    }

    @Suppress("DEPRECATION")
    private fun hasNetwork(transport: Int): Boolean = connectivity.allNetworks.any {
        val network = connectivity.getNetworkCapabilities(it)
        network != null &&
            network.hasTransport(transport) &&
            network.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN) &&
            network.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun isVpnUp(): Boolean = NetworkInterface.getByName("tun0") != null

    private fun shell(command: String) {
        instrumentation.uiAutomation.executeShellCommand(command).use {
            FileInputStream(it.fileDescriptor).readBytes()
        }
    }

    private fun eventually(condition: () -> Boolean): Boolean {
        val deadline = System.nanoTime() + 30_000_000_000
        while (System.nanoTime() < deadline) {
            if (condition()) return true
            Thread.sleep(250)
        }
        return false
    }

    private companion object {
        const val PAGE_BYTES = 8_000_000
        const val TIMEOUT_MS = 10_000
    }
}
