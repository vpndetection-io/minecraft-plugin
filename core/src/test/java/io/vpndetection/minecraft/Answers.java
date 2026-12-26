package io.vpndetection.minecraft;

/** Lookup answers in the shape each plan is served, as the API documents them. */
final class Answers {
    private Answers() {}

    static final String LOCATION_AT = "{\"continent\":\"EU\",\"continent_name\":\"Europe\",\"country\":\"AT\","
            + "\"country_name\":\"Austria\",\"timezone\":\"Europe/Vienna\",\"currency_code\":\"EUR\","
            + "\"currency_name\":\"Euro\",\"currency_symbol\":\"E\",\"flag_emoji\":\"\",\"flag_unicode\":\"\"}";
    static final String LOCATION_BR = "{\"continent\":\"SA\",\"continent_name\":\"South America\",\"country\":\"BR\","
            + "\"country_name\":\"Brazil\",\"timezone\":\"America/Sao_Paulo\",\"currency_code\":\"BRL\","
            + "\"currency_name\":\"Real\",\"currency_symbol\":\"R$\",\"flag_emoji\":\"\",\"flag_unicode\":\"\"}";
    static final String LOCATION_UNKNOWN = "{\"continent\":\"\",\"continent_name\":\"\",\"country\":\"\","
            + "\"country_name\":\"\",\"timezone\":\"\",\"currency_code\":\"\",\"currency_name\":\"\","
            + "\"currency_symbol\":\"\",\"flag_emoji\":\"\",\"flag_unicode\":\"\"}";
    static final String ASN_M247 = "{\"asn\":9009,\"name\":\"M247 Europe SRL\",\"domain\":\"m247global.com\","
            + "\"type\":\"hosting\",\"prefix\":\"146.70.116.0/24\",\"country\":\"GB\",\"rpki_status\":\"valid\"}";
    static final String ASN_CLOUDFLARE = "{\"asn\":13335,\"name\":\"Cloudflare, Inc.\",\"domain\":\"cloudflare.com\","
            + "\"type\":\"hosting\",\"prefix\":\"104.28.0.0/16\",\"country\":\"US\",\"rpki_status\":\"valid\"}";
    static final String ASN_ISP = "{\"asn\":28573,\"name\":\"Claro NXT\",\"domain\":\"claro.com.br\","
            + "\"type\":\"isp\",\"prefix\":\"177.0.0.0/14\",\"country\":\"BR\",\"rpki_status\":\"valid\"}";

    /** No key: the VPN, Tor and relay flags, where the address is and the network announcing it. */
    static String keyless(String ip, boolean vpn, boolean tor, String location, String asn) {
        return "{\"ip\":\"" + ip + "\",\"is_vpn\":" + vpn + ",\"is_relay\":false,\"is_tor\":" + tor
                + ",\"relay\":{},\"tor\":" + (tor ? "{\"provider\":\"\",\"confidence\":\"high\",\"last_seen\":\"2026-10-20\"}" : "{}")
                + ",\"location\":" + location + ",\"asn\":" + asn + "}";
    }

    /** No key: a Cloudflare WARP exit, a relay on a network typed hosting. */
    static String keylessRelay(String ip) {
        return "{\"ip\":\"" + ip + "\",\"is_vpn\":false,\"is_relay\":true,\"is_tor\":false,"
                + "\"relay\":{\"provider\":\"cloudflare_warp\",\"confidence\":\"high\",\"last_seen\":\"2026-11-13\"},"
                + "\"tor\":{},\"location\":" + LOCATION_AT + ",\"asn\":" + ASN_CLOUDFLARE + "}";
    }

    /** A paid plan: the same WARP exit, which answers is_hosting as well as is_relay. */
    static String paidRelay(String ip) {
        return "{\"ip\":\"" + ip + "\",\"is_vpn\":false,\"is_hosting\":true,\"is_relay\":true,\"is_tor\":false,"
                + "\"is_cdn\":false,\"is_resproxy\":false,\"is_dcproxy\":false,\"is_ispproxy\":false,\"is_mobproxy\":false,\"is_pubproxy\":false,"
                + "\"vpn\":{},\"hosting\":{\"provider\":\"cloudflare\",\"confidence\":\"high\",\"last_seen\":\"2026-11-13\"},"
                + "\"relay\":{\"provider\":\"cloudflare_warp\",\"confidence\":\"high\",\"last_seen\":\"2026-11-13\"},"
                + "\"tor\":{},\"cdn\":{},\"resproxy\":{},\"dcproxy\":{},\"ispproxy\":{},\"mobproxy\":{},\"pubproxy\":{},"
                + "\"location\":" + LOCATION_AT + ",\"asn\":" + ASN_CLOUDFLARE + "}";
    }

