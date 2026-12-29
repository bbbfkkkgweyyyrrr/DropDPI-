package app.dropdpi

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder

/** One proxy server (VLESS, VMess or Trojan) ready to be used as an Xray outbound. */
data class ProxyServer(
    val name: String,
    val protocol: String,
    val host: String,
    val port: Int,
    val outbound: JSONObject
)

/**
 * Parses share links (vless://, vmess://, trojan://) into Xray outbounds and
 * builds the full Xray configuration that routes all TUN traffic through them.
 * Unsupported lines (hysteria2, ss, comments) are skipped, not treated as errors.
 */
object ServerParser {

    fun parseList(text: String): List<ProxyServer> =
        text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .mapNotNull { line -> runCatching { parseLine(line) }.getOrNull() }
            .toList()

    private fun parseLine(line: String): ProxyServer? = when {
        line.startsWith("vless://", ignoreCase = true) -> parseVless(line)
        line.startsWith("trojan://", ignoreCase = true) -> parseTrojan(line)
        line.startsWith("vmess://", ignoreCase = true) -> parseVmess(line)
        else -> null
    }

    /** Full Xray config: TUN inbound (from VpnService fd) -> proxy outbound. */
    fun buildXrayConfig(server: ProxyServer): JSONObject {
        val tun = JSONObject()
            .put("tag", "tun")
            .put("protocol", "tun")
            .put("settings", JSONObject().put("name", "xray0").put("mtu", 1500).put("userLevel", 0))
        val rule = JSONObject()
            .put("type", "field")
            .put("inboundTag", JSONArray().put("tun"))
            .put("outboundTag", "proxy")
        return JSONObject()
            .put("log", JSONObject().put("loglevel", "warning"))
            .put("inbounds", JSONArray().put(tun))
            .put("outbounds", JSONArray()
                .put(server.outbound)
                .put(JSONObject().put("tag", "direct").put("protocol", "freedom")))
            .put("routing", JSONObject()
                .put("domainStrategy", "AsIs")
                .put("rules", JSONArray().put(rule)))
    }

    // ---- VLESS -------------------------------------------------------------

    private fun parseVless(line: String): ProxyServer {
        val p = parseUri(line)
        val user = JSONObject().put("id", p.userInfo).put("encryption", "none")
        p.params["flow"]?.takeIf { it.isNotEmpty() }?.let { user.put("flow", it) }
        val settings = JSONObject().put("vnext", JSONArray().put(
            JSONObject().put("address", p.host).put("port", p.port)
                .put("users", JSONArray().put(user))))
        return ProxyServer(p.name, "vless", p.host, p.port,
            outbound("vless", settings, streamSettings(p.params, p.host)))
    }

    // ---- Trojan ------------------------------------------------------------

    private fun parseTrojan(line: String): ProxyServer {
        val p = parseUri(line)
        val settings = JSONObject().put("servers", JSONArray().put(
            JSONObject().put("address", p.host).put("port", p.port).put("password", p.userInfo)))
        return ProxyServer(p.name, "trojan", p.host, p.port,
            outbound("trojan", settings, streamSettings(p.params, p.host)))
    }

    // ---- VMess (base64 JSON body) -------------------------------------------

    private fun parseVmess(line: String): ProxyServer {
        val body = String(Base64.decode(line.removePrefix("vmess://").trim(), Base64.DEFAULT), Charsets.UTF_8)
        val j = JSONObject(body)
        val host = j.getString("add")
        val port = j.optString("port").toInt()
        val params = mapOf(
            "type" to j.optString("net", "tcp"),
            "security" to (if (j.optString("tls") == "tls") "tls" else ""),
            "sni" to j.optString("sni"),
            "host" to j.optString("host"),
            "path" to j.optString("path"),
            "fp" to j.optString("fp"),
            "alpn" to j.optString("alpn")
        )
        val user = JSONObject().put("id", j.getString("id"))
            .put("alterId", j.optInt("aid", 0)).put("security", "auto")
        val settings = JSONObject().put("vnext", JSONArray().put(
            JSONObject().put("address", host).put("port", port).put("users", JSONArray().put(user))))
        val name = j.optString("ps").ifBlank { host }
        return ProxyServer(name, "vmess", host, port,
            outbound("vmess", settings, streamSettings(params, host)))
    }

