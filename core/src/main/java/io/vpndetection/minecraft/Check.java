package io.vpndetection.minecraft;

import io.vpndetection.Result;
import io.vpndetection.model.ClassDetail;
import io.vpndetection.model.IspproxyDetail;
import io.vpndetection.model.ProxyDetail;
import io.vpndetection.model.VpnDetail;

import java.util.Locale;
import java.util.Optional;

/**
 * The five kinds of address config.yml's checks act on.
 *
 * <p>Each reads the answer through the SDK's own accessors, where an empty Optional means a member
 * the plan does not serve: {@link #served} says whether the check can work on this plan at all, so
 * a check that never could is reported once rather than silently never firing.
 */
public enum Check {
    VPN {
        @Override
        boolean served(Result result) {
            return result.isVpn().isPresent();
        }

        @Override
        Optional<String> match(Result result) {
            if (!result.isVpn().orElse(false)) {
                return Optional.empty();
            }
            return Optional.of(named("VPN", result.vpn().map(VpnDetail::getProvider)));
        }
    },
    TOR {
        @Override
        boolean served(Result result) {
            return result.isTor().isPresent();
        }

        @Override
        Optional<String> match(Result result) {
            return result.isTor().orElse(false) ? Optional.of("Tor") : Optional.empty();
        }
    },
    HOSTING {
        // A paid plan's: the network's type is a paid answer's too, so an
        // answer without is_hosting has nothing to judge hosting by. A privacy relay is judged by the
        // relay check alone, here and in both proxy checks: most addresses of iCloud Private Relay, WARP
        // and the company gateways are on hosting networks, and many are seen in proxy pools.
        @Override
        boolean served(Result result) {
            return result.isHosting().isPresent();
        }

        @Override
        Optional<String> match(Result result) {
            if (result.isRelay().orElse(false) || !result.isHosting().orElse(false)) {
                return Optional.empty();
            }
            return Optional.of(named("hosting", result.hosting().map(ClassDetail::getProvider)));
        }
    },
    PROXY {
        @Override
        boolean served(Result result) {
            return result.isResproxy().isPresent() || result.isDcproxy().isPresent()
                    || result.isMobproxy().isPresent() || result.isPubproxy().isPresent();
        }

        @Override
        Optional<String> match(Result result) {
            if (result.isRelay().orElse(false)) {
                return Optional.empty();
            }
            if (result.isResproxy().orElse(false)) {
                return Optional.of(named("residential proxy", result.resproxy().map(ProxyDetail::getProvider)));
            }
            if (result.isDcproxy().orElse(false)) {
                return Optional.of(named("datacenter proxy", result.dcproxy().map(ProxyDetail::getProvider)));
            }
            if (result.isMobproxy().orElse(false)) {
                return Optional.of(named("mobile proxy", result.mobproxy().map(ProxyDetail::getProvider)));
            }
            return result.isPubproxy().orElse(false) ? Optional.of("public proxy") : Optional.empty();
        }
    },
    ISPPROXY {
        // A check of its own, off by default: an ISP proxy sits on address space an internet service
        // provider registers, so a server may want it flagged rather than refused. A paid plan's.
        @Override
        boolean served(Result result) {
            return result.isIspproxy().isPresent();
        }

        @Override
        Optional<String> match(Result result) {
            if (result.isRelay().orElse(false) || !result.isIspproxy().orElse(false)) {
                return Optional.empty();
            }
            return Optional.of(named("ISP proxy", result.ispproxy().map(IspproxyDetail::getProvider)));
        }
    },
    RELAY {
        @Override
        boolean served(Result result) {
            return result.isRelay().isPresent();
        }

        @Override
        Optional<String> match(Result result) {
            if (!result.isRelay().orElse(false)) {
                return Optional.empty();
            }
            return Optional.of(named("privacy relay", result.relay().map(ClassDetail::getProvider)));
        }
    };

    /** The spelling config.yml uses. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The check config.yml calls {@code key}, or null. */
    static Check of(String key) {
        for (Check check : values()) {
            if (check.key().equals(key)) {
                return check;
            }
        }
        return null;
    }

    /** Whether the answer carries what this check reads. False means the plan does not serve it. */
    abstract boolean served(Result result);

    /** Why this check matches the answer, or empty when it does not. */
    abstract Optional<String> match(Result result);

    // "VPN (nordvpn)", or "VPN" where nobody is named: an unattributed range, or a plan that serves
    // the flag without its detail.
    private static String named(String what, Optional<String> who) {
        return who.filter(name -> !name.isBlank()).map(name -> what + " (" + name + ")").orElse(what);
    }
}
