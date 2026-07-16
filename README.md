# MoidAC

> Passive client-side mod/hack detection engine for Minecraft (Paper/Folia 1.21+)

MoidAC is a **passive client-detection engine** — it silently fingerprints players on join and on-demand using **multiple invisible vectors**. No traditional gameplay checks (speed, fly, killaura). Players never notice it running.

Built on the original CheckHacks by [Branduzzo](https://github.com/branduzzo).

---

## Detection Methods

### 1. Sign Translation Vulnerability (MC-265322)
The server sends fake signs with mod-specific translation keys. Modded clients resolve them differently than vanilla clients, revealing which mods are installed. The entire process is invisible — the player never sees a sign appear.

### 2. Plugin Channel Detection
Reads `minecraft:register` packets to detect mod loaders (Fabric, Forge) and known cheat client channels.

### 3. Brand String Analysis
Intercepts `minecraft:brand` packets to identify modded clients that leak their real brand or try to spoof "vanilla".

---

## Detected Mods

| Mod | Mode |
|-----|------|
| Meteor Client | METEOR |
| LiquidBounce (without EP) | TRANSLATE |
| Freecam | KEYBIND |
| Wurst Client (1.21-) | KEYBIND |
| XRay (Fabric) | KEYBIND |
| ChestESP | KEYBIND |
| KillAura (Fabric) | KEYBIND |
| AutoFish | KEYBIND |
| Lumina | KEYBIND |
| AutoSwitch | KEYBIND |
| BleachHack | TRANSLATE |
| Aristois | TRANSLATE |
| Coffee Client | TRANSLATE |
| World Downloader | TRANSLATE |
| AutoClicker (Fabric) | TRANSLATE |
| AntiAFK | TRANSLATE |
| Auto Clicker (p1k0chu) | KEYBIND |

Add your own in `checkhacks.yml` — no update required.

---

## Features

- **Folia-native** — uses entity/region schedulers, fully thread-safe
- **Invisible** — never places visible blocks, never shows GUI to players
- **Three detection modes** — METEOR, TRANSLATE, KEYBIND
- **Auto-check on join** — with first-join-only mode
- **Anticheat integration** — auto-triggers when Grim/Vulcan/Spartan flags a player
- **Commands** — manual checks, reload, alerts toggle, language check
- **SQLite database** — all scan results saved automatically
- **Web editor** — built-in HTTP server, view/browse/run checks from browser
- **Discord webhooks** — configurable alerts for detections
- **Bedrock skip** — auto-skip Geyser/Floodgate players
- **MiniMessage formatting** — fully customizable messages per language

---

## Commands

| Command | Description |
|---------|-------------|
| `/checkhacks <player> [mods]` | Run a mod check |
| `/chreload` | Reload all configs |
| `/chalerts` | Toggle alert messages |
| `/checklang <player> [langs]` | Detect client language |
| `/cheditor` | Open web editor |

---

## Requirements

- **Java 21+**
- **Paper 1.21+** or Folia (or fork like Purpur)
- **PlaceholderAPI** (optional)

---

## License

MIT License
