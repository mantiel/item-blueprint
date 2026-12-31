# item-blueprint

<p align="center">
  <a href="https://www.java.com/">
    <img src="https://img.shields.io/badge/Java-21+-blue" alt="Java"/>
  </a>
  <a href="https://papermc.io/">
    <img src="https://img.shields.io/badge/PaperMC-1.21%2B-green" alt="PaperMC"/>
  </a>
  <a href="license">
    <img src="https://img.shields.io/badge/License-MIT-yellow.svg" alt="License"/>
  </a>
  <a href="https://discord.com/invite/3K9yrZQRmS">
    <img src="https://img.shields.io/discord/1350369915521204276?label=Discord&color=7289DA&logo=discord&logoColor=white" alt="Discord"/>
  </a>
</p>

**item-blueprint** is a config-driven, extensible item parser for **PaperMC**.
It turns YAML into fully-built `ItemStack`s - material or player-head bases, common fields
(name, lore, amount, custom model data, tooltip, rarity, durability and more), and an
open-ended set of namespaced components (enchantments, attributes, armor trims, dyed leather,
banner patterns, potions, custom data, books, fireworks, food, tools, and your own) applied in
order. Built-ins are opt-in through presets, so every server can register only the features it
actually uses.

---

## Overview

item-blueprint focuses on doing one thing well: describing items in config without hardcoding a
text format, a menu library, or a fixed set of item features into your plugin.
It's built on [Configurate](https://github.com/SpongePowered/Configurate), has **no dependency
on any GUI/menu library**, and produces plain `ItemStack`'s - so it works equally well for shop
menus, kits, `/give` commands, or reward systems.

---

<br>
<p align="center">
    <a href="https://discord.com/invite/3K9yrZQRmS">
        <img src="https://imgur.com/DvyC4jL.png" width="600" alt="nothing">
    </a>
    <br/>
    <i>If you need help, join the discord server.</i>
</p>
<br>

---

## Features

- Material and player-head (`skull`) bases out of the box — `player`, `base64` and `texture-id` sources.
- Common fields with sane defaults and validation: `name`, `item-name`, `lore`, `amount`, `custom-model-data`, `glow`, `unbreakable`, `hide-flags`, `hide-tooltip`, `fire-resistant`, `max-stack-size`, `rarity`, `damage` and `max-damage`.
- Extensible `components:` system — enchantments (including stored book enchants), attributes, armor trims, dyed leather, banner patterns, potions, `custom-data`, books, fireworks, food and tools are built in.
- **Opt-in built-ins** via `BuiltinPreset` (`BASIC`, `EXTENDED`, `ALL`) or individual `BuiltinBase`/`BuiltinComponent` entries with `ItemBlueprintRegistry.builder()`.
- Register your **own** bases and components via a simple SPI — no fork required.
- Pluggable text formatting: MiniMessage, legacy `&` codes (optionally with `&#RRGGBB` hex colors), plain text, or your own `TextSerializer`.
- Strict, path-aware parse errors (`BlueprintResponse`) instead of exceptions — a broken YAML edit never has to crash your plugin.
- Optional lenient component mode for servers where add-on components may not be loaded.
- Placeholder resolution (`{key}`) decoupled from any specific player/menu context.
- Helpful errors when a known built-in base or component is not registered, naming the catalog entry or preset to enable.
- No external database, no menu dependency — a single-purpose library.

---

## Requirements

| Dependency  | Version                        |
|-------------|--------------------------------|
| Java        | 21+                            |
| PaperMC     | 1.21.1+ (`paper-api` 1.21.1)   |
| Configurate | 4.2.0 (pulled in transitively) |

---

## Installation

Add the Bytephoria repository and the dependency to your `build.gradle.kts`:

```kotlin
repositories {
    maven("https://repo.bytephoria.team/releases")
}

dependencies {
    implementation("team.bytephoria:item-blueprint:1.0.0")
}
```

## Quick example

