package io.vpndetection.minecraft;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlertsTest {
    private static final long SECOND = TimeUnit.SECONDS.toNanos(1);

    @TempDir
    Path dir;
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();

    @AfterEach
    void stop() {
        timer.shutdownNow();
    }

    @Test
    void aFloodIsToldInFiveLinesAndASum() throws Exception {
        FakePlatform platform = new FakePlatform(dir);
        long[] now = {0};
        Alerts alerts = new Alerts(platform, timer, () -> now[0]);
        for (int i = 0; i < Alerts.BURST; i++) {
            alerts.refused("203.0.113." + i, "line " + i);
        }
        // The rest arrive just before the ten seconds are over, so the sum is due at once.
        now[0] = 10 * SECOND - TimeUnit.MILLISECONDS.toNanos(20);
        alerts.refused("203.0.113.100", "held");
        alerts.refused("203.0.113.101", "held");
        assertEquals(Alerts.BURST, platform.notified.size());

        long deadline = System.nanoTime() + 5 * SECOND;
        while (platform.notified.size() == Alerts.BURST && System.nanoTime() < deadline) {
            Thread.sleep(10);
        }
        assertEquals(Alerts.BURST + 1, platform.notified.size());
        String sum = platform.notified.get(Alerts.BURST);
        assertTrue(sum.contains("and 2 more logins refused or flagged in the last ten seconds"), sum);

        now[0] = 11 * SECOND;
        alerts.refused("203.0.113.0", "the same address again, within ten minutes");
        alerts.refused("203.0.113.200", "a new one, in a new window");
        assertEquals(Alerts.BURST + 2, platform.notified.size());
        assertEquals(Engine.ALERTS + " a new one, in a new window", platform.notified.get(Alerts.BURST + 1));
    }

    @Test
    void playersLetInFromOneAddressAreNamedUpToFive() {
        FakePlatform platform = new FakePlatform(dir);
        long[] now = {0};
        Alerts alerts = new Alerts(platform, timer, () -> now[0]);
        for (int i = 0; i < 50; i++) {
            now[0] += 10 * SECOND;
            alerts.letIn("172.58.0.1", "Bot" + i, "line " + i);
        }
        assertEquals(Alerts.NAMED + 1, platform.notified.size(), platform.notified.toString());
        assertTrue(platform.notified.get(Alerts.NAMED).contains("More players are joining from"), platform.notified.toString());
        alerts.letIn("172.58.0.2", "Steve", "another address");
        assertEquals(Engine.ALERTS + " another address", platform.notified.get(Alerts.NAMED + 1));
    }

    @Test
    void aPlayerWhoseLineIsHeldBackIsNotOneOfTheNamed() throws Exception {
        FakePlatform platform = new FakePlatform(dir);
        long[] now = {0};
        Alerts alerts = new Alerts(platform, timer, () -> now[0]);
        for (int i = 0; i < Alerts.BURST; i++) {
            alerts.refused("203.0.113." + i, "refused " + i);
        }
        for (int i = 0; i < Alerts.NAMED; i++) {
            alerts.letIn("172.58.0.1", "Held" + i, "held " + i);
        }
        assertEquals(Alerts.BURST, platform.notified.size());

        now[0] = 11 * SECOND;
        alerts.letIn("172.58.0.1", "Steve", "Steve joined");
        assertEquals(Engine.ALERTS + " Steve joined", platform.notified.get(platform.notified.size() - 1));
    }

    @Test
    void aPlayerPastTheRememberedIsStillToldOfOnce() throws Exception {
        FakePlatform platform = new FakePlatform(dir);
        long[] now = {0};
        Alerts alerts = new Alerts(platform, timer, () -> now[0]);
        for (int i = 0; i < Alerts.BURST; i++) {
            alerts.refused("203.0.113." + i, "refused " + i);
        }
        for (int i = 0; i < Alerts.REMEMBERED; i++) {
            alerts.letIn("172.58.0.1", "Held" + i, "held " + i);
        }
        now[0] = 11 * SECOND;
        alerts.letIn("172.58.0.1", "Steve", "Steve joined");
        alerts.letIn("172.58.0.1", "Steve", "Steve joined");
        assertEquals(1, platform.notified.stream().filter(line -> line.endsWith(" Steve joined")).count());
    }

    @Test
    void madeUpNamesDoNotPushOutAPlayerStaffWereToldOf() throws Exception {
        FakePlatform platform = new FakePlatform(dir);
        long[] now = {0};
        Alerts alerts = new Alerts(platform, timer, () -> now[0]);
        alerts.letIn("172.58.0.1", "Steve", "Steve joined");
        for (int i = 1; i < Alerts.BURST; i++) {
            alerts.refused("203.0.113." + i, "refused " + i);
        }
        for (int i = 0; i < 2 * Alerts.REMEMBERED; i++) {
            alerts.letIn("172.58.0.1", "Bot" + i, "bot " + i);
        }
        now[0] = 120 * SECOND;
        alerts.letIn("172.58.0.1", "Steve", "Steve joined");
        assertEquals(1, platform.notified.stream().filter(line -> line.endsWith(" Steve joined")).count());
    }

    @Test
    void aFloodWhileThePlayersLineIsOnItsWayDoesNotForgetThem() throws Exception {
        FakePlatform platform = new FakePlatform(dir);
        long[] now = {0};
        Alerts alerts = new Alerts(platform, timer, () -> now[0]);
        // Steve's is the last line these ten seconds have room for, so no made-up name takes one.
        for (int i = 1; i < Alerts.BURST; i++) {
            alerts.refused("203.0.113." + i, "refused " + i);
        }
        platform.onNotify = () -> {
            platform.onNotify = () -> { };
            for (int i = 0; i < 2 * Alerts.REMEMBERED; i++) {
                alerts.letIn("172.58.0.1", "Bot" + i, "bot " + i);
            }
        };
        alerts.letIn("172.58.0.1", "Steve", "Steve joined");
        now[0] = 120 * SECOND;
        alerts.letIn("172.58.0.1", "Steve", "Steve joined");
        assertEquals(1, platform.notified.stream().filter(line -> line.endsWith(" Steve joined")).count());
    }

    @Test
    void aPlayerBackWhileTheirLineIsOnItsWayThroughAFloodIsToldOfOnce() throws Exception {
        FakePlatform platform = new FakePlatform(dir);
        long[] now = {0};
        Alerts alerts = new Alerts(platform, timer, () -> now[0]);
        // Steve's is the last line these ten seconds have room for, so no made-up name takes one.
        for (int i = 1; i < Alerts.BURST; i++) {
            alerts.refused("203.0.113." + i, "refused " + i);
        }
        Thread back = new Thread(() -> alerts.letIn("172.58.0.1", "Steve", "Steve joined"));
        platform.onNotify = () -> {
            platform.onNotify = () -> { };
            for (int i = 0; i < 2 * Alerts.REMEMBERED; i++) {
                alerts.letIn("172.58.0.1", "Bot" + i, "bot");
            }
            now[0] = 20 * SECOND;
            back.start();
            while (back.getState() != Thread.State.BLOCKED && back.isAlive()) {
                Thread.onSpinWait();
            }
        };
        alerts.letIn("172.58.0.1", "Steve", "Steve joined");
        back.join();
        assertEquals(1, platform.notified.stream().filter(line -> line.endsWith(" Steve joined")).count());
    }

    @Test
    void aPlayersTenMinutesAreTheirOwn() throws Exception {
        FakePlatform platform = new FakePlatform(dir);
        long[] now = {0};
        Alerts alerts = new Alerts(platform, timer, () -> now[0]);
        alerts.letIn("172.58.0.1", "Alice", "Alice joined");
        now[0] = 595 * SECOND;
        alerts.letIn("172.58.0.1", "Steve", "Steve joined");
        now[0] = 606 * SECOND;
        alerts.letIn("172.58.0.1", "Steve", "Steve joined");
        assertEquals(2, platform.notified.size());

        now[0] = 1196 * SECOND;
        alerts.letIn("172.58.0.1", "Steve", "Steve joined");
        assertEquals(3, platform.notified.size());
    }

    @Test
    void madeUpNamesFromOneAddressPushNothingElseOutOfMemory() throws Exception {
        FakePlatform platform = new FakePlatform(dir);
        long[] now = {0};
        Alerts alerts = new Alerts(platform, timer, () -> now[0]);
        for (int i = 0; i < 20_000; i++) {
            alerts.letIn("172.58.0.1", "Bot" + i, "bot");
        }
        now[0] = 11 * SECOND;
        alerts.refused("203.0.113.1", "refused");
        for (int i = 20_000; i < 40_000; i++) {
            alerts.letIn("172.58.0.1", "Bot" + i, "bot");
        }
        now[0] = 22 * SECOND;
        int before = platform.notified.size();
        alerts.refused("203.0.113.1", "refused again");
        assertEquals(before, platform.notified.size(), "the same address again, within ten minutes");
    }

    @Test
    void aFloodFromOneAddressIsCountedAndThenSaidToGoOn() throws Exception {
        FakePlatform platform = new FakePlatform(dir);
        long[] now = {10 * SECOND - TimeUnit.MILLISECONDS.toNanos(20)};
        Alerts alerts = new Alerts(platform, timer, () -> now[0]);
        now[0] = 2 * now[0];
        for (int i = 0; i < 50; i++) {
            alerts.letIn("172.58.0.1", "Bot" + i, "line " + i);
        }
        assertEquals(Alerts.BURST, platform.notified.size(), platform.notified.toString());
        long deadline = System.nanoTime() + 5 * SECOND;
        while (platform.notified.size() == Alerts.BURST && System.nanoTime() < deadline) {
            Thread.sleep(10);
        }
        String sum = platform.notified.get(Alerts.BURST);
        assertTrue(sum.contains("and 45 more logins refused or flagged in the last ten seconds"), sum);

        now[0] += 11 * SECOND;
        alerts.letIn("172.58.0.1", "Bot50", "line 50");
        assertTrue(platform.notified.get(Alerts.BURST + 1).contains("More players are joining from"), platform.notified.toString());
    }
}
