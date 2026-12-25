package app.dropdpi.data

/**
 * Public DNS resolver presets. These are DNS endpoints, not VPN/proxy servers.
 * Availability and latency depend on the user's network and region.
 */
data class ResolverPreset(
    val id: String,
    val title: String,
    val provider: String,
    val protocol: String,
    val endpoint: String,
    val description: String
)

object ResolverCatalog {
    val presets = listOf(
        ResolverPreset("cloudflare", "Cloudflare", "Cloudflare", "DoH", "https://cloudflare-dns.com/dns-query", "Public encrypted DNS"),
        ResolverPreset("google", "Google Public DNS", "Google", "DoH", "https://dns.google/dns-query", "Public encrypted DNS"),
        ResolverPreset("quad9-secure", "Quad9 Secure", "Quad9", "DoH", "https://dns.quad9.net/dns-query", "Threat-blocking resolver"),
        ResolverPreset("quad9-no-filter", "Quad9 Unfiltered", "Quad9", "DoH", "https://dns10.quad9.net/dns-query", "No threat-blocking list"),
        ResolverPreset("cloudflare-family", "Cloudflare Families", "Cloudflare", "DoH", "https://family.cloudflare-dns.com/dns-query", "Family-filtering resolver")
    )
}