```yaml
material: NETHERITE_SWORD
name: "<gradient:#ff0000:#ffaa00>Phoenix Sword"
lore:
  - "<gray>Reborn from the ashes."
glow: true

components:
  enchantments:
    - id: fire_aspect
      level: 2
```

```java
final ItemBlueprintRegistry registry = ItemBlueprintRegistry.create();
final ItemBlueprint blueprint = registry.compile(itemNode).orElseThrow();
final ItemStack itemStack = blueprint.build();
```

`create()` registers the basic built-ins only. To enable optional components (books, fireworks,
food, tools) or pick individual features, use the registry builder:

```java
final ItemBlueprintRegistry registry = ItemBlueprintRegistry.builder()
        .preset(BuiltinPreset.BASIC, BuiltinPreset.EXTENDED)
        .textSerializer(TextSerializers.plain())
        .build();
```

With placeholders resolved at build time:

```java
final ItemBlueprint blueprint = registry.compile(itemNode).orElseThrow();
final ItemStack itemStack = blueprint.build(BlueprintContext.builder()
        .placeholder("player", player.getName())
        .build());
```

---

## Configuration reference

### Root fields and bases

The base is selected by `type`, which defaults to `material`. Bases are compiled before common
fields and components.

#### `material` base (default)

| Field      | Type   | Required | Description                                                        |
|------------|--------|----------|--------------------------------------------------------------------|
| `material` | string | yes      | Bukkit material name (`DIAMOND_SWORD`, `diamond-sword`, case-insensitive). Must be a non-air item material. |

#### `skull` base

```yaml
type: skull
source: texture-id
value: 0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef
```

| Field    | Type   | Required | Description |
|----------|--------|----------|-------------|
| `source` | string | yes      | One of `player`, `base64`, `texture-id`. |
| `value`  | string | yes      | Player name, base64 texture payload, or 64-character hex texture id. |

Validation of `value` runs at compile time when it contains no placeholders (`player` must match
`[A-Za-z0-9_]{1,16}`, `base64` must decode, `texture-id` must be 64 hex characters). When `value`
contains `{...}` placeholders, validation runs at build time; invalid resolved values produce a
plain player head instead of failing the build. Head profiles use deterministic UUIDs so identical
inputs produce identical profiles.

### Common fields

Applied to every item after the base is built.

| Field               | Type            | Default | Description |
|---------------------|-----------------|---------|-------------|
| `name`              | string          | none    | Display name, serialized with the configured `TextSerializer`. Italics are disabled by default. Blank names are ignored. |
| `item-name`         | string          | none    | Item name component rendered in inventory tooltips, serialized with the configured `TextSerializer`. Supports placeholders. Blank values are ignored. |
| `lore`              | list of strings | empty   | Lore lines serialized with the configured `TextSerializer`. Italics are disabled by default. |
| `amount`            | integer         | `1`     | Item stack size, must be between `1` and `99`. |
| `custom-model-data` | integer         | none    | Custom model data value. |
| `glow`              | boolean         | none    | Tri-state enchantment glint override: `true` forces glint, `false` forces no glint, absent keeps vanilla behavior. |
| `unbreakable`       | boolean         | `false` | Sets the unbreakable flag. |
| `hide-flags`        | list of strings | empty   | `ItemFlag` names in kebab-case, for example `hide-enchants`, `hide-attributes`, `hide-unbreakable`. |
| `hide-tooltip`      | boolean         | `false` | Hides the entire item tooltip when `true`. |
| `fire-resistant`    | boolean         | `false` | Prevents the item from burning in fire or lava when `true`. |
| `max-stack-size`    | integer         | none    | Overrides the maximum stack size, between `1` and `99`. |
| `rarity`            | string          | none    | `ItemRarity` name in kebab-case: `common`, `uncommon`, `rare` or `epic`. |
| `damage`            | integer         | none    | Current damage value for damageable items, `0` or greater. Ignored by non-damageable items. |
| `max-damage`        | integer         | none    | Maximum durability for damageable items, `1` or greater. Ignored by non-damageable items. |