    // ---- shared helpers -----------------------------------------------------

    private class Parsed(
        val name: String, val userInfo: String, val host: String,
        val port: Int, val params: Map<String, String>
    )

    /** Manual parser: java.net.URI rejects some hosts that appear in public lists (e.g. underscores). */
    private fun parseUri(line: String): Parsed {
        val afterScheme = line.substringAfter("://")
        val name = decode(afterScheme.substringAfter('#', ""))
        val noFragment = afterScheme.substringBefore('#')
        val query = noFragment.substringAfter('?', "")
        val noQuery = noFragment.substringBefore('?')
        val userInfo = if (noQuery.contains('@')) decode(noQuery.substringBefore('@')) else ""
        val hostPort = noQuery.substringAfter('@')
        val (host, port) = if (hostPort.startsWith("[")) {
            hostPort.substringAfter('[').substringBefore(']') to
                hostPort.substringAfter("]:").toInt()
        } else {
            hostPort.substringBeforeLast(':') to hostPort.substringAfterLast(':').toInt()
        }
        val params = query.split('&').filter { it.contains('=') }.associate {
            decode(it.substringBefore('=')) to decode(it.substringAfter('='))
        }
        require(host.isNotEmpty()) { "empty host" }
        return Parsed(name.ifBlank { host }, userInfo, host, port, params)
    }

    private fun decode(s: String): String = URLDecoder.decode(s, "UTF-8")

    private fun outbound(protocol: String, settings: JSONObject, stream: JSONObject): JSONObject =
        JSONObject()
            .put("tag", "proxy")
            .put("protocol", protocol)
            .put("settings", settings)
            .put("streamSettings", stream)

    private fun isTrue(v: String?) = v == "1" || v.equals("true", ignoreCase = true)

    private fun streamSettings(q: Map<String, String>, defaultHost: String): JSONObject {
        val network = when (q["type"]?.lowercase()) {
            null, "", "tcp", "raw" -> "tcp"
            "ws" -> "ws"
            "grpc" -> "grpc"
            "xhttp", "splithttp" -> "xhttp"
            else -> throw IllegalArgumentException("unsupported transport ${q["type"]}")
        }
        val s = JSONObject().put("network", network)
        val sni = listOf(q["sni"], q["host"]).firstOrNull { !it.isNullOrEmpty() } ?: defaultHost
        val fingerprint = q["fp"]?.takeIf { it.isNotEmpty() } ?: "chrome"

        when (q["security"]?.lowercase()) {
            "tls" -> {
                s.put("security", "tls")
                val tls = JSONObject()
                    .put("serverName", sni)
                    .put("fingerprint", fingerprint)
                    .put("allowInsecure", isTrue(q["allowInsecure"]) || isTrue(q["insecure"]))
                q["alpn"]?.takeIf { it.isNotEmpty() }?.let { alpn ->
                    tls.put("alpn", JSONArray(alpn.split(',')))
                }
                s.put("tlsSettings", tls)
            }
            "reality" -> {
                s.put("security", "reality")
                s.put("realitySettings", JSONObject()
                    .put("serverName", sni)
                    .put("fingerprint", fingerprint)
                    .put("publicKey", q["pbk"].orEmpty())
                    .put("shortId", q["sid"].orEmpty())
                    .put("spiderX", q["spx"].orEmpty()))
            }
            else -> s.put("security", "none")
        }

        val path = q["path"]?.takeIf { it.isNotEmpty() } ?: "/"
        when (network) {
            "ws" -> s.put("wsSettings", JSONObject()
                .put("path", path)
                .put("headers", JSONObject().put("Host", sni)))
            "grpc" -> s.put("grpcSettings", JSONObject()
                .put("serviceName", q["serviceName"]?.takeIf { it.isNotEmpty() } ?: path))
            "xhttp" -> s.put("xhttpSettings", JSONObject()
                .put("path", path)
                .put("host", sni)
                .put("mode", q["mode"]?.takeIf { it.isNotEmpty() } ?: "auto"))
        }
        return s
    }
}
