# Changelog

What each release changed for you, newest first. Each line is a commit's summary, linked to its full description and diff.

## 1.3.5 - 2027-01-01

### Fixes

- Let players on a phone network in where their address is marked as a public proxy, with an alert to staff, as for a residential or mobile proxy. Thousands share such an address, and `proxy: block` turned all of them away. `block-phone-proxies: true` in `config.yml` refuses them again, and datacenter proxies are refused as before ([`e15521a`](https://github.com/vpndetection-io/minecraft-plugin/commit/e15521a65c9527950c9afa5822aa736a4c5a8973))
- Take SDK 7.2.0: a rule naming an accented city or network now matches on a server whose Java isn't set to UTF-8, and a rule no answer could match, such as one with an unquoted date, is reported and skipped ([`b494785`](https://github.com/vpndetection-io/minecraft-plugin/commit/b49478522bfc4ab292a31e75f047bf4b141928a6))

## 1.3.4 - 2026-12-29

### Fixes

- Tell staff once of a player who comes back while their line is still on its way. With a flood of made-up names from the same address, they were told of the player twice ([`22be604`](https://github.com/vpndetection-io/minecraft-plugin/commit/22be6043bbc17039ade8a4ebe83e12d7b8648dcd))

## 1.3.3 - 2026-12-28

### Fixes

- Tell staff once in ten minutes of a player they were told of, however many made-up names join from the same address. A hundred of them had the player told of again ([`557cf68`](https://github.com/vpndetection-io/minecraft-plugin/commit/557cf68edd6d3a9a6603d3aaa3dbe052347d2f18)), ([`171ca8f`](https://github.com/vpndetection-io/minecraft-plugin/commit/171ca8f6adaf4da1ed8ff8402f88336254a1ad97))

## 1.3.2 - 2026-12-28

### Fixes

- Name five players from one flagged address even when the ten seconds had no room for the first of them. A held-back line used up one of the five ([`b3fe4b2`](https://github.com/vpndetection-io/minecraft-plugin/commit/b3fe4b2ae3e9306cdbcf446c21e58d4a603e34bb))
- Remember the last hundred names from an address, each for ten minutes of its own, so that a bot's made-up names no longer push other addresses out and have their alerts told again ([`b3fe4b2`](https://github.com/vpndetection-io/minecraft-plugin/commit/b3fe4b2ae3e9306cdbcf446c21e58d4a603e34bb)), ([`0ca93ee`](https://github.com/vpndetection-io/minecraft-plugin/commit/0ca93ee135ccb7951e31cb8d0815e52bfa57eae5))
- In a proxy's console, keep the slash of a path that ends in `/vpndetection` ([`717d777`](https://github.com/vpndetection-io/minecraft-plugin/commit/717d777aa101a244bd2a5605a312aa0280caee89))

## 1.3.1 - 2026-12-27

### Fixes

- Name at most five players let in from one flagged address in ten minutes, then say that more are joining. On an offline-mode server a bot could fill the alerts with made-up names and hide the players you refuse ([`32661ab`](https://github.com/vpndetection-io/minecraft-plugin/commit/32661ab8473a09079de93f279926e54861fdbfa3)), ([`b4785ce`](https://github.com/vpndetection-io/minecraft-plugin/commit/b4785ce4171da4ce591105cd6df428e5fef2f8d5))
- On Velocity and BungeeCord, send no lookup for a player whose name is in `bypass.txt`. The address went out before the name was read ([`a6c75be`](https://github.com/vpndetection-io/minecraft-plugin/commit/a6c75be6c7066fdd8a7f7b5322846f63646c5062))
- In the console of Velocity and BungeeCord, show commands without the slash, which those consoles don't take ([`ebbd654`](https://github.com/vpndetection-io/minecraft-plugin/commit/ebbd6542b2676d0660540382557a3dba8700169e))

## 1.3.0 - 2026-12-26

### Features

- Let players on a phone network in, with an alert to staff, where one phone with a proxy app marks the address they all share. `proxy: block` no longer refuses a residential or mobile proxy there, and that includes proxies that really run on somebody's phone. `block-phone-proxies: true` in `config.yml` refuses them again ([`0e382e8`](https://github.com/vpndetection-io/minecraft-plugin/commit/0e382e8a53fe80b0522baa3dea1d48acb634b792)), ([`836ee66`](https://github.com/vpndetection-io/minecraft-plugin/commit/836ee66288e2c6734e17bc7eae963565961001cf))

### Fixes

- Tell staff of each player an alert lets in, once in ten minutes. A second player from the same address went unmentioned ([`836ee66`](https://github.com/vpndetection-io/minecraft-plugin/commit/836ee66288e2c6734e17bc7eae963565961001cf))

## 1.2.2 - 2026-12-24

### Fixes

- Judge a privacy relay by the `relay` check alone: `proxy` refused players on iCloud Private Relay and WARP though `relay` allows them ([`065823e`](https://github.com/vpndetection-io/minecraft-plugin/commit/065823e6b5e7c941508aec7808bf6f011e5c4a89))
- Say in the console that a proxy check needs a paid plan that includes it, rather than a paid plan, and know a key from `VPNDETECTION_API_KEY` ([`065823e`](https://github.com/vpndetection-io/minecraft-plugin/commit/065823e6b5e7c941508aec7808bf6f011e5c4a89))

## 1.2.1 - 2026-12-06

### Fixes

- Words: the free plan's quota, with no period, and VPNs on some keyless lookups ([`cb23f6e`](https://github.com/vpndetection-io/minecraft-plugin/commit/cb23f6e2a48dba8d79062f0d5748f330c082a522))

## 1.2.0 - 2026-12-06

### Features

- Take SDK 7.1.0: an ispproxy check, and a free key's monthly quota ([`1e9c816`](https://github.com/vpndetection-io/minecraft-plugin/commit/1e9c8160a54bf737bf364933b45bdb332640f648))
  - `ispproxy` is a check of its own for ISP proxies, proxy servers in a datacenter on address space an internet service provider registers or announces. It's `allow` by default and needs a paid plan, the `proxy` check leaves it alone, and `/vpnd check` lists it among the proxies.
  - A free key answers `vpn`, `tor` and `relay` on its organization's monthly quota. Past it, logins aren't checked until it resets, and `/vpnd status` says when.

## 1.1.0 - 2026-12-01

### Features

- Take SDK 7.0.0: a capped lookup lets players in and logs an error ([`2429c95`](https://github.com/vpndetection-io/minecraft-plugin/commit/2429c952fc845c8aa3aa2cf626465c75a1161650))
  - Once your organization's lookups with every field are used up, a free key's for the day or a paid plan's cap, a login is a failed lookup: the player is let in (refused under `fail-closed`), and the console logs it as an error, with staff told in chat, once an hour. `/vpnd check` still shows the basics and says logins aren't checked until the lookups reset.
  - `/vpnd status` names your plan as your account does, and `/vpnd check` says whether a bot uses the address and, on a paid plan, whose. A rule can name `is_bot`, `is_anycast`, `hostname` and the answer's other fields.

### Fixes

- Without a key, a spent day's warning says how to get a free key ([`03a1152`](https://github.com/vpndetection-io/minecraft-plugin/commit/03a115255d2f75beadf23b75e3e80aa62484d42c))
- Count a free key's day of full lookups, and check hosting on full answers alone ([`c3b56db`](https://github.com/vpndetection-io/minecraft-plugin/commit/c3b56dbdcb5f94274707f1945d3ad46a48175f15))
  - `/vpnd status` counts today's lookups with every field and says when they reset. `hosting` reads the hosting flag alone, which a paid plan or a free key's full answers carry.

## 1.0.14 - 2026-11-27

### Fixes

- /vpnd status names no plan by its key, and the trial as a window ([`f6a951a`](https://github.com/vpndetection-io/minecraft-plugin/commit/f6a951a48ba62862855a1b65f30314dd9fa726a9))

## 1.0.13 - 2026-11-22

### Fixes

- Count a free key's trial by the month, with the day it resets ([`b4d73f8`](https://github.com/vpndetection-io/minecraft-plugin/commit/b4d73f8f1e326877d60f699f65cb9dfa0ca6d2f5))

## 1.0.12 - 2026-11-20

### Fixes

- Messages, config and store text: the free trial without a count ([`cdb5424`](https://github.com/vpndetection-io/minecraft-plugin/commit/cdb5424e17aef0688dbac02179238acfdfdfa2bc))

## 1.0.11 - 2026-11-14

### Fixes

- Judge a privacy relay by relay alone, even on a hosting network ([`ee2c561`](https://github.com/vpndetection-io/minecraft-plugin/commit/ee2c561b69265f52e135cfe623ae8d3a1f891d03))

## 1.0.10 - 2026-11-12

### Fixes

- Bundle vpndetection 6.13.0, which changes no call the plugin makes ([`ff06d68`](https://github.com/vpndetection-io/minecraft-plugin/commit/ff06d68b1ef176eb8d9cbf7d342df4ebbb01b76c))

## 1.0.9 - 2026-11-11

### Fixes

- Read the free plan's key, free, and say the free plan, not a trial ([`d7a157e`](https://github.com/vpndetection-io/minecraft-plugin/commit/d7a157e1188e63ef9a241d11b9400990e1e06164))

## 1.0.8 - 2026-11-11

### Fixes

- Name a key on no paid plan's plan Unlimited, not Trial ([`aa2b82e`](https://github.com/vpndetection-io/minecraft-plugin/commit/aa2b82efe68459f115d4471dbc8fde7ad8324071))

## 1.0.7 - 2026-11-11

### Features

- Name the proxy check a paid plan's, which a signed-in server tries ([`06af3f4`](https://github.com/vpndetection-io/minecraft-plugin/commit/06af3f45c0713f448b7177f7b6e5333659d529df))

## 1.0.6 - 2026-11-11

### Features

- Say what a lookup without a key checks: every check but proxy ([`1a582b0`](https://github.com/vpndetection-io/minecraft-plugin/commit/1a582b0d4421b80b79038d1fa00ac30848778591))
- Say that checking without a key is for non-commercial servers ([`c1dbcfe`](https://github.com/vpndetection-io/minecraft-plugin/commit/c1dbcfeff516464fe3e14bce9d2564bf62106f17))

## 1.0.5 - 2026-11-08

### Fixes

- Bundle vpndetection 6.12.0, which changes no call the plugin makes ([`9579c2d`](https://github.com/vpndetection-io/minecraft-plugin/commit/9579c2daed9c3a501664fbeb88b16fbb8fbad9ce))

## 1.0.4 - 2026-11-07

### Fixes

- Bundle vpndetection 6.11.1: /vpnd login stops asking at the code's expiry ([`941539c`](https://github.com/vpndetection-io/minecraft-plugin/commit/941539c674362b5c8a65c098ab40a6c92c0b9c6f))

## 1.0.3 - 2026-11-02

### Fixes

- Bundle vpndetection 6.11.0: it no longer brings Apache HttpClient ([`73670d3`](https://github.com/vpndetection-io/minecraft-plugin/commit/73670d3b4819f7f2da8f9510de13add4831e6003))

## 1.0.2 - 2026-10-30

### Fixes

- Bundle vpndetection 6.10.1: a negative retry count per call is refused ([`4fff912`](https://github.com/vpndetection-io/minecraft-plugin/commit/4fff91240d9b64a3887ce4f4f76ac2f8f2e85824))

## 1.0.1 - 2026-10-26

### Fixes

- Bundle vpndetection 6.10.0: a key outside ASCII is named at load ([`5ebd558`](https://github.com/vpndetection-io/minecraft-plugin/commit/5ebd55826b9e07e5d8b59ee07be16d1d7e53dab2))

## 1.0.0 - 2026-10-24

### Features

- The VPNDetection plugin for Minecraft servers: Paper, Spigot, Folia, Velocity and BungeeCord ([`2b0c181`](https://github.com/vpndetection-io/minecraft-plugin/commit/2b0c181bb1d9d906162167622a0cb503d26a9b0e))