String, integer, boolean and double fields are validated strictly: a wrong node shape, an
unparseable value or an out-of-range number returns a typed error instead of silently falling back
to the default. The default is used only when the field is absent or `null`.

### Components

Components live under the `components:` map. Each key is a component id (matched
case-insensitively); duplicate ids (including case variants such as `trim` and `TRIM`) are rejected.
Each component receives its own configuration value.

#### `enchantments`

```yaml
components:
  enchantments:
    - id: sharpness
      level: 5
    - id: minecraft:unbreaking
      level: 3
```

| Field   | Type    | Default | Description |
|---------|---------|---------|-------------|
| `id`    | string  | required | Enchantment registry key (`sharpness` or `minecraft:sharpness`). |
| `level` | integer | `1`      | Enchantment level, `1`–`255`. Applied bypassing vanilla level restrictions. |

On enchanted books (`ENCHANTED_BOOK`) the entries are written as stored enchantments, so the
same `enchantments` component works for regular items and books.

#### `attributes`

```yaml
components:
  attributes:
    - attribute: generic.max_health
      amount: 4
      operation: add_number
      slot: mainhand
```

| Field       | Type   | Required | Description |
|-------------|--------|----------|-------------|
| `attribute` | string | yes      | Attribute registry key, for example `generic.max_health` or `generic.attack_damage`. |
| `amount`    | number | no       | Finite number, defaults to `0.0`. |
| `operation` | string | yes      | One of `add_number`, `add_scalar`, `multiply_scalar_1`, `multiply_scalar`. |
| `slot`      | string | no       | Equipment slot group name, defaults to `any` (for example `mainhand`, `offhand`, `hand`, `head`, `chest`, `legs`, `feet`, `armor`). |
| `id`        | string | no       | Explicit modifier key. Without a namespace it uses the configured registry namespace (for example `attack-bonus` becomes `<namespace>:attack-bonus`); `namespace:key` is also accepted. |

Without `id`, modifier keys are generated as `<namespace>:attribute-<index>`, where the namespace
comes from `ItemBlueprintOptions`. Explicit and generated ids must be unique within the item's
`attributes` list.

#### `trim`

```yaml
components:
  trim:
    material: gold
    pattern: coast
```

| Field      | Type   | Required | Description |
|------------|--------|----------|-------------|
| `material` | string | yes      | Trim material registry key (`gold`, `iron`, `netherite`, ...). |
| `pattern`  | string | yes      | Trim pattern registry key (`coast`, `sentry`, `silence`, ...). |

#### `dyed-color`

```yaml
components:
  dyed-color: "#ff0000"
```

A single hex color string (`#RRGGBB` or `RRGGBB`) applied to leather armor color.

#### `banner-patterns`

```yaml
components:
  banner-patterns:
    - pattern: stripe_bottom
      color: red
    - pattern: cross
      color: blue
```

| Field     | Type   | Required | Description |
|-----------|--------|----------|-------------|
| `pattern` | string | yes      | Banner pattern registry key (`stripe_bottom`, `cross`, ...). |
| `color`   | string | yes      | Dye color in kebab-case (`red`, `light_blue`, ...). |

#### `potion`

```yaml
components:
  potion:
    type: water
    color: "#00ff00"
    effects:
      - type: speed
        duration: 100
        amplifier: 1
```

| Field     | Type   | Required | Description |
|-----------|--------|----------|-------------|
| `type`    | string | no       | Base `PotionType` in kebab-case (`water`, `awkward`, `night_vision`, ...). |
| `color`   | string | no       | Hex color override (`#RRGGBB` or `RRGGBB`). |
| `effects` | list   | no       | Custom effects (list of maps, see below). |

Effect entry:

| Field       | Type    | Default | Description |
|-------------|---------|---------|-------------|
| `type`      | string  | required | Mob effect registry key (`speed`, `minecraft:strength`, ...). |
| `duration`  | integer | `200`   | Duration in ticks; `-1` means infinite, otherwise `>= 0`. |
| `amplifier` | integer | `0`     | Effect amplifier, `0`–`255`. |

#### `custom-data`

