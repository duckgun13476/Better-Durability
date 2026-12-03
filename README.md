# BetterDurabilityCommunity

## Building

Use `build.cmd` on Windows or `./build.sh` on POSIX to package all supported
versions; both default to `packageAllVersions`. An optional owner-local config
at `~/.gradle/nexus-build.properties` may contain only:

```properties
baseUrl=https://nexus.example.org/repository
```

Without that file, the build uses the project's official repositories. A Nexus
dependency-transfer failure may fall back online once; `--offline` never goes
online. Use the native Gradle wrapper directly for `publish`, `run*`, or `test`
tasks. The build launcher passes Nexus configuration to nested Gradle wrappers.
Per-repository routing requires Gradle 5.1+; older child wrappers continue using
their official repositories.

BetterDurabilityCommunity preserves supported tools and equipment when their
durability is exhausted. Instead of disappearing, an item enters a **Broken**
state. Broken handheld tools retain limited emergency use; repairing restores
their normal performance.

## Supported versions

- **Forge 1.14.4, 1.15.2, 1.16.5 and 1.17.1**
- **Forge 1.18.2**
- **Forge 1.19.2**
- **Forge 1.20.1**
- **Fabric 1.18.2, 1.19.2, 1.20.1 and 1.21.1** (require Fabric API)
- **Fabric 26.1.2, 26.2, and 26.3** (require Fabric API and Java 25)
- **NeoForge 1.21.1**

Install the mod on both the client and server. The server enforces gameplay
behavior, while the client provides broken-item names, tooltips, and visual
feedback. Compatibility features vary where older Minecraft APIs do not expose
the same hooks as modern versions.

## Features

- Preserves supported tools, weapons, armor, shields, and other damageable
  equipment at their broken durability threshold.
- Marks broken items with a red localized **(Broken)** suffix.
- Reduces broken handheld mining speed and direct melee damage to one quarter
  of their unenchanted strength. Mining speed cannot exceed an unenchanted stone
  pickaxe's speed on the same block.
- Removes armor, toughness, and shielding benefits from broken equipment.
- Keeps enchantments on the item and renders their tooltip entries in red while
  broken, while suppressing effects that must not remain active, including
  Frost Walker on broken boots.
- Provides server-side item and category blacklists/whitelists.
- Does not attach extra tag data to mark an item as broken.
- On Minecraft 1.19.2, Forge and Fabric use item-specific thresholds. For
  example, a pickaxe or chestplate is broken at 2 remaining durability, a
  fishing rod at 5, and a crossbow at 9. An item outside the supported types
  is not protected by this threshold rule.
- Prevents broken tools from chain mining with FTB Ultimine, Ore Excavation,
  or Vein Mining, including when a tool becomes broken during an active chain.
  On Fabric 1.19.2 and 1.20.1 the integrations target FTB Ultimine and Vein
  Mining; the original Ore Excavation mod has no Fabric build for these versions.

## Create automation

Supported versions integrate with Create Deployers without making Create a
required dependency.

- Configured consumable tools disappear normally when a Deployer exhausts
  them, allowing automated production lines to continue.
- Unlisted tools remain broken in the Deployer and stop the machine, preserving
  valuable equipment for repair.
- The default consumable list contains wooden, stone, and iron tools plus all
  five Applied Energistics 2 Fluix tools.
- Enchanted tools are protected by default even when they are in the consumable
  list. Disable `protectEnchantedItems` to let Deployers consume them normally.
- Existing installations that still use the previous default list receive the
  new Fluix defaults automatically; customized lists remain unchanged.
- When Create is installed, tools that can actually be consumed display a red
  warning explaining that they will disappear if exhausted by a Deployer.

The configurable Deployer policy is available on Forge 1.18.2, Forge 1.19.2,
Forge 1.20.1, Fabric 1.19.2, Fabric 1.20.1, and NeoForge 1.21.1.

## Fabric 26.x compatibility

Each Fabric 26.x target includes adapters only for upstream mods released for
that exact Minecraft version and loader. A similarly named fork is not treated
as the original mod.

| Minecraft | Optional integrations targeted |
| --- | --- |
| 26.1.2 | FTB Ultimine |
| 26.2 | None |
| 26.3 | None |

