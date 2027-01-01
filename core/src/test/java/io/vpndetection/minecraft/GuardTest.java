package io.vpndetection.minecraft;

import io.vpndetection.VPNDetection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuardTest {
    private static final String VPN_IP = "45.83.91.1";
    private static final UUID PLAYER = UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");

    @TempDir
    Path dir;
    private StubApi api;
    private VPNDetection client;
    private final List<String> warnings = new CopyOnWriteArrayList<>();

    @BeforeEach
    void start() throws Exception {
        api = new StubApi();
        client = VPNDetection.builder().baseUrl(api.url()).httpClient(new UserAgentHttpClient("test/1")).build();
    }

    @AfterEach
    void stop() {
        client.close();
        api.close();
    }

    private Guard guard(String yaml, String bypass) throws Exception {
        List<String> problems = new ArrayList<>();
        Settings settings = Settings.parse(ConfigFile.parse(yaml), ConfigFile.defaults(), problems);
        assertEquals(List.of(), problems);
        Path file = dir.resolve("bypass.txt");
        Files.writeString(file, bypass);
        return new Guard(settings, Bypass.load(file, problems), client, settings.apiKey != null, warnings::add);
    }

    private Verdict check(Guard guard, String ip) throws Exception {
        return guard.check("Notch", PLAYER, InetAddress.getByName(ip));
    }

    @Test
    void theShippedDefaultsBlockAVpnWithNoKey() throws Exception {
        api.answer("/" + VPN_IP, Answers.keyless(VPN_IP, true));
        Verdict verdict = check(guard("", ""), VPN_IP);
        assertEquals(Action.BLOCK, verdict.action());
        assertEquals("VPN", verdict.reason());
    }

    @Test
    void aCheckThePlanDoesNotAnswerIsReportedOnceAndNeverMatches() throws Exception {
        api.answer("/" + VPN_IP, Answers.keyless(VPN_IP, false));
        Verdict verdict = check(guard("checks: {proxy: block}", ""), VPN_IP);
        assertEquals(Action.ALLOW, verdict.action());
        assertTrue(warnings.stream().anyMatch(w -> w.startsWith("checks.proxy is block")
                && w.contains("a paid plan that includes it")),
                warnings.toString());
        assertFalse(warnings.stream().anyMatch(w -> w.startsWith("checks.tor")), warnings.toString());
    }

    @Test
    void anAnswerWithNoKeyIsNeverHostingThoughItsNetworkIsTypedSo() throws Exception {
        String ip = "146.70.116.130";
        api.answer("/" + ip, Answers.keyless(ip, false, false, Answers.LOCATION_AT, Answers.ASN_M247));
        Verdict verdict = check(guard("checks: {vpn: block, hosting: alert, proxy: allow}", ""), ip);
        assertEquals(Action.ALLOW, verdict.action());
        assertEquals(List.of("checks.hosting is alert, but it needs a paid plan (run /vpnd login to sign in), so it "
                + "never matches."), warnings);
    }

    @Test
    void theShippedDefaultsLetARelayOnAHostingNetworkIn() throws Exception {
        String ip = "104.28.60.1";
        api.answer("/" + ip, Answers.keylessRelay(ip));
        assertEquals(Action.ALLOW, check(guard("", ""), ip).action());
    }

    @Test
    void aRelayThatAlsoAnswersHostingIsJudgedAsARelayAlone() throws Exception {
        String ip = "104.28.60.1";
        api.answer("/" + ip, Answers.paidRelay(ip));
        assertEquals(Action.ALLOW,
                check(guard("api-key: \"vd_test_0123456789abcdef\"\nchecks: {hosting: block, relay: allow}", ""), ip).action());
        Verdict verdict = check(guard("api-key: \"vd_test_0123456789abcdef\"\nchecks: {hosting: alert, relay: block}", ""), ip);
        assertEquals(Action.BLOCK, verdict.action());
        assertEquals(List.of("privacy relay (cloudflare_warp)"), verdict.reasons());
    }

    @Test
    void aRelayAlsoSeenInAProxyPoolIsJudgedAsARelayAlone() throws Exception {
        String ip = "146.75.128.1";
        api.answer("/" + ip, Answers.paidRelay(ip).replace("\"is_resproxy\":false", "\"is_resproxy\":true")
                .replace("\"is_ispproxy\":false", "\"is_ispproxy\":true"));
        String key = "api-key: \"vd_test_0123456789abcdef\"\n";
        assertEquals(Action.ALLOW,
                check(guard(key + "checks: {proxy: block, ispproxy: block, relay: allow}", ""), ip).action());
        assertEquals(List.of("privacy relay (cloudflare_warp)"),
                check(guard(key + "checks: {proxy: block, ispproxy: block, relay: block}", ""), ip).reasons());
    }

    @Test
    void aProxyOnAPhoneNetworkAlertsWhereItWouldBlock() throws Exception {
        String ip = "172.58.0.1";
        String key = "api-key: \"vd_test_0123456789abcdef\"\n";
        api.answer("/" + ip, Answers.phone(ip).replace("\"is_mobproxy\":false", "\"is_mobproxy\":true"));
        Verdict verdict = check(guard(key, ""), ip);
        assertEquals(Action.ALERT, verdict.action());
        assertEquals(List.of("mobile proxy"), verdict.reasons());
        assertEquals(Action.BLOCK, check(guard(key + "block-phone-proxies: true", ""), ip).action());
        assertEquals(Action.ALLOW, check(guard(key + "checks: {proxy: allow}", ""), ip).action());
    }

    @Test
    void aPublicProxyOnAPhoneNetworkAlertsAsAPhonesOwnDoes() throws Exception {
        String ip = "172.58.0.5";
        String key = "api-key: \"vd_test_0123456789abcdef\"\n";
        api.answer("/" + ip, Answers.phone(ip).replace("\"is_pubproxy\":false", "\"is_pubproxy\":true"));
        Verdict verdict = check(guard(key, ""), ip);
        assertEquals(Action.ALERT, verdict.action());
        assertEquals(List.of("public proxy"), verdict.reasons());
        assertEquals(Action.BLOCK, check(guard(key + "block-phone-proxies: true", ""), ip).action());
    }

    @Test
    void aPhoneNetworkSoftensWhatAPhoneCanBeAlone() throws Exception {
        String key = "api-key: \"vd_test_0123456789abcdef\"\n";
        String isp = "172.58.0.2";
        api.answer("/" + isp, Answers.phone(isp).replace("\"is_ispproxy\":false", "\"is_ispproxy\":true"));
        assertEquals(Action.BLOCK, check(guard(key + "checks: {ispproxy: block}", ""), isp).action());
        String server = "172.58.0.4";
        api.answer("/" + server, Answers.phone(server).replace("\"is_dcproxy\":false", "\"is_dcproxy\":true"));
        assertEquals(Action.BLOCK, check(guard(key, ""), server).action());
        String vpn = "172.58.0.3";
        api.answer("/" + vpn, Answers.phone(vpn).replace("\"is_vpn\":false", "\"is_vpn\":true"));
        assertEquals(Action.BLOCK, check(guard(key, ""), vpn).action());
    }

    @Test
    void aKeyFromTheEnvironmentIsNotToldToSignIn() throws Exception {
        String ip = "177.0.0.9";
        api.answer("/" + ip, Answers.keyless(ip, false));
        List<String> problems = new ArrayList<>();
        Settings settings = Settings.parse(ConfigFile.parse(
                "checks: {vpn: allow, tor: allow, hosting: allow, proxy: block, relay: allow}"), ConfigFile.defaults(), problems);
        Path file = dir.resolve("bypass.txt");
        Files.writeString(file, "");
        check(new Guard(settings, Bypass.load(file, problems), client, true, warnings::add), ip);
        assertEquals(List.of("checks.proxy is block, but your key's answer doesn't carry it, and it needs a paid plan "
                + "that includes it, so it never matches."), warnings);
    }

    @Test
    void aCappedAnswerIsAFailedLookupOpenOrUnderFailClosed() throws Exception {
        String ip = "146.70.116.130";
        api.answer("/" + ip, Answers.capped(Answers.keyless(ip, false, true, Answers.LOCATION_AT, Answers.ASN_M247), true));
        Verdict open = check(guard("api-key: \"vd_test_0123456789abcdef\"\nchecks: {tor: block}", ""), ip);
        assertEquals(Action.ALLOW, open.action());
        assertTrue(open.error().isPresent());
        Verdict closed = check(guard("api-key: \"vd_test_0123456789abcdef\"\nchecks: {tor: block}\nfail-closed: true", ""), ip);
        assertEquals(Action.BLOCK, closed.action());
        assertEquals(List.of("lookup failed"), closed.reasons());
    }

    @Test
    void aFreeKeyWithinTheDaysFullAnswersIsAnsweredInFull() throws Exception {
        api.answer("/" + VPN_IP, Answers.capped(Answers.paid(VPN_IP), false));
        Verdict verdict = check(guard("checks: {vpn: alert, hosting: block, proxy: block}", ""), VPN_IP);
        assertEquals(Action.BLOCK, verdict.action());
        assertEquals(List.of("hosting (ovh)", "residential proxy (brightdata)"), verdict.reasons());
    }

    @Test
    void anIspProxyIsACheckOfItsOwnThatTheProxyCheckLeavesAlone() throws Exception {
        api.answer("/" + VPN_IP, Answers.ispProxy(VPN_IP));
        assertEquals(Action.ALLOW, check(guard("checks: {proxy: block}", ""), VPN_IP).action());
        Verdict verdict = check(guard("checks: {ispproxy: block}", ""), VPN_IP);
        assertEquals(Action.BLOCK, verdict.action());
        assertEquals(List.of("ISP proxy (example)"), verdict.reasons());
    }

    @Test
    void aPaidPlanNamesEachProviderAndBlockingBeatsAlerting() throws Exception {
        api.answer("/" + VPN_IP, Answers.paid(VPN_IP));
        Verdict verdict = check(guard("checks: {vpn: alert, hosting: block, proxy: block}", ""), VPN_IP);
        assertEquals(Action.BLOCK, verdict.action());
        assertEquals(List.of("hosting (ovh)", "residential proxy (brightdata)"), verdict.reasons());
        assertFalse(verdict.country());
    }

    @Test
    void countriesRefuseByBlockListAndByAllowList() throws Exception {
        String ip = "177.1.2.3";
        api.answer("/" + ip, Answers.keyless(ip, false, false, Answers.LOCATION_BR, Answers.ASN_ISP));
        Verdict blocked = check(guard("countries: {block: [br]}", ""), ip);
        assertEquals(Action.BLOCK, blocked.action());
        assertEquals("country (BR)", blocked.reason());
        assertTrue(blocked.country());

        Verdict notAllowed = check(guard("countries: {allow: [US, CA]}", ""), ip);
        assertEquals(Action.BLOCK, notAllowed.action());
        assertTrue(notAllowed.country());

        assertEquals(Action.ALLOW, check(guard("countries: {allow: [BR]}", ""), ip).action());
    }

    @Test
    void anAddressNoCountryCanBePlacedIsLetIn() throws Exception {
        String ip = "177.1.2.3";
        api.answer("/" + ip, Answers.keyless(ip, false, false, Answers.LOCATION_UNKNOWN, Answers.ASN_ISP));
        assertEquals(Action.ALLOW, check(guard("countries: {allow: [US]}", ""), ip).action());
    }

    @Test
    void countriesWorkWithNoKey() throws Exception {
        api.answer("/" + VPN_IP, Answers.keyless(VPN_IP, false));
        Verdict verdict = check(guard("countries: {block: [BR]}", ""), VPN_IP);
        assertEquals(Action.BLOCK, verdict.action());
        assertEquals("country (BR)", verdict.reason());
        assertFalse(warnings.stream().anyMatch(w -> w.startsWith("countries")), warnings.toString());
    }

    @Test
    void rulesMatchOnAnyFieldTheSdkMatchesOn() throws Exception {
        api.answer("/" + VPN_IP, Answers.paid(VPN_IP));
        String yaml = """
                checks: {vpn: allow, tor: allow, hosting: allow, proxy: allow, relay: allow}
                rules:
                  - action: alert
                    reason: busy pool
                    match:
                      resproxy:
                        hits: {gte: 7}
                  - action: block
                    reason: M247
                    match:
                      asn: {asn: 9009}
                  - action: block
                    match:
                      location: {country: [DE, AT]}
                  - action: block
                    reason: never
                    match:
                      vpn: {provider: mullvad}
                """;
        Verdict verdict = check(guard(yaml, ""), VPN_IP);
        assertEquals(Action.BLOCK, verdict.action());
        assertEquals(List.of("M247", "rule #3"), verdict.reasons());
        assertEquals(List.of(), warnings);
    }

    @Test
    void aRuleNamingAMemberThePlanDoesNotServeIsReported() throws Exception {
        api.answer("/" + VPN_IP, Answers.keyless(VPN_IP, true));
        String yaml = """
                checks: {vpn: allow}
                rules:
                  - action: block
                    reason: proxies
                    match: {is_resproxy: true}
                """;
        assertEquals(Action.ALLOW, check(guard(yaml, ""), VPN_IP).action());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("'proxies' names is_resproxy")), warnings.toString());
    }

    @Test
    void aBypassedLoginIsNeverLookedUp() throws Exception {
        api.answer("/" + VPN_IP, Answers.keyless(VPN_IP, true));
        String[] lists = {"notch", PLAYER.toString(), PLAYER.toString().replace("-", ""), VPN_IP, "45.83.91.0/24"};
        for (String entry : lists) {
            Verdict verdict = check(guard("", entry + "  # a comment\n"), VPN_IP);
            assertTrue(verdict.isBypassed(), entry);
            assertEquals(Action.ALLOW, verdict.action(), entry);
        }
        assertEquals(0, api.count("/" + VPN_IP));
        assertEquals(Action.BLOCK, check(guard("", "45.83.92.0/24\nJeb_\n"), VPN_IP).action());
    }

    @Test
    void aFailedLookupLetsThePlayerInUnlessFailClosed() throws Exception {
        api.route("/" + VPN_IP, request -> new StubApi.Answer(500, "{\"error\":\"lookup failed\"}", 0));
        Verdict open = check(guard("", ""), VPN_IP);
        assertEquals(Action.ALLOW, open.action());
        assertTrue(open.error().isPresent());

        Verdict closed = check(guard("fail-closed: true", ""), VPN_IP);
        assertEquals(Action.BLOCK, closed.action());
        assertTrue(closed.error().isPresent());
    }

    @Test
    void aPrivateAddressIsLetInWithoutALookupAndReportedOnce() throws Exception {
        Guard guard = guard("", "");
        assertEquals(Action.ALLOW, check(guard, "10.0.0.7").action());
        assertEquals(Action.ALLOW, check(guard, "::ffff:192.168.1.20").action());
        assertTrue(api.requests.isEmpty());
        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("10.0.0.7, a private address"), warnings.toString());
    }

    @Test
    void playersJoiningTogetherFromOneAddressShareOneLookup() throws Exception {
        api.route("/" + VPN_IP, request -> new StubApi.Answer(200, Answers.keyless(VPN_IP, true), 300));
        Guard guard = guard("", "");
        int players = 8;
        ExecutorService pool = Executors.newFixedThreadPool(players);
        CountDownLatch start = new CountDownLatch(1);
        List<CompletableFuture<Verdict>> verdicts = new ArrayList<>();
        for (int i = 0; i < players; i++) {
            UUID uuid = UUID.randomUUID();
            verdicts.add(CompletableFuture.supplyAsync(() -> {
                try {
                    start.await();
                    return guard.check("bot", uuid, InetAddress.getByName(VPN_IP));
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }, pool));
        }
        start.countDown();
        for (CompletableFuture<Verdict> verdict : verdicts) {
            assertEquals(Action.BLOCK, verdict.get().action());
        }
        pool.shutdown();
        assertEquals(1, api.count("/" + VPN_IP));
        // The next login from it is answered from the cache.
        assertEquals(Action.BLOCK, check(guard, VPN_IP).action());
        assertEquals(1, api.count("/" + VPN_IP));
    }

    @Test
    void aPrefetchIsTheLookupTheLoginThenUses() throws Exception {
        api.route("/" + VPN_IP, request -> new StubApi.Answer(200, Answers.keyless(VPN_IP, true), 300));
        Guard guard = guard("", "");
        guard.prefetch("Alex", InetAddress.getByName(VPN_IP));
        assertEquals(Action.BLOCK, check(guard, VPN_IP).action());
        assertEquals(1, api.count("/" + VPN_IP));
    }

    @Test
    void aNameInTheBypassListIsNotLookedUpAheadOfItsLogin() throws Exception {
        api.answer("/" + VPN_IP, Answers.keyless(VPN_IP, true));
        InetAddress address = InetAddress.getByName(VPN_IP);
        Guard guard = guard("", "notch");
        guard.prefetch("Notch", address);
        assertEquals(Action.ALLOW, guard.check("Notch", PLAYER, address).action());
        assertEquals(0, api.count("/" + VPN_IP));
        // Alex, from the same address, is judged as ever.
        guard.prefetch("Alex", address);
        assertEquals(Action.BLOCK, guard.check("Alex", UUID.randomUUID(), address).action());
        assertEquals(1, api.count("/" + VPN_IP));
    }

    @Test
    void everyLookupNamesThePluginInItsUserAgent() throws Exception {
        api.answer("/" + VPN_IP, Answers.keyless(VPN_IP, false));
        check(guard("", ""), VPN_IP);
        assertEquals("test/1", api.requests.get(0).header("User-Agent"));
    }
}