```yaml
components:
  custom-data:
    item-id: sword
    greeting: "Hello {player}"
    "other-plugin:key": value
```

A map of keys to scalar values stored as `STRING` in the item's persistent data container. Keys
without a namespace use the namespace from `ItemBlueprintOptions` (default `item-blueprint`);
explicit `namespace:key` entries are supported. Keys must be valid lowercase namespaced keys;
values must be scalar (maps and lists are rejected) and may contain placeholders resolved at build
time.

The following components are optional built-ins: they are not part of `BuiltinPreset.BASIC`. Enable
them with `BuiltinPreset.EXTENDED`/`ALL` (or register them individually with
`BuiltinComponent.BOOK`, etc.).

#### `book`

```yaml
material: WRITTEN_BOOK
components:
  book:
    title: "Field Guide"
    author: "{player}"
    pages:
      - "First page"
      - "Hello {player}"
    generation: copy-of-original
```

| Field        | Type            | Default | Description |
|--------------|-----------------|---------|-------------|
| `title`      | string          | none    | Book title, serialized with the configured `TextSerializer`. Supports placeholders. |
| `author`     | string          | none    | Book author, serialized with the configured `TextSerializer`. Supports placeholders. |
| `pages`      | list of strings | none    | Written book pages, serialized with the configured `TextSerializer`. Supports placeholders. |
| `generation` | string          | none    | `BookMeta.Generation` in kebab-case: `original`, `copy-of-original`, `copy-of-copy`, `tattered`. |

Only applies to items with `BookMeta` (written books); other item types are left unchanged.

#### `firework`

```yaml
material: FIREWORK_ROCKET
components:
  firework:
    power: 2
    effects:
      - shape: ball
        colors: ["#ff0000", "#00ff00"]
        fade-colors: ["#0000ff"]
        trail: true
        flicker: true
```

| Field     | Type    | Default | Description |
|-----------|---------|---------|-------------|
| `power`   | integer | none    | Flight duration multiplier, `0`–`255`. |
| `effects` | list    | empty   | List of firework effect maps (see below). |

Firework effect entry:

| Field         | Type            | Default | Description |
|---------------|-----------------|---------|-------------|
| `shape`       | string          | `ball`  | One of `ball`, `ball-large`, `star`, `creeper`, `burst`. |
| `colors`      | list of strings | required | One or more hex colors (`#RRGGBB` or `RRGGBB`). Must not be empty. |
| `fade-colors` | list of strings | empty   | Optional fade hex colors. |
| `trail`       | boolean         | `false` | Adds the trail effect. |
| `flicker`     | boolean         | `false` | Adds the flicker effect. |

#### `firework-effect`

Configures firework stars (`FIREWORK_STAR`) with a single effect map using the same fields as an
entry of `firework.effects`:

```yaml
material: FIREWORK_STAR
components:
  firework-effect:
    shape: star
    colors: ["#123456"]
    fade-colors: ["#654321"]
```

#### `food`

Uses the Paper 1.21.1 food data component. Only configured fields are changed; omitted fields keep
the item's previous food values.

```yaml
material: APPLE
components:
  food:
    nutrition: 6
    saturation: 0.8
    can-always-eat: true
    eat-seconds: 1.2
```

| Field            | Type    | Default | Description |
|------------------|---------|---------|-------------|
| `nutrition`      | integer | none    | Hunger restored, `0` or greater. |
| `saturation`     | number  | none    | Saturation modifier, a non-negative finite number. |
| `can-always-eat` | boolean | none    | Whether the item can be eaten even when not hungry. |
| `eat-seconds`    | number  | none    | Time required to eat, a positive finite number of seconds. |

#### `tool`

Uses the Paper 1.21.1 tool data component. Only configured fields are changed; omitted fields keep
the item's previous tool values.

```yaml
material: DIAMOND_PICKAXE
components:
  tool:
    default-mining-speed: 8.0
    damage-per-block: 2
    rules:
      - blocks: [stone, deepslate]
        speed: 12.0
        correct-for-drops: true
      - tag: mineable/pickaxe
        speed: 6.0
```