None of these targets include the Create Deployer policy, its tooltip, or its
AE2 Fluix tool defaults. This does not change Deployer support on older versions.

## Configuration

Gameplay settings are server-side. Use the generated configuration file for
your version to control protected items and, on versions with Create support,
the Deployer consumable list.

The Fabric ports use `config/betterdurability-gameplay.json` in the
server's game directory. Edit the server's copy, not the multiplayer client's.
The server watches the file; operators can also run `/betterdurability reload`.

Changes to the effective server configuration are applied atomically and sent
to already-connected clients; reconnecting is not required. Loading and reload
logs identify the effective file path. Forge-family builds can also report
world/serverconfig overrides; Fabric uses the JSON path above.

## Build artifacts

Use `gradlew.bat buildCscPorts` to package just Forge 1.14.4, 1.15.2,
1.17.1 and Fabric 1.18.2, 1.21.1 in `output/<mod version>/`. To build a single
port, use e.g. `gradlew.bat -p project/forge/1.17.1 build`. Neither command uploads files.

Run `gradlew.bat packageAllVersions` from the repository root to build all
targets. To build just Fabric 1.19.2, run
`gradlew.bat -p project/fabric/1.19.2 build`. Substitute `1.20.1` to build
that target instead (use `./gradlew` on POSIX).

For the Fabric 26.x ports, install a JDK 25 visible to Gradle and use the
root task `fabric2612Build`, `fabric262Build`, or `fabric263Build`.
`buildFabric26AllVersions` builds all three without publishing. These tasks
use a separate Gradle 9.7 wrapper; the older targets keep their own toolchains.
To build only one new target without configuring the older projects (for
example, when working offline), select JDK 25 and run the standalone wrapper
from the repository root:

```bat
project\fabric\26-common\gradlew.bat -p project/fabric/26.1.2 build
```

Fabric builds check the installable jar, including its metadata, entrypoints,
and mixins. Final jars are written directly to `output/<mod version>/`,
with Minecraft versions and loaders kept together in the same version folder.
Standalone legacy Forge builds use the same repository-level output directory.
Forge jars still pass through their normal reobfuscation step before publication.

After building Fabric, run `gradlew.bat -p project/fabric/<mc>/regression runGameTestServer`
to test the packaged jar in an isolated Fabric GameTest server. The XML report
is written to `project/fabric/<mc>/regression/run/bdc-gametest-report.xml`;
replace `<mc>` with `1.19.2` or `1.20.1`.
Use `runClient` in the same regression project to check tooltip text and colors;
the test client exits after the assertions pass.
To test the Create-specific warning, put the full Fabric Create jar for the
selected Minecraft version and its required dependencies in
`project/fabric/<mc>/regression/run/create-client/mods/`
and use `runCreateTooltipClient`. This task fails if Create is absent.
The fixture and its test items are not included in the installable mod.

For Fabric 26.x, first build the matching product jar. From the repository root,
with JDK 25 selected, run the packaged-jar tests for one target at a time:

```bat
project\fabric\26-common\gradlew.bat -p project/fabric/26-regression "-PbdcMcVersion=26.1.2" runGameTestServer
```

Use `26.2` or `26.3` for the other targets. On POSIX use
`sh project/fabric/26-common/gradlew`. The fixture uses separate run directories
per game version and writes its XML report to
`project/fabric/26-regression/run/<target>-gametest-report.xml`.

Publication and artifact verification read from this directory too. `output/`
is ignored by Git; normal `clean` tasks retain these versioned artifacts while
removing project-local build intermediates.

The automated CurseForge and Modrinth tasks cover all targets listed above.
After packaging, run `gradlew.bat verifyPublishPlanAllVersions` to check all
local artifacts and platform metadata without uploading. The actual upload
entry point is `publishAllVersions`; it runs packaging and preflight first.

## Project origin

BetterDurabilityCommunity is a community-maintained fork of
[Better Durability](https://github.com/Darkorg69/Better-Durability) by
Darkorg69. It preserves and extends the original MIT-licensed code and assets,
with continued attribution in [LICENCE](LICENCE).

![BetterDurabilityCommunity](https://i.ibb.co/7YgFSf4/better-durability.png)
