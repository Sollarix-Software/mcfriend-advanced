**English** | [Русский](README.ru.md) | [Français](README.fr.md) | [Português](README.pt.md) | [Deutsch](README.de.md) | [中文](README.zh.md) | [日本語](README.ja.md)

# mcfriend-advanced

[![CI](https://img.shields.io/github/actions/workflow/status/Sollarix-Software/mcfriend-advanced/ci.yml?branch=main&style=for-the-badge&logo=githubactions&logoColor=white&label=CI)](https://github.com/Sollarix-Software/mcfriend-advanced/actions/workflows/ci.yml)
[![CodeQL](https://img.shields.io/github/actions/workflow/status/Sollarix-Software/mcfriend-advanced/codeql.yml?branch=main&style=for-the-badge&logo=github&logoColor=white&label=CodeQL)](https://github.com/Sollarix-Software/mcfriend-advanced/actions/workflows/codeql.yml)
[![Version](https://img.shields.io/github/v/tag/Sollarix-Software/mcfriend-advanced?sort=semver&style=for-the-badge&logo=github&logoColor=white&label=Version&color=2b74b8)](https://github.com/Sollarix-Software/mcfriend-advanced/tags)
[![Issues](https://img.shields.io/github/issues/Sollarix-Software/mcfriend-advanced?style=for-the-badge&logo=github&logoColor=white&label=Issues)](https://github.com/Sollarix-Software/mcfriend-advanced/issues)
[![Stars](https://img.shields.io/github/stars/Sollarix-Software/mcfriend-advanced?style=for-the-badge&logo=github&logoColor=white&label=Stars&color=E3B341)](https://github.com/Sollarix-Software/mcfriend-advanced/stargazers)

[![Minecraft](https://img.shields.io/badge/Minecraft-1.16.5%20%7C%201.20.1%20%7C%201.21.x%20%7C%2026.x%20RC-52A535?style=for-the-badge&logo=minecraft&logoColor=white)](#build-targets)
[![Loaders](https://img.shields.io/badge/Loaders-Fabric%20%7C%20Forge%20%7C%20NeoForge-E0A575?style=for-the-badge)](#build-targets)
[![Telegram](https://img.shields.io/badge/Telegram-%40sollarixsoftware-26A5E4?style=for-the-badge&logo=telegram&logoColor=white)](https://t.me/sollarixsoftware)
[![License](https://img.shields.io/badge/License-Non--commercial-8A2BE2?style=for-the-badge)](LICENSE)
[![Modrinth](https://img.shields.io/modrinth/dt/xRYHBcAy?style=for-the-badge&logo=modrinth&logoColor=white&color=00AF5C&label=Modrinth)](https://modrinth.com/project/xRYHBcAy)
[![CurseForge](https://img.shields.io/badge/CurseForge-mcfriend--advanced-F16436?style=for-the-badge&logo=curseforge&logoColor=white)](https://www.curseforge.com/minecraft/mc-mods/mcfriend-advanced)

**mcfriend-advanced** is a continuation of the **“Borya”** (mcfriend) mod for Minecraft by the
[Sollarix Software](https://github.com/Sollarix-Software) team. Borya shares gameplay code across
Minecraft versions, with adapters for the game, Fabric, Forge and NeoForge.

The project is non-commercial: by the author's condition, the mod is not monetized.

## Where the project comes from

- The original “Borya” mod was created by **DoNila** (the mod's channel is [t.me/mcfriend_borya](https://t.me/mcfriend_borya)).
- The port to a shared codebase and multiple loaders is [norwenkenji/mcfriend](https://github.com/norwenkenji/mcfriend).
- QoL, base and interface improvements are in [Kenshelent/mcfriend](https://github.com/Kenshelent/mcfriend).
- mcfriend-advanced continues this line: history, authorship and all credits are preserved.

## What it has on top of norwenkenji's port

These changes came from the Kenshelent fork:

- **Personalize Borya** from the face button next to Singleplayer. Pick a name, skin and scarf
  for all your worlds, or switch to the Settings tab to configure the mod.
- **Built-in `borya-glow`:** a passive locator pointer, an active search that highlights Borya,
  and a settings screen right in the mod, no separate addon needed.
- **Smart base system (Home / Temporary place / Old homes):**
  - Borya recognizes an open **temporary place** on his own (crafting table + chest/barrel/bed), closes it
    when it is torn down, and tells a camp from a move.
  - An archive of **old homes**: the auto-detector does not drag Borya back to an abandoned base, and when
    a new home with walls is settled in, Borya asks about moving on his own.
  - You can assign a base by hand: `R` → **Home… → “This is our home”** (at least a crafting table is
    required; without walls he grumbles but accepts). The zone adapts to chests, barrels and beds.
  - Support for **barrels** for storing loot.
  - **`F9`** — 3D display of the zones: green is home, orange is a temporary place, red is an old home.
- **A single radial menu on `R`:** a 3D model of Borya in the center (a click opens the `H` window),
  a **“Skills”** button with a `(+N)` counter, items grouped into folders **“Actions…”**
  (with **“Tracking…”** inside), **“Tasks…”**, **“Home…”**. The hanging question
  *“Give it / Let it lie”* about firewood is gone.
- **Reviving Borya in survival:** right-click the fallen Borya or `R` → **“Revive”** —
  takes 1 heart from the player and raises Borya with 2 hearts and 20% saturation.
- **Less skill spam:** instead of a permanent label, Borya himself mentions a new point
  and rarely (once every 6–10 minutes) reminds you if it is unspent.
- **`H` preview fix:** no shaking of the model and head (including with `EntityCulling`),
  the blue channel of the sky color is fixed.

## Living Friendship

Use **R** to meet a companion, offer a gift or start a game. **H** shows personality, relationships and shared memories. The [player guide (Russian)](docs/LIVING_FRIENDSHIP.md) covers house permissions, rooms, visits, fishing lessons, dreams and ear styles.

## How Borya remembers players

Use `/mcfriend relation` within 10 blocks of Borya to check how the nearest visible companion
feels about you. Only you see the reply. Each companion remembers players by UUID and saves
their trust scores with the world. Players start at 5 out of 10, including in existing worlds.

| Interaction | Trust change |
|---|---:|
| Borya accepts food | +1 |
| Borya accepts another gift | +0.5 |
| You revive Borya | +3 |
| Borya accepts your apology with Quick reconcile | +0.5 |
| A hit counts against you | −1 |

Only one gift per player counts each minute. After 30 seconds apart, an idle Borya may greet
you by name. Borya usually refuses requests after three consecutive hits.
At 8 trust or higher the refusal starts on the fourth hit. At 2 or lower it starts on the second.
The refusal wears off, and you can rebuild trust through kindness. Friendship grants no extra
control over another player's companion or bag.

- At 6 trust, Borya considers you a friend. With the combat skill he can defend a friend
  from a mob he sees when both are within 16 blocks. He still weighs his chances in combat.
- With Share Supplies, Borya looks for hungry or injured friends within 8 blocks.
  His owner gets first choice. He shares up to two portions each minute and keeps at least two.
- Below 4 trust or while upset with a player, Borya stops following them.
  If they approach within 5 blocks while he is free, he tries to move away.

## Languages

Borya’s dialogue and the interface support eight languages — Russian, English, French, Portuguese,
German, Chinese, Japanese and Vietnamese (`vi_vn`). Brazilian and European Portuguese share dialogue
and interface text. Missing translations fall back to English, then Russian.
On a server and in network play every player has their own language: the same Borya talks to each player in their own language.
Details and how to add texts are in [`docs/CONTRIBUTING.md`](docs/CONTRIBUTING.md#5-тексты-и-перевод) (in Russian).
The English translation was made by **Serj-Kir** in [mcfriend-remake](https://github.com/Serj-Kir/mcfriend-remake).
All builds use the same English translation resources.

## How the repository is organized

**One shared mod codebase, many loader wrappers.** Borya's logic (mind, memory, skills,
building, window, camera) lives in `common/` and does not know which loader it was launched on.
Only a thin layer in `loaders/` knows the loader; it implements six platform interfaces.

The one-line rule: **`common/` contains no `net.fabricmc`, no `net.minecraftforge`
and no `net.neoforged`**. This is checked by the `checkCommonPurity` task in every build:
a violation fails the build.

### Build targets

**1.1.0 ships eight stable JARs** for Minecraft 1.16.5, 1.20.1 and 1.21.1.
See the [stable targets](#regular-ci-targets) below for the loader versions.

#### Earlier release candidate

[1.1.0-rc.2](https://github.com/Sollarix-Software/mcfriend-advanced/releases/tag/v1.1.0-rc.2)
also included 50 experimental ports with limited gameplay and integration testing.
The table shows the full RC.2 inventory.

| Minecraft | Fabric | Forge | NeoForge | JARs |
|---|---:|---:|---:|---:|
| 1.16.5 and 1.20.1 | 2 | 2 | 1 | 5 |
| 1.21.1 through 1.21.11 | 11 | 10 | 11 | 32 |
| 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 and 26.4.1 | 7 | 7 | 7 | 21 |
| **Total** | **20** | **19** | **19** | **58** |

Use the exact game version and loader on both client and server. There is no
Forge build for 1.21.2 or NeoForge build for 1.16.5. Back up your world before
testing a candidate. Check the [integration matrix](docs/ports/MODERN.md#сторонние-моды)
before relying on another mod. The new ports omit several providers, including Jade and WTHIT.

#### Regular CI targets

| Target | MC | Loader | Folder | Java |
|---|---|---|---|---|
| Fabric 1.21.1 | 1.21.1 | Fabric Loader 0.16.14, API 0.116.15 | `loaders/fabric-1.21.1/` | 21 |
| Forge 1.21.1 | 1.21.1 | Forge 52.1.20 | `loaders/forge-1.21.1/` | 21 |
| NeoForge 1.21.1 | 1.21.1 | NeoForge 21.1.209 | `loaders/neoforge-1.21.1/` | 21 |
| Fabric 1.20.1 | 1.20.1 | Fabric Loader 0.16.14 + Fabric API 0.92.6 | `loaders/fabric-1.20.1/` | 17 |
| Forge 1.20.1 | 1.20.1 | Forge 47.4.28 | `loaders/forge-1.20.1/` | 17 |
| NeoForge 1.20.1 | 1.20.1 | NeoForge 47.1.106 | `loaders/forge-1.20.1/` (`-Ploader=neoforge`) | 17 |
| Fabric 1.16.5 | 1.16.5 | Fabric Loader 0.16.9, API 0.42.0+1.16 | `loaders/fabric-1.16.5/` | 21 |
| Forge 1.16.5 | 1.16.5 | Forge 36.2.39 | `loaders/forge-1.16.5/` | 8 |

On 1.20.1 and 1.16.5, press R to see the mining goal and current stage. The player who sent Borya can end the expedition.

All targets use the Java 8 compatible `core/`. Minecraft 1.20.1 and 1.21.1 also share
`common/shared/` and retain version-specific sources for differing APIs. Run
`python3 tools/build.py list` for the [build matrix](targets.json).
The [modern adapter matrix](docs/ports/MODERN.md)
covers Minecraft 1.21.1 through 26.4.1. Run `python3 tools/build.py adapters --all`
to check the vanilla APIs and save formats. Run `python3 tools/build.py matrix --all`
to assemble and check the 53 modern JARs. This checks saved data on disk.
Client gameplay, server startup and compatibility with other mods need separate tests.

The lines (`lines/`, translations `lines_<code>/`) and translations (`lang/`) are shared by all versions and live only in the root
`common/src/main/resources`: the 1.20.1 and 1.16.5 builds pick them up on their own. If a version needs its own
variant of a file, it is placed at the same path in `adapters/bindings/*/src/main/resources` and overrides the shared one.

### Structure

```
common/                        shared mod code for 1.21.1
  src/main/java/net/donila/friend/
    platform/                  SPI: Platform, Registry, Network, Events, Client, ClientOnly
    entity/ mind/ skills/ task/ home/ place/ talk/ diary/ ...
    client/                    window, camera, sprites, client mixins
  src/main/resources/          assets, mcfriend.mixins.json, mcfriend.client.mixins.json

loaders/
  fabric-1.21.1/               entry point, tweaks, network, events, registry
  forge-1.21.1/                official Mojang names, no reobf
  neoforge-1.21.1/             mixins are declared in neoforge.mods.toml
  fabric-1.16.5/   forge-1.16.5/
  fabric-1.20.1/   forge-1.20.1/  (Forge + NeoForge)
  fabric-26.4.1/               Fabric 26.x
  ports/                       remaining modern RC ports

core/
common/gameplay/
common/shared/
common/legacy/
adapters/bindings/v116/
adapters/bindings/v120/
tools/legacy/1.16.5/
tools/probe-1.20.1/

docs/                          architecture, contributing, review, the author's permission
tools/                         build-all.ps1, review.ps1
.github/                       CODEOWNERS, PR template, CI
```

## Building

The examples below use JDK 21. For 1.20.1 Gradle fetches JDK 17 via a toolchain.
The full modern matrix also needs JDK 25 and Gradle 9.9.4.

Linux / macOS:

```bash
cd loaders/fabric-1.21.1
./gradlew build
```

Windows (PowerShell):

```powershell
$env:JAVA_HOME = '<path>\jdk-21'
cd loaders/neoforge-1.21.1
cmd /c "gradlew.bat build --console=plain"
```

Run `.\tools\build-all.ps1` to build all eight targets and list JAR sizes and SHA-256 checksums.

Running in game (dev):

```powershell
cd loaders/fabric-1.21.1 ;  cmd /c "gradlew.bat runClient"
cd loaders/forge-1.21.1 ;   cmd /c "gradlew.bat runClient"
cd loaders/neoforge-1.21.1; cmd /c "gradlew.bat runClient"
cd loaders/forge-1.20.1; cmd /c "gradlew.bat runServer"
```

Do not build the project while `runClient` is open: `build` cleans `build/classes`, and the running
client crashes with `NoClassDefFoundError`. This is the most common false “breakage” here.

Download published builds and checksums from [GitHub Releases](https://github.com/Sollarix-Software/mcfriend-advanced/releases).
See [`docs/RELEASES.md`](docs/RELEASES.md) for the test matrix and candidate checks.

## Contributing

`main` is protected. The process is the same for everyone:

1. A branch from `main`: `feature/<what>`, `port/<loader>-<mc>`, `fix/<what>`.
2. Atomic commits: one reason, one commit.
3. A pull request from the template; CI builds the targets.
4. Review by Sollarix Software maintainers; without an explicit “approved” there is no merge.
5. Squash merge, the branch is deleted.

Details are in [`docs/CONTRIBUTING.md`](docs/CONTRIBUTING.md) and [`docs/REVIEW.md`](docs/REVIEW.md).
A port to a new loader or version lives in `loaders/` or `adapters/`, and the shared code
is not touched without need.

Bugs and suggestions go to [Issues](https://github.com/Sollarix-Software/mcfriend-advanced/issues).
How to cut a release and maintain the repository — [`docs/MAINTAINING.md`](docs/MAINTAINING.md).

## Authors and license

The author of the mod is **DoNila** (`net.donila.friend`); `LICENSE` in the root records his rights.

In a public statement the author **allowed the community to extend and port the mod** —
“do whatever you want with Borya” — on the single condition: **do not monetize it**.
The basis, quotes and limits are in [`docs/AUTHOR_PERMISSION.md`](docs/AUTHOR_PERMISSION.md),
the screenshot is [`docs/author-permission.png`](docs/author-permission.png).

That is why there will be no paid access to builds, no selling of the mod and no ads inside the builds.

The port and shared code are by norwenkenji and contributors; QoL improvements by Kenshelent;
further development by [Sollarix Software](https://github.com/Sollarix-Software).
Every contributor's work is preserved in the git history.
