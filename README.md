# Linga Anticheat System

**A simple, readable, alert-only anticheat for Paper SMPs.**

> ⚠️ **Early beta.** Not yet tested on a live server. It catches only a little, and it may flag innocent players.

An unofficial plugin inspired by [Scythe Anticheat](https://github.com/Scythe-Anticheat/Scythe-Anticheat) for Bedrock. Not affiliated with its authors.

## Why use it

- **Never punishes on its own.** It tells staff, and you decide what to do.
- **Easy to set up.** One jar, one config file.
- **Open source.** You can read exactly what runs on your server.

## What it detects

All checks are untested and alert only.

| Check | Looks for |
|---|---|
| Speed A | Moving too fast |
| Fly A, Spider A, Phase A | Hovering, wall climbing, entering blocks |
| NoFall A | Claiming to be on the ground while falling |
| Timer A | Sending movement too fast |
| AntiKB A | Ignoring knockback |
| Aimbot A | Snapping onto targets |
| Criticals A | Critical hits without falling |
| AutoTotem A | Replacing a totem too fast |
| ChestStealer A | Looting chests too fast |
| AutoClicker A, B | Too many attacks a second, or attacks spaced too evenly |
| AutoOffhand A | Offhand changes while sprinting |
| AutoTool A | Switching slot as mining starts |
| BadPackets 1, 5 | Impossible head angle or view distance |
| FastUse A | Throwing items too fast |
| InstaBreak A | Breaking unbreakable blocks |
| InvalidSprint A, C, E, F | Sprinting while blind, sneaking, riding or hungry |
| Killaura A, B, C | Attacking while busy, without swinging, or two targets at once |
| Namespoof A, B | Invalid player names |
| Nuker A | Breaking too many blocks at once |
| Reach A, B, C | Hitting, breaking or placing from too far |
| Spammer A-D | Chatting while doing something else |
| Scaffold A-E | Suspicious block placing |

ESP, Fullbright, SafeWalk and Baritone have no check. For x-ray, turn on Paper's anti-xray.

BadPackets 2, 3 and 4 (odd chat messages and self-hurt) have no check here, as the Java server should reject these itself.

Turn off a whole group with `checks.<name>.enabled: false`, or one check with `disabled-checks`.

## Commands

`/linga help`, `/linga notify` (alerts on or off) and `/linga stats <player>`. They need `linga.admin` (operators by default).

## Install

You need a **Paper 26.3** server.

1. Get `LingaAntiCheat-0.1.0.jar` from this repo's **Releases** page. If there is no release yet, [build it yourself](#build-from-source).
2. Put it in your server's `plugins` folder.
3. Restart the server.

## Permissions

| Permission | Gives | Default |
|---|---|---|
| `linga.alerts` | See cheat alerts | Operators |

An alert looks like this (example):

```
[Linga] Steve failed Reach A (4.12 blocks) x1
```

Alerts also appear in the server console. One alert is not proof of cheating, so watch the player before acting.

## Configuration

Edit `plugins/LingaAntiCheat/config.yml`, then restart.

| Setting | Default | Meaning |
|---|---|---|
| `checks.speed.enabled` | `true` | Turns Speed A on or off |
| `checks.speed.max-blocks-per-move` | `0.75` | Higher is more lenient |
| `checks.speed.buffer` | `5` | Higher needs more fast moves before an alert |
| `checks.reach.enabled` | `true` | Turns Reach A on or off |
| `checks.reach.max-distance` | `3.5` | Longest allowed hit, in blocks |
| `checks.reach.player-max-distance` | `3.2` | Limit for hits on players, allowing for lag |
| `checks.autoclicker.enabled` | `true` | Turns AutoClicker A on or off |
| `checks.autoclicker.max-cps` | `20` | Most attacks allowed per second |
| `checks.autoclicker.min-spread` | `0.4` | Least click variation allowed. Lower is more lenient |
| `checks.nuker.enabled` | `true` | Turns Nuker A on or off |
| `checks.nuker.max-blocks-per-tick` | `3` | Raise or disable if you use vein-miner plugins |

Weapons or plugins that extend reach can cause false alerts. Raise `max-distance` if you use them.

## Build from source

You need JDK 25 and Gradle 9.1 or newer.

```
gradle build
```

The jar appears in `build/libs/`.

## Report a problem

Open an issue with your Paper version, the alert message, what the player was doing and your other plugins. False alerts are especially useful to hear about.

## License

[GPL-3.0](LICENSE)

## Raid protection

Unlike the cheat checks, this **does block** players and messages:

- A burst of new players starts a lockdown, where only returning players can join.
- Connection attempts and accounts per IP are limited.
- Chat spam and repeated messages are cancelled.

Staff can use `/linga lockdown on` or `off`. Settings are under `raid` in `config.yml`. Behind a proxy, set up IP forwarding first, or everyone may appear to share one IP.

This does **not** stop DDoS attacks. Use your host's DDoS protection or a filtering proxy for those.

## Staff tools

Alerts are saved to `plugins/LingaAntiCheat/alerts.csv`. Download that file, then either:

- run `python tools/analyze.py alerts.csv` for a summary, or
- download `tools/dashboard.html`, open it in a browser and choose the file.
