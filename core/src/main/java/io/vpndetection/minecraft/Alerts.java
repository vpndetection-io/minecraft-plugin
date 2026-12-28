package io.vpndetection.minecraft;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/**
 * What staff are told about logins, and the console's line for each.
 *
 * <p>Throttled, because the moment this matters most is a bot flood: a player retrying is told of
 * once in ten minutes, and at most {@value #BURST} lines go out per ten seconds in all, with whatever
 * that holds back summed up in one line once the ten seconds are over.
 */
final class Alerts {
    static final int BURST = 5;
    /** How many players let in from one address are named in ten minutes: a bot can join under any name. */
    static final int NAMED = 5;
    /** How many of an address's players are remembered, so that names made up in a flood take no more room. */
    private static final int REMEMBERED = 100;
    private static final Duration AGAIN = Duration.ofMinutes(10);
    private static final Duration WINDOW = Duration.ofSeconds(10);
    private static final String PREFIX = "&8[&3VPNDetection&8] ";
    private static final String TAG = "[VPNDetection] ";

    private final Platform platform;
    private final ScheduledExecutorService timer;
    private final LongSupplier nanos;
    private final Cache<String, Boolean> refused = Caffeine.newBuilder().expireAfterWrite(AGAIN).maximumSize(10_000).build();
    private final Cache<String, Crowd> crowds = Caffeine.newBuilder().expireAfterWrite(AGAIN).maximumSize(10_000).build();
    private long windowStart;
    private int sent;
    private int held;

    Alerts(Platform platform, ScheduledExecutorService timer, LongSupplier nanos) {
        this.platform = platform;
        this.timer = timer;
        this.nanos = nanos;
        this.windowStart = nanos.getAsLong();
    }

    /** Tells staff about a login refused from {@code address}, once whatever names are tried from it. */
    void refused(String address, String text) {
        if (refused.asMap().putIfAbsent(address, Boolean.TRUE) == null) {
            login(text);
        }
    }

    /** Tells staff about {@code player}, let in from {@code address}, which a crowd can share. */
    void letIn(String address, String player, String text) {
        Crowd crowd = crowds.get(address, a -> new Crowd());
        synchronized (crowd) {
            if (crowd.players.contains(player)) {
                return;
            }
            if (crowd.players.size() < REMEMBERED) {
                crowd.players.add(player);
            }
            if (crowd.named < NAMED) {
                // A line the ten seconds had no room for named nobody.
                crowd.named += login(text) ? 1 : 0;
            } else if (crowd.announced) {
                // Unnamed, and still in the count that a flood ends with.
                synchronized (this) {
                    hold();
                }
            } else {
                // Said again for the next player where the ten seconds had no line left for it.
                crowd.announced = login(Text.colorize(PREFIX + "&7More players are joining from &f" + address
                        + "&7. They go unnamed for up to ten minutes."));
            }
        }
    }

    /** Whether the line went out, rather than into the count. */
    private boolean login(String text) {
        synchronized (this) {
            openWindow();
            if (sent >= BURST) {
                hold();
                return false;
            }
            sent++;
        }
        deliver(text);
        return true;
    }

    private void openWindow() {
        long now = nanos.getAsLong();
        if (now - windowStart >= WINDOW.toNanos()) {
            windowStart = now;
            sent = 0;
        }
    }

    private void hold() {
        openWindow();
        if (held++ == 0) {
            long left = WINDOW.toNanos() - (nanos.getAsLong() - windowStart);
            timer.schedule(this::summarize, left, TimeUnit.NANOSECONDS);
        }
    }

    /** Tells staff something about the plugin itself, unthrottled, with the plugin's prefix. */
    void notice(String text) {
        deliver(Text.colorize(PREFIX) + text);
    }

    private void summarize() {
        int count;
        synchronized (this) {
            count = held;
            held = 0;
        }
        if (count > 0) {
            notice(Text.colorize("&7... and " + count + " more " + (count == 1 ? "login" : "logins")
                    + " refused or flagged in the last ten seconds."));
        }
    }

    /** The players let in from one address: how many were named, and whether staff know that there are more. */
    private static final class Crowd {
        private final Set<String> players = new HashSet<>();
        private int named;
        private boolean announced;
    }

    // The console's logger names the plugin on every line already.
    private void deliver(String text) {
        platform.notify(Engine.ALERTS, text);
        String line = Text.plain(text);
        platform.info(line.startsWith(TAG) ? line.substring(TAG.length()) : line);
    }
}