| Field                  | Type    | Default | Description |
|------------------------|---------|---------|-------------|
| `default-mining-speed` | number  | none    | Non-negative finite mining speed. |
| `damage-per-block`     | integer | none    | Durability damage per broken block, `0` or greater. |
| `rules`                | list    | empty   | List of tool rule maps. |

Tool rule entry:

| Field              | Type            | Default | Description |
|--------------------|-----------------|---------|-------------|
| `blocks`           | list of strings | one of | Block material names (for example `stone`, `deepslate`). Must not be empty. |
| `tag`              | string          | one of | Block tag key (for example `mineable/pickaxe`). |
| `speed`            | number          | none    | Non-negative finite mining speed override. |
| `correct-for-drops` | boolean        | none    | Whether blocks drop items when mined with this tool. |

Each rule must define exactly one of `blocks` or `tag`.

### Component order and no-op behavior

- At build time the item is created from the base, then common fields are applied, then components
  are applied in the order they appear in the `components` map.
- Components that do not match the item's metadata type silently do nothing (for example a
  `trim` on a non-armor item, a `potion` on a non-potion item, or `banner-patterns` on a non-banner
  item). Parsing and validation of their configuration still happen at compile time.
- Missing (`null`/absent) component values and empty component lists are no-ops and do not touch
  item metadata.
- Common fields only modify fields that are present in the config; custom bases should return a
  clean `ItemStack`.

### Performance notes

- Compilation is the cold path (config load/`/reload`); `ItemBlueprint.build(...)` is the hot path.
  Static names, static lore lines and immutable Bukkit values (`AttributeModifier`, `ArmorTrim`,
  `PotionEffect`, `Pattern`, `Color`) are prepared at compile time.
- Built-in components and common fields implement `CompiledMetaComponent`, so consecutive meta
  changes share a single `getItemMeta`/`setItemMeta` cycle per build. Components return `false`
  from `applyMeta` when they do not apply to the item type, and `setItemMeta` is skipped when no
  stage changed the meta. A custom legacy `CompiledComponent` flushes pending meta before running,
  preserving application order.
- Blueprints with no common fields and no components never clone item meta.
- Mixed lore lines with placeholders only re-serialize the dynamic lines on each build; static
  lines reuse their compiled components.
- Static skull profiles precompute their deterministic UUID and texture property at compile time.
  Dynamic `base64`/`texture-id` skull values use a bounded (128 entries per source) per-base LRU
  cache of immutable profile data. Online `player` profiles are always resolved live.
- For repeated dynamic text (for example menu text with placeholders), wrap any serializer with
  `new CachingTextSerializer(delegate, 256)` and reuse the same instance across builds. It is an
  opt-in decorator: it adds memory and lookup overhead, so avoid it for unique text.

---

## Built-in presets and selective registration

Built-ins are opt-in. `ItemBlueprintRegistry.create(...)` remains a shortcut for the `BASIC`
preset, while `ItemBlueprintRegistry.builder()` starts with nothing registered so you can pick
exactly what your plugin supports:

```java
final ItemBlueprintRegistry registry = ItemBlueprintRegistry.builder()
        .preset(BuiltinPreset.BASIC)                              // basic bases + components
        .component(BuiltinComponent.BOOK, BuiltinComponent.FIREWORK) // opt-in extras
        .component("lore-footer", new LoreFooterComponent())    // custom component
        .base("custom", customBase)                              // custom base
        .namespace("my-plugin")
        .textSerializer(TextSerializers.legacyAmpersand(true))
        .lenientComponents()
        .build();
```

| Preset     | Bases | Components |
|------------|-------|------------|
| `BASIC`    | `material`, `skull` | `enchantments`, `attributes`, `trim`, `dyed-color`, `banner-patterns`, `potion`, `custom-data` |
| `EXTENDED` | `material`, `skull` | everything in `BASIC` plus `book`, `firework`, `firework-effect`, `food`, `tool` |
| `ALL`      | every built-in base | every built-in component |

