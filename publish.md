# BetterDurabilityCommunity

## 1.3.20 Beta

BetterDurabilityCommunity is now available for:

- **Forge 1.16.5**
- **Forge 1.18.2**
- **Forge 1.19.2**
- **Forge 1.20.1**
- **NeoForge 1.21.1**

This release provides the broken-item system across five maintained targets.
Supported equipment is preserved at its broken durability threshold instead
of disappearing.

### Changes

- Broken items are clearly marked with a red localized **(Broken)** suffix.
- Broken armor remains equipped but no longer provides armor or toughness.
- Broken handheld tools mine and deal direct melee damage at one quarter of
  their unenchanted strength. Mining speed is capped at an unenchanted stone
  pickaxe's speed on the same block.
- Broken tools cannot chain mine with FTB Ultimine, Ore Excavation, or Vein
  Mining. Active chains stop when the held tool becomes broken.
- Enchantments are retained; their tooltip entries turn red while the item is
  broken.
- Broken Frost Walker boots no longer freeze water until repaired.
- Broken-tool enchantment effects are suppressed without deleting enchantments;
  repairing the item restores them.
- Server policy reloads are atomic and synchronized to connected clients without
  reconnecting. Logs identify the effective configuration file.
- Configured Create Deployer consumables disappear when exhausted, while
  protected tools remain broken and stop the machine.
- Enchanted Deployer tools are protected by default, even when their item IDs
  are listed as consumables; this behavior can be changed in the gameplay
  configuration.
- The default Deployer consumables include wooden, stone, and iron tools plus
  all five Applied Energistics 2 Fluix tools on supported versions.
- The same emergency-tool behavior and chain-mining guards are available on
  all five maintained targets.

BetterDurabilityCommunity prevents supported tools, weapons, armor, shields,
and other damageable equipment from disappearing when their durability is
exhausted. Instead, the item remains in a **broken** state until it is
repaired.

Broken equipment no longer provides its normal mining, combat, defense,
shielding, or relevant enchantment effects. This preserves the item and its
enchantments while preventing it from being used as if it were intact.

## Features

- Keeps supported damageable items from being destroyed at zero durability.
- Applies broken-item restrictions consistently to tools, weapons, armor, and
  shields.
- Supports item and category blacklists/whitelists for server-side control.
- Handles durability-related enchantment behavior, including Thorns, Soul
  Speed, and binding equipment.
- Includes compatibility for Create Deployers and belt deployers, so automation
  follows the same broken-tool rules as normal player interaction.
- Warns players when a tool is configured to disappear after a Create Deployer
  exhausts it.
- Can protect enchanted tools from Create Deployer consumption, including tools
  that otherwise appear in the consumable list.

## Compatibility

The current community-maintained release targets **Forge 1.16.5**, **Forge
1.18.2**, **Forge 1.19.2**, **Forge 1.20.1**, and **NeoForge 1.21.1**.

The mod ID remains `betterdurability` for configuration and world
compatibility with existing installations.

The project is designed for installation on both the client and server. The
server enforces broken-item gameplay behavior, while the client provides the
corresponding names, tooltips, and presentation.

## Project Origin

BetterDurabilityCommunity is a community-maintained fork of
[Better Durability](https://github.com/Darkorg69/Better-Durability) by
Darkorg69. It preserves and extends the original MIT-licensed code and assets,
with continued attribution provided in the included license.

## Configuration

Gameplay settings are server-side; available options and generated filenames
vary by target version. Loading and reload logs identify the effective file.
On NeoForge 1.21.1, use `config/betterdurability-server.toml` unless an existing
`world/serverconfig/betterdurability-server.toml` override is active. Policy
changes are applied atomically and synchronized to connected clients without
reconnecting.
