# [<img src="https://s3.vpndetection.io/vpndetection-public/brand/mark.svg" alt="VPNDetection" height="28"/>](https://vpndetection.io/?utm_source=readme&utm_medium=referral&utm_campaign=minecraft-plugin) VPNDetection Minecraft Plugin

[![version](https://img.shields.io/github/v/release/vpndetection-io/minecraft-plugin)](CHANGELOG.md)
[![license](https://img.shields.io/github/license/vpndetection-io/minecraft-plugin)](LICENSE)

Keep banned players from coming back through a VPN: one jar that checks each address on join, for Paper, Spigot, Velocity and BungeeCord. It's the official [VPNDetection](https://vpndetection.io/?utm_source=readme&utm_medium=referral&utm_campaign=minecraft-plugin) plugin, and it can turn away Tor, proxies and rented servers full of bots as well, or let a player in and tell your staff.

## Getting Started

1. Put `VPNDetection-<version>.jar` from the [latest release](https://github.com/vpndetection-io/minecraft-plugin/releases/latest) or [SpigotMC](https://www.spigotmc.org/resources/vpndetection.141359/) in your server's `plugins` folder and restart. If you run a network, only Velocity or BungeeCord gets the jar. It meets each player once, while a server behind it may see nothing but the proxy's own address.
2. Type `vpnd login` in the console, without a slash, and open the link it prints. Log in there, or open a free account, and choose an API key. The plugin saves it and uses it at once.

That key recognizes VPNs, Tor and privacy relays. Without one the plugin runs too, but checks only some of the players for a VPN. When the player you banned yesterday comes back through NordVPN, they are turned away and the console says so:

```text
[VPNDetection] Refused Kestrel from 195.206.183.235: VPN
```

The server needs Java 17 or newer. The jar also runs on Purpur, Folia and other forks of Bukkit, on forks of BungeeCord, and on Velocity from 3.4. A key can also go into `api-key` in `config.yml` by hand, or into the environment as `VPNDETECTION_API_KEY`.

## Tell the player why, and let your regulars by

Somebody who is refused reads "You can't join from this connection: VPN. Turn off your VPN or proxy and join again." That is `messages.kick`. Add your Discord or a mail address to it, because sooner or later it stops somebody who plays from a dorm that only works with a VPN. For a player like that:

```console
/vpnd bypass add Kestrel
```

A name is all you have while they can't get in. Once they are online, run it again and the plugin keeps their UUID, which survives a change of name. You can also put an address or a range such as `203.0.113.0/24` there, and `/vpnd bypass remove` takes any of it back. The list is `bypass.txt`, beside `config.yml`. If your server runs in offline mode, only use addresses, since anybody can join under any name.

Every message takes `&` colors, `&#rrggbb`, and `{player}`, `{ip}`, `{country}` and `{reason}`. `kick-country` is for players refused by country, and an empty `alert` or `blocked` keeps that line out of the chat and the console.

## Decide check by check

Under `checks` in `config.yml`, `block` refuses a player, `alert` lets them in and tells your staff, and `allow` does nothing. After an edit, run `/vpnd reload`.

| Check | Who joins from there | At first | Your key |
| --- | --- | --- | --- |
| `vpn` | players on a VPN service | `block` | a free key |
| `tor` | players on Tor | `block` | a free key |
| `relay` | players on iCloud Private Relay or Cloudflare WARP, or in an office behind a company gateway | `allow` | a free key |
| `hosting` | bots on rented servers, and people who run a VPN of their own on one | `block` | a paid plan |
| `proxy` | residential, mobile, datacenter and public proxies | `block` | a paid plan that includes it |
| `ispproxy` | proxies in a datacenter, on addresses that look like a home's | `allow` | a paid plan that includes it |

A check that your key can't answer catches nobody, and the console mentions it once. [Pricing](https://vpndetection.io/pricing?utm_source=readme&utm_medium=referral&utm_campaign=minecraft-plugin) says which paid plan answers which. A paid plan also names the service in your messages, as in `VPN (nordvpn)`.

**On a phone network, a residential, mobile or public proxy is an alert even where `proxy` is on `block`.** Phone networks put thousands of people behind one address, and when one of them runs a proxy app or a public proxy, everybody on the address counts as a proxy. So a player on their phone's own network gets in and your staff hear about it. So does a player on a proxy that really runs on somebody's phone. If that is where your trouble comes from, set `block-phone-proxies: true`, and everybody on such an address is refused. A datacenter proxy is a server, so `proxy` on `block` refuses one on any network.

Players on iCloud Private Relay or WARP are judged by `relay` alone, whatever else their address is marked as. There's more in [relays and phone networks](https://docs.vpndetection.io/guides/relays?utm_source=readme&utm_medium=referral&utm_campaign=minecraft-plugin).

Staff see alerts if they have the permission `vpndetection.alerts`. On Paper, Spigot and their forks operators have it from the start, while on Velocity and BungeeCord nobody does until you grant it. A player who keeps retrying is mentioned once in ten minutes, as is an address that tries one name after another and is refused each time. When more than five players get in from one flagged address, the alerts say so and stop naming them for a while. A bot flood gets five lines in ten seconds and then a count.

### Countries

List two-letter codes to refuse in `block`, or fill `allow` with the only ones you want. Any key answers this, and a player whose country isn't known gets in.

```yaml
countries:
  block: []
  allow: [SE, NO, DK, FI]
```

### Rules of your own

A rule blocks or alerts on anything in [the API's answer](https://docs.vpndetection.io/api/lookup/lookupIp?utm_source=readme&utm_medium=referral&utm_campaign=minecraft-plugin), written in the same shape:

```yaml
rules:
  - action: block
    reason: the network the raid came from
    match:
      asn:
        asn: 24940
  - action: alert
    reason: on a proxy most days
    match:
      resproxy:
        hits_days_pct: {gte: 50}
```

Everything a rule names has to hold. A list means any of its entries, and a number takes `gte`, `gt`, `lte` or `lt`. `false` is skipped, so a rule can't say "unless". The first of these works with any key. The second needs one that answers a proxy's details, and the console tells you once if yours doesn't.

## Commands

In chat all of them need `vpndetection.admin`, which operators on Paper and Spigot have. The console needs no permission, but leave out the slash there, since Velocity and BungeeCord don't know the command with one. `vpndetection` works in place of `vpnd`.

| Command | What you get |
| --- | --- |
| `/vpnd check <player\|address>` | what your key says about an address, and what a player from there would meet. Try it on your own before you change a check |
| `/vpnd status` | how many logins were checked, refused and flagged since the start, your plan and what is left of it |
| `/vpnd login` | an API key, saved in `config.yml` |
| `/vpnd bypass add\|remove <player\|address\|range>`, `/vpnd bypass list` | the players and addresses that are never checked |
| `/vpnd reload` | `config.yml` and `bypass.txt`, read again |

## When no answer comes

The player gets in. A login waits 2.5 seconds at most, and on a proxy hardly at all, since the lookup starts while the player is still signing in. The console says that players are getting in unchecked: a warning when the key is refused or our API is out of reach, and an error, once an hour and to your staff as well, when your organization's [quota](https://docs.vpndetection.io/api/rate-limits?utm_source=readme&utm_medium=referral&utm_campaign=minecraft-plugin#past-your-quota) is used.

`fail-closed: true` refuses them all instead, with `messages.failed`. That's for the night of a raid, because with it nobody can join once the quota is used.

## What it sends

The player's address goes to `api.vpndetection.io` with your key. Their name and UUID don't. The request also names the plugin's version and your server software. The answer stays in memory for an hour (`cache-minutes`), so somebody who reconnects ten times costs one lookup. A private address costs none, and neither does an address in `bypass.txt`. A player listed there by name isn't looked up either, except on Velocity and BungeeCord, where the lookup has begun before the plugin checks the name. What we do with an address is in our [privacy policy](https://vpndetection.io/privacy?utm_source=readme&utm_medium=referral&utm_campaign=minecraft-plugin), and support@vpndetection.io answers the rest.

## Building

`./scripts/mvn.sh verify` builds and tests the jar in Docker and leaves it in `dist/target/`. `./e2e/run.sh` then starts real Paper, Folia, Velocity and BungeeCord servers and joins them.

## Other Libraries

There are official VPNDetection client libraries available for many languages including PHP, Python, Go, Java, Ruby, and many popular frameworks such as Django, Rails, and Laravel. See our GitHub at https://github.com/vpndetection-io for more.

## About VPNDetection

VPN Detection API: Accurate anonymity detection identifying VPNs, residential proxies, hosting servers, Tor nodes, CDNs, relays and more.

[<picture><source media="(prefers-color-scheme: dark)" srcset="https://s3.vpndetection.io/vpndetection-public/brand/logo-dark.svg"><img src="https://s3.vpndetection.io/vpndetection-public/brand/logo.svg" alt="VPNDetection" height="40"/></picture>](https://vpndetection.io/?utm_source=readme&utm_medium=referral&utm_campaign=minecraft-plugin)

## License

This project is licensed under the [MIT License](LICENSE).