    /** No key, from a home connection in Brazil. */
    static String keyless(String ip, boolean vpn) {
        return keyless(ip, vpn, false, LOCATION_BR, ASN_ISP);
    }

    /**
     * A key on the free plan: the paid answer on the day's first lookups, the basics after. The API's basics
     * have no is_vpn and no AS type, which SDK 6.13.0 requires, so a test gives the answer with no key.
     */
    static String capped(String keylessOrPaid, boolean capped) {
        return keylessOrPaid.substring(0, keylessOrPaid.length() - 1) + ",\"cap_reached\":" + capped + "}";
    }

    /** A paid plan: every member, here a NordVPN exit in an OVH range also seen in a residential pool. */
    static String paid(String ip) {
        return "{\"ip\":\"" + ip + "\",\"is_vpn\":true,\"is_hosting\":true,\"is_relay\":false,\"is_tor\":false,"
                + "\"is_cdn\":false,\"is_resproxy\":true,\"is_dcproxy\":false,\"is_ispproxy\":false,\"is_mobproxy\":false,\"is_pubproxy\":false,"
                + "\"is_bot\":false,\"bot\":{},"
                + "\"vpn\":{\"provider\":\"nordvpn\",\"confidence\":\"high\",\"last_seen\":\"2026-10-20\"},"
                + "\"hosting\":{\"provider\":\"ovh\",\"confidence\":\"high\",\"last_seen\":\"2026-10-20\"},"
                + "\"relay\":{},\"tor\":{},\"cdn\":{},"
                + "\"resproxy\":{\"provider\":\"brightdata\",\"first_seen\":\"2026-08-01\",\"last_seen\":\"2026-10-20\","
                + "\"hits\":7,\"hits_days_pct\":42,\"providers_num\":2},"
                + "\"dcproxy\":{},\"ispproxy\":{},\"mobproxy\":{},\"pubproxy\":{},"
                + "\"location\":" + LOCATION_AT + ",\"asn\":" + ASN_M247 + "}";
    }

    /** A paid plan: an ISP proxy, a proxy server in a datacenter on an ISP's address space. */
    static String ispProxy(String ip) {
        return paidClean(ip, LOCATION_AT, ASN_ISP).replace("\"is_ispproxy\":false", "\"is_ispproxy\":true")
                .replace("\"ispproxy\":{}", "\"ispproxy\":{\"provider\":\"example\",\"provider_name\":\"Example\","
                        + "\"confidence\":\"high\",\"first_seen\":\"2026-11-20\",\"last_seen\":\"2026-12-04\"}");
    }

    /** A paid plan: a mobile carrier's address, with nothing else raised. */
    static String phone(String ip) {
        return paidClean(ip, LOCATION_AT, ASN_ISP).replace("\"is_bot\":false",
                "\"is_carrier\":true,\"carrier\":{},\"is_bot\":false");
    }

    /** A paid plan: a Googlebot address, which Google vouches for. */
    static String paidBot(String ip) {
        return paidClean(ip, LOCATION_AT, ASN_ISP).replace("\"is_bot\":false,\"bot\":{}",
                "\"is_bot\":true,\"bot\":{\"provider\":\"google\",\"provider_name\":\"Google\",\"verified\":true}");
    }

    /** A paid plan, an ordinary home connection: every flag false, every detail empty. */
    static String paidClean(String ip, String location, String asn) {
        return "{\"ip\":\"" + ip + "\",\"is_vpn\":false,\"is_hosting\":false,\"is_relay\":false,\"is_tor\":false,"
                + "\"is_cdn\":false,\"is_resproxy\":false,\"is_dcproxy\":false,\"is_ispproxy\":false,\"is_mobproxy\":false,\"is_pubproxy\":false,"
                + "\"is_bot\":false,\"bot\":{},"
                + "\"vpn\":{},\"hosting\":{},\"relay\":{},\"tor\":{},\"cdn\":{},\"resproxy\":{},\"dcproxy\":{},\"ispproxy\":{},"
                + "\"mobproxy\":{},\"pubproxy\":{},\"location\":" + location + ",\"asn\":" + asn + "}";
    }
}