- Catalog enums `BuiltinBase` and `BuiltinComponent` list every built-in with its configuration id.
- Presets and catalog entries can also be added to an existing registry:
  `BuiltinPreset.EXTENDED.apply(registry)`, `BuiltinComponent.BOOK.register(registry)` or
  `BuiltinBase.SKULL.register(registry)`. `preset.apply(...)` skips ids that are already registered,
  so custom registrations are never overwritten.
- A custom `.base(id, ...)` / `.component(id, ...)` registration overrides a selected built-in with
  the same id, which makes it easy to replace a default implementation while keeping a preset.
  Duplicate custom ids still throw `IllegalStateException`.
- `EXTENDED` is cumulative (it includes `BASIC`); `ALL` is the explicit "everything" preset.
- When strict component mode is on and a known built-in base/component is used without being
  registered, the `UNKNOWN_TYPE` error names the catalog entry and the preset(s) that include it
  (for example `BuiltinComponent.BOOK (included in BuiltinPreset.EXTENDED and BuiltinPreset.ALL)`).

## Options

Options can be passed to `ItemBlueprintRegistry.create(ItemBlueprintOptions)` or configured
directly on `ItemBlueprintRegistry.builder()` (`.textSerializer(...)`, `.namespace(...)`,
`.strictComponents(...)`, `.lenientComponents()`):

```java
final ItemBlueprintRegistry registry = ItemBlueprintRegistry.create(ItemBlueprintOptions.builder()
        .textSerializer(TextSerializers.legacyAmpersand(true)) // optional hex color support
        .namespace("my-plugin")                                 // keys for custom-data/attributes
        .lenientComponents()                                    // skip unknown component ids
        .build());
```

| Option             | Default                    | Description |
|--------------------|----------------------------|-------------|
| `textSerializer`   | `TextSerializers.miniMessage()` | Serializer used for names, item names, lore and book text. |
| `namespace`        | `item-blueprint`           | Namespace for generated keys; must match `[a-z0-9._-]+`. |
| `strictComponents` | `true`                     | Unknown component ids fail compilation with `UNKNOWN_TYPE`. |

With `strictComponents(false)` / `lenientComponents()` unknown components (including known but
unregistered built-in components) are logged at warning level and skipped; all other component
errors are still reported. `resetToDefaults()` clears registrations and registers the `BASIC` preset
again using the registry's options.

---

## Error handling

`compile` and the SPI return `BlueprintResponse<T>`. On failure, `result()` is one of:

| Result          | Meaning |
|-----------------|---------|
| `MISSING_FIELD` | A required field is missing or blank. |
| `UNKNOWN_TYPE`  | Unknown base type, component id or registry key. |
| `INVALID_VALUE` | Wrong value type, format or out-of-range value. |
| `INVALID_SHAPE` | Wrong node shape (for example a scalar where a map or list is required). |

`path()` points to the offending YAML location, using dots for fields and `[index]` for list
entries, for example `material`, `components.enchantments[0].level`,
`components.trim.material`, or `components.banner-patterns[0].color`. `propagate(prefix)` prepends
a path segment while preserving these formats, and `orElseThrow()` throws an
`IllegalStateException` containing `[path] message`.

For `UNKNOWN_TYPE` errors, if the base type or component id matches a built-in that is not
registered, the message names the corresponding `BuiltinBase` or `BuiltinComponent` entry and the
preset(s) that include it, so config authors know exactly what to enable.

For integrators that validate config keys before compiling, `ItemBlueprintRegistry.sharedItemFieldNames()`
returns the shared top-level keys understood by the library (`type`, `components` and all common
fields). Base-specific keys depend on the selected base.

---

## Placeholders

Text may contain `{key}` placeholders. Keys match `[a-z0-9_-]+`; unknown placeholders and malformed
braces are left untouched. Values are substituted in a single pass, so replacement values are never
re-resolved. Placeholders are resolved at build time in names, item names, lore, skull values,
custom data values and book title/author/pages.

