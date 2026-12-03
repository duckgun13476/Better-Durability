# BetterDurabilityCommunity

BetterDurabilityCommunity keeps supported tools, weapons, armor, and shields
from disappearing when their durability runs out. Worn-out equipment enters a
**Broken** state and can be repaired to restore its effects.

## What's new in 1.3.21 Beta

This update brings BetterDurabilityCommunity to Fabric and extends support to
older Forge versions. It also fixes a Forge 1.17.1 Vein Mining issue where a
tool could mine one extra block after becoming broken on the first block.

### Build compatibility

| Loader | Minecraft versions |
| --- | --- |
| Forge | 1.14.4, 1.15.2, 1.16.5, 1.17.1, 1.18.2, 1.19.2, 1.20.1 |
| Fabric | 1.18.2, 1.19.2, 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3 |
| NeoForge | 1.21.1 |

Choose the file that matches your loader and Minecraft version. Install the
mod on both the client and server. Fabric builds require Fabric API; Fabric
26.x builds also require Java 25.

## How broken equipment works

- Broken items show a localized red **(Broken)** suffix. Enchantments stay on
  the item, so you don't lose them when it needs repair.
- On builds with emergency tool use, broken handheld tools can still mine and
  deal melee damage at reduced strength. Broken armor and shields lose their
  protective effects.
- On builds with chain-mining integrations, broken tools cannot start a chain,
  and a chain stops when the held tool becomes broken.
- On supported Create versions, configured Deployer consumables disappear when
  exhausted. Protected tools remain broken and stop the machine. Enchanted
  tools are protected by default, even when listed as consumables.

Optional integrations depend on what is available for each Minecraft version
and loader. Fabric 26.1.2 integrates with FTB Ultimine; Fabric 26.2 and 26.3
ship without optional integrations.

## Configuration

The server controls gameplay policy. Use the generated configuration for your
version; Fabric uses `config/betterdurability-gameplay.json`. Live policy
updates are synchronized to connected clients on supported builds. The mod ID
remains `betterdurability`.

## Project origin

BetterDurabilityCommunity is a community-maintained fork of
[Better Durability](https://github.com/Darkorg69/Better-Durability) by Darkorg69.
It preserves and extends the original MIT-licensed code and assets. Attribution
is included in the project license.