`BlueprintContext` resolves tokens with a precomputed hash table and allocates a builder only when
at least one replacement occurs. Contexts can be built with the fluent builder or convenience
factories:

```java
final BlueprintContext context = BlueprintContext.of("player", "Steve", "price", "100");
```

`of(...)` also accepts a `Map<String, String>`, and the builder supports alternating varargs pairs
and integer values (`placeholder("price", 100)`).

---

## Extending item-blueprint

### Custom component

```java
public final class LoreFooterComponent implements ItemComponent {

    @Override
    public @NotNull BlueprintResponse<CompiledComponent> compile(final @NotNull ConfigurationNode node) {
        if (!node.isMap()) {
            return BlueprintResponse.error(BlueprintResult.INVALID_SHAPE, "", "Expected a map.");
        }
        final BlueprintResponse<String> text = ConfigNodes.requiredString(node, "text");
        if (!text.isSuccess()) {
            return text.propagate("");
        }
        final String raw = text.value();
        return BlueprintResponse.success(new CompiledMetaComponent() {
            @Override
            public boolean applyMeta(final ItemStack itemStack, final ItemMeta meta, final BlueprintContext context) {
                // mutate meta here; return false when nothing changed so setItemMeta can be skipped
                return true;
            }
        });
    }
}

registry.components().register("lore-footer", new LoreFooterComponent());
```

Return paths relative to the component value; the registry prefixes `components.<id>`.
Implementing `CompiledMetaComponent` lets your component share the meta cycle with built-ins;
plain `CompiledComponent` lambdas still work and simply flush pending meta before running.

### Custom base

```java
registry.bases().register("custom", node -> {
    // validate node, then return BlueprintResponse.success(context -> new ItemStack(Material.STONE));
});
```

### Custom text serializer

`TextSerializer` is a functional interface: `Component serialize(String raw)`. Pass it to
`ItemBlueprintRegistry.create(serializer)`, `ItemBlueprintRegistry.builder().textSerializer(...)`
or `ItemBlueprintOptions.builder().textSerializer(...)`.
Wrap it in `new CachingTextSerializer(serializer, maxEntries)` when repeated dynamic texts justify
a bounded LRU cache.

Registering an id that is already taken throws `IllegalStateException`; blank ids throw
`IllegalArgumentException`. Use `unregister(id)` before re-registering, or register a new registry.
Existing SPI interfaces (`ItemBase`, `ItemComponent`, `TextSerializer`) are preserved without
breaking signature changes.

---

## Building and testing

Run the full check (compilation with lint, unit tests and MockBukkit integration tests):

```bash
./gradlew check
```

The test suite uses JUnit Jupiter and MockBukkit (`mockbukkit-v1.21`). `./gradlew javadoc` builds the
API documentation; sources and javadoc jars are produced automatically by `./gradlew build`.

---

## Contributing

1. Fork the repository.
2. Create a branch: `git checkout -b feature/my-feature` or `git checkout -b fix/my-fix`
3. Commit your changes and open a Pull Request.

Please follow the existing code style:
- Use `this.` for all instance field references.
- Use `final` on parameters, local variables and fields wherever applicable.
- Respect the module boundaries — `base`/`component` stay parsing-only, no menu or plugin-specific logic.
- No breaking changes to existing SPI interfaces (`ItemBase`, `ItemComponent`, `TextSerializer`) without prior discussion.

### Library Philosophy

item-blueprint is designed to be a **general-purpose** item parser, not a menu framework or a
plugin-specific tool.
Pull requests that push the library toward a specific use case — inventory/GUI rendering, click
handling, economy hooks, or similar — will be automatically rejected; that's what
[`layout`](https://github.com/Bytephoria/layout) and `layout-ui` are for.
If you need those kinds of features, you have two supported paths:

- **Register your own base/component** via the SPI. The library is built specifically to be
  extended without touching its core.
- **Fork the project** if your use case requires tighter integration or custom behavior.

---

## License

This project is released under the [MIT License](license).
You are free to use, modify, and distribute it with attribution.
