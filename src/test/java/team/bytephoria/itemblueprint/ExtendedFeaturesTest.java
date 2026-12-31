package team.bytephoria.itemblueprint;

import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.FireworkEffectMeta;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.inventory.meta.BookMetaMock;
import team.bytephoria.itemblueprint.base.builtin.MaterialBase;
import team.bytephoria.itemblueprint.common.CommonFieldsParser;
import team.bytephoria.itemblueprint.component.CompiledComponent;
import team.bytephoria.itemblueprint.component.CompiledMetaComponent;
import team.bytephoria.itemblueprint.component.builtin.BookComponent;
import team.bytephoria.itemblueprint.context.BlueprintContext;
import team.bytephoria.itemblueprint.text.TextSerializers;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExtendedFeaturesTest {

    @BeforeAll
    static void setUp() {
        MockBukkit.mock();
    }

    @AfterAll
    static void tearDown() {
        MockBukkit.unmock();
    }

    private static ItemBlueprintRegistry allRegistry() {
        return ItemBlueprintRegistry.builder()
                .preset(BuiltinPreset.ALL)
                .textSerializer(TextSerializers.plain())
                .build();
    }

    private static BlueprintResponse<ItemBlueprint> compileAll(final String yaml) {
        return allRegistry().compile(TestSupport.yaml(yaml));
    }

    private static ItemBlueprint compile(final String yaml) {
        return allRegistry().compile(TestSupport.yaml(yaml)).orElseThrow();
    }

    private static void assertError(
            final BlueprintResponse<?> response,
            final BlueprintResult result,
            final String path
    ) {
        assertFalse(response.isSuccess(), "Expected failure but got success");
        assertEquals(result, response.result());
        assertEquals(path, response.path());
    }

    // --- presets and builder ---

    @Test
    void builderStartsWithoutBuiltins() {
        final ItemBlueprintRegistry registry = ItemBlueprintRegistry.builder().build();

        assertTrue(registry.bases().registeredIds().isEmpty());
        assertTrue(registry.components().registeredIds().isEmpty());
    }

    @Test
    void createRegistersOnlyBasicPreset() {
        final ItemBlueprintRegistry registry = ItemBlueprintRegistry.create(TextSerializers.plain());

        assertEquals(Set.of("material", "skull"), registry.bases().registeredIds());
        assertEquals(Set.of(
                "enchantments",
                "attributes",
                "trim",
                "dyed-color",
                "banner-patterns",
                "potion",
                "custom-data"
        ), registry.components().registeredIds());
        assertFalse(registry.components().isRegistered("book"));
        assertFalse(registry.components().isRegistered("firework"));
        assertFalse(registry.components().isRegistered("food"));
    }

    @Test
    void builderRegistersSelectedPresetsAndBuiltins() {
        final ItemBlueprintRegistry registry = ItemBlueprintRegistry.builder()
                .preset(BuiltinPreset.BASIC)
                .base(BuiltinBase.MATERIAL)
                .component(BuiltinComponent.BOOK)
                .textSerializer(TextSerializers.plain())
                .build();

        assertTrue(registry.bases().isRegistered("material"));
        assertTrue(registry.components().isRegistered("book"));
        assertFalse(registry.components().isRegistered("firework"));
    }

    @Test
    void extendedPresetIncludesBasicAndOptionalComponents() {
        final ItemBlueprintRegistry registry = ItemBlueprintRegistry.builder()
                .preset(BuiltinPreset.EXTENDED)
                .textSerializer(TextSerializers.plain())
                .build();

        assertEquals(Set.of("material", "skull"), registry.bases().registeredIds());
        assertTrue(registry.components().isRegistered("enchantments"));
        assertTrue(registry.components().isRegistered("book"));
        assertTrue(registry.components().isRegistered("firework"));
        assertTrue(registry.components().isRegistered("firework-effect"));
        assertTrue(registry.components().isRegistered("food"));
        assertTrue(registry.components().isRegistered("tool"));
    }

    @Test
    void allPresetRegistersEveryBuiltin() {
        final ItemBlueprintRegistry registry = allRegistry();

        for (final BuiltinBase base : BuiltinBase.values()) {
            assertTrue(registry.bases().isRegistered(base.id()), base.id());
        }
        for (final BuiltinComponent component : BuiltinComponent.values()) {
            assertTrue(registry.components().isRegistered(component.id()), component.id());
        }
    }

    @Test
    void builderCustomComponentsAndOptionsReachBuiltins() {
        final AtomicBoolean compiled = new AtomicBoolean();
        final ItemBlueprintRegistry registry = ItemBlueprintRegistry.builder()
                .preset(BuiltinPreset.BASIC)
                .namespace("my-plugin")
                .component("custom", node -> {
                    compiled.set(true);
                    return BlueprintResponse.success((itemStack, context) -> { });
                })
                .textSerializer(TextSerializers.plain())
                .build();

        final ItemBlueprint blueprint = registry.compile(TestSupport.yaml("""
                material: DIAMOND_SWORD
                components:
                  attributes:
                    - attribute: generic.attack_damage
                      amount: 1
                      operation: add_number
                  custom: {}
                """)).orElseThrow();
        final ItemMeta meta = blueprint.build().getItemMeta();
        assertNotNull(meta);
        assertTrue(compiled.get());
        assertTrue(meta.getAttributeModifiers().values().stream()
                .map(AttributeModifier::getKey)
                .anyMatch(key -> key.equals(new NamespacedKey("my-plugin", "attribute-0"))));
    }

    @Test
    void presetApplyDoesNotOverwriteCustomRegistrations() {
        final ItemBlueprintRegistry registry = ItemBlueprintRegistry.builder()
                .base(BuiltinBase.MATERIAL)
                .textSerializer(TextSerializers.plain())
                .build();
        final AtomicBoolean customBookUsed = new AtomicBoolean();
        registry.components().register("book", node -> {
            customBookUsed.set(true);
            return BlueprintResponse.success((itemStack, context) -> { });
        });

        BuiltinPreset.EXTENDED.apply(registry);

        assertTrue(registry.components().isRegistered("book"));
        assertTrue(registry.components().isRegistered("firework"));
        final ItemBlueprint blueprint = registry.compile(TestSupport.yaml("""
                material: WRITTEN_BOOK
                components:
                  book: custom-value
                """)).orElseThrow();
        assertEquals(Material.WRITTEN_BOOK, blueprint.build().getType());
        assertTrue(customBookUsed.get());
    }

    @Test
    void builderCustomRegistrationsOverrideSelectedBuiltins() {
        final AtomicBoolean customBaseUsed = new AtomicBoolean();
        final AtomicBoolean customComponentUsed = new AtomicBoolean();

        final ItemBlueprintRegistry registry = ItemBlueprintRegistry.builder()
                .preset(BuiltinPreset.BASIC)
                .base("material", node -> {
                    customBaseUsed.set(true);
                    return BlueprintResponse.success(context -> new ItemStack(Material.DIRT));
                })
                .component("enchantments", node -> {
                    customComponentUsed.set(true);
                    return BlueprintResponse.success((itemStack, context) -> { });
                })
                .build();

        final ItemBlueprint blueprint = registry.compile(TestSupport.yaml("""
                material: DIAMOND
                components:
                  enchantments: anything
                """)).orElseThrow();
        assertEquals(Material.DIRT, blueprint.build().getType());
        assertTrue(customBaseUsed.get());
        assertTrue(customComponentUsed.get());
    }

    @Test
    void builderRejectsDuplicateCustomIds() {
        assertThrows(IllegalStateException.class, () -> ItemBlueprintRegistry.builder()
                .component("custom", node -> BlueprintResponse.success((itemStack, context) -> { }))
                .component("custom", node -> BlueprintResponse.success((itemStack, context) -> { }))
                .build());
        assertThrows(IllegalStateException.class, () -> ItemBlueprintRegistry.builder()
                .base("custom", node -> BlueprintResponse.success(context -> new ItemStack(Material.STONE)))
                .base("custom", node -> BlueprintResponse.success(context -> new ItemStack(Material.STONE)))
                .build());
        assertThrows(IllegalArgumentException.class, () -> ItemBlueprintRegistry.builder()
                .component("  ", node -> BlueprintResponse.success((itemStack, context) -> { }))
                .build());
    }

    @Test
    void missingBuiltinBaseErrorSuggestsCatalogEntries() {
        final ItemBlueprintRegistry registry = ItemBlueprintRegistry.builder()
                .base(BuiltinBase.MATERIAL)
                .build();
        final BlueprintResponse<ItemBlueprint> response = registry.compile(TestSupport.yaml("""
                type: skull
                source: player
                value: Steve
                """));

        assertError(response, BlueprintResult.UNKNOWN_TYPE, "type");
        assertTrue(response.message().contains("BuiltinBase.SKULL"), response.message());
        assertTrue(response.message().contains("BuiltinPreset.BASIC"), response.message());
    }

    @Test
    void missingBuiltinComponentErrorSuggestsCatalogEntries() {
        final ItemBlueprintRegistry registry = ItemBlueprintRegistry.builder()
                .base(BuiltinBase.MATERIAL)
                .build();
        final BlueprintResponse<ItemBlueprint> response = registry.compile(TestSupport.yaml("""
                material: WRITTEN_BOOK
                components:
                  book:
                    title: Test
                """));

        assertError(response, BlueprintResult.UNKNOWN_TYPE, "components.book");
        assertTrue(response.message().contains("BuiltinComponent.BOOK"), response.message());
        assertTrue(response.message().contains("BuiltinPreset.EXTENDED"), response.message());
    }

    @Test
    void sharedItemFieldNamesExposeCommonAndStructuralKeys() {
        final Set<String> fields = ItemBlueprintRegistry.sharedItemFieldNames();

        assertTrue(fields.contains("type"));
        assertTrue(fields.contains("components"));
        assertTrue(fields.contains("name"));
        assertTrue(fields.contains("item-name"));
        assertTrue(fields.contains("hide-tooltip"));
        assertTrue(fields.contains("max-stack-size"));
        assertTrue(fields.contains("rarity"));
        assertTrue(fields.contains("damage"));
        assertTrue(fields.contains("max-damage"));
        assertFalse(fields.contains("material"));
        assertFalse(fields.contains("source"));
    }

    @Test
    void lenientModeSkipsUnregisteredBuiltins() {
        final ItemBlueprintRegistry registry = ItemBlueprintRegistry.builder()
                .base(BuiltinBase.MATERIAL)
                .lenientComponents()
                .build();
        final BlueprintResponse<ItemBlueprint> response = registry.compile(TestSupport.yaml("""
                material: WRITTEN_BOOK
                components:
                  book:
                    title: Test
                """));

        assertTrue(response.isSuccess());
        assertEquals(Material.WRITTEN_BOOK, response.orElseThrow().build().getType());
    }

    // --- new common fields ---

    @Test
    void buildsExtendedCommonFields() {
        final CompiledComponent compiled = CommonFieldsParser.compile(TestSupport.yaml("""
                item-name: "Item {player}"
                hide-tooltip: true
                fire-resistant: true
                max-stack-size: 16
                rarity: epic
                damage: 5
                max-damage: 100
                """), TextSerializers.plain()).orElseThrow();
        assertTrue(compiled instanceof CompiledMetaComponent);

        final ItemStack stack = new ItemStack(Material.DIAMOND_SWORD);
        final ItemMeta meta = stack.getItemMeta();
        assertNotNull(meta);
        final boolean changed = ((CompiledMetaComponent) compiled).applyMeta(
                stack,
                meta,
                BlueprintContext.of("player", "Steve")
        );
        assertTrue(changed);
        assertEquals("Item Steve", PlainTextComponentSerializer.plainText().serialize(meta.itemName()));
        assertTrue(meta.isHideTooltip());
        assertTrue(meta.isFireResistant());
        assertEquals(16, meta.getMaxStackSize());
        assertEquals(ItemRarity.EPIC, meta.getRarity());
        final Damageable damageable = (Damageable) meta;
        assertEquals(5, damageable.getDamage());
        assertEquals(100, damageable.getMaxDamage());
    }

    @Test
    void glowCanBeExplicitlyDisabled() {
        final ItemBlueprint blueprint = compile("""
                material: STONE
                glow: false
                """);
        assertNotNull(blueprint.build().getItemMeta());
    }

    @Test
    void validatesExtendedCommonFields() {
        assertError(compileAll("material: STONE\nitem-name:\n  nested: value\n"), BlueprintResult.INVALID_VALUE, "item-name");
        assertError(compileAll("material: STONE\nhide-tooltip: maybe\n"), BlueprintResult.INVALID_VALUE, "hide-tooltip");
        assertError(compileAll("material: STONE\nfire-resistant: 1\n"), BlueprintResult.INVALID_VALUE, "fire-resistant");
        assertError(compileAll("material: STONE\nmax-stack-size: 0\n"), BlueprintResult.INVALID_VALUE, "max-stack-size");
        assertError(compileAll("material: STONE\nmax-stack-size: 100\n"), BlueprintResult.INVALID_VALUE, "max-stack-size");
        assertError(compileAll("material: STONE\nrarity: legendary\n"), BlueprintResult.INVALID_VALUE, "rarity");
        assertError(compileAll("material: STONE\ndamage: -1\n"), BlueprintResult.INVALID_VALUE, "damage");
        assertError(compileAll("material: STONE\nmax-damage: 0\n"), BlueprintResult.INVALID_VALUE, "max-damage");
        assertError(compileAll("material: STONE\ndamage: many\n"), BlueprintResult.INVALID_VALUE, "damage");
    }

    // --- enchantments on storage meta ---

    @Test
    void enchantmentsApplyToEnchantedBooksAsStoredEnchantments() {
        final ItemBlueprint blueprint = compile("""
                material: ENCHANTED_BOOK
                components:
                  enchantments:
                    - id: sharpness
                      level: 4
                    - id: unbreaking
                      level: 2
                """);

        final EnchantmentStorageMeta meta = (EnchantmentStorageMeta) blueprint.build().getItemMeta();
        assertNotNull(meta);
        final var registry = io.papermc.paper.registry.RegistryAccess.registryAccess()
                .getRegistry(io.papermc.paper.registry.RegistryKey.ENCHANTMENT);
        assertEquals(4, meta.getStoredEnchantLevel(registry.get(NamespacedKey.minecraft("sharpness"))));
        assertEquals(2, meta.getStoredEnchantLevel(registry.get(NamespacedKey.minecraft("unbreaking"))));
        assertFalse(meta.hasEnchant(registry.get(NamespacedKey.minecraft("sharpness"))));
    }

    // --- attribute modifier ids ---

    @Test
    void attributesSupportExplicitModifierIds() {
        final ItemBlueprint blueprint = compile("""
                material: DIAMOND_SWORD
                components:
                  attributes:
                    - attribute: generic.max_health
                      amount: 4
                      operation: add_number
                      id: custom:max-health
                    - attribute: generic.attack_damage
                      amount: 2
                      operation: add_number
                      id: attack-bonus
                    - attribute: generic.armor
                      amount: 1
                      operation: add_number
                """);

        final ItemMeta meta = blueprint.build().getItemMeta();
        assertNotNull(meta);
        final Set<NamespacedKey> keys = meta.getAttributeModifiers().values().stream()
                .map(AttributeModifier::getKey)
                .collect(Collectors.toSet());
        assertTrue(keys.contains(NamespacedKey.fromString("custom:max-health")));
        assertTrue(keys.contains(new NamespacedKey("item-blueprint", "attack-bonus")));
        assertTrue(keys.contains(new NamespacedKey("item-blueprint", "attribute-2")));
    }

    @Test
    void reportsAttributeModifierIdErrors() {
        assertError(compileAll("""
                material: STONE
                components:
                  attributes:
                    - attribute: generic.max_health
                      amount: 1
                      operation: add_number
                      id: "Bad Id!"
                """), BlueprintResult.INVALID_VALUE, "components.attributes[0].id");
        assertError(compileAll("""
                material: STONE
                components:
                  attributes:
                    - attribute: generic.max_health
                      amount: 1
                      operation: add_number
                      id: ""
                """), BlueprintResult.MISSING_FIELD, "components.attributes[0].id");
        assertError(compileAll("""
                material: STONE
                components:
                  attributes:
                    - attribute: generic.max_health
                      amount: 1
                      operation: add_number
                      id: duplicate
                    - attribute: generic.max_health
                      amount: 2
                      operation: add_number
                      id: duplicate
                """), BlueprintResult.INVALID_VALUE, "components.attributes[1].id");
    }

    // --- book ---

    @Test
    void buildsWrittenBooksWithPlaceholders() {
        final BlueprintResponse<CompiledComponent> compiledResponse = new BookComponent(TextSerializers.plain())
                .compile(TestSupport.yaml("""
                        title: "Title for {player}"
                        author: "Author {player}"
                        pages:
                          - "First page"
                          - "Hello {player}"
                        generation: copy-of-original
                        """));
        assertTrue(compiledResponse.isSuccess());
        final CompiledComponent compiled = compiledResponse.orElseThrow();
        assertTrue(compiled instanceof CompiledMetaComponent);

        final RecordingBookMeta meta = new RecordingBookMeta();
        final boolean changed = ((CompiledMetaComponent) compiled).applyMeta(
                new ItemStack(Material.WRITTEN_BOOK),
                meta,
                BlueprintContext.of("player", "Steve")
        );
        assertTrue(changed);
        assertEquals("Title for Steve", PlainTextComponentSerializer.plainText().serialize(meta.recordedTitle));
        assertEquals("Author Steve", PlainTextComponentSerializer.plainText().serialize(meta.recordedAuthor));
        assertEquals(
                List.of("First page", "Hello Steve"),
                meta.recordedPages.stream()
                        .map(PlainTextComponentSerializer.plainText()::serialize)
                        .toList()
        );
        assertEquals(BookMeta.Generation.COPY_OF_ORIGINAL, meta.recordedGeneration);
    }

    @Test
    void reportsBookErrors() {
        assertError(compileAll("""
                material: WRITTEN_BOOK
                components:
                  book: nope
                """), BlueprintResult.INVALID_SHAPE, "components.book");
        assertError(compileAll("""
                material: WRITTEN_BOOK
                components:
                  book:
                    pages: nope
                """), BlueprintResult.INVALID_SHAPE, "components.book.pages");
        assertError(compileAll("""
                material: WRITTEN_BOOK
                components:
                  book:
                    pages:
                      - ok
                      - [nested]
                """), BlueprintResult.INVALID_VALUE, "components.book.pages[1]");
        assertError(compileAll("""
                material: WRITTEN_BOOK
                components:
                  book:
                    generation: ancient
                """), BlueprintResult.INVALID_VALUE, "components.book.generation");
        assertError(compileAll("""
                material: WRITTEN_BOOK
                components:
                  book:
                    title:
                      nested: value
                """), BlueprintResult.INVALID_VALUE, "components.book.title");
    }

    // --- fireworks ---

    @Test
    void buildsFireworkRockets() {
        final ItemBlueprint blueprint = compile("""
                material: FIREWORK_ROCKET
                components:
                  firework:
                    power: 2
                    effects:
                      - shape: ball
                        colors:
                          - "#ff0000"
                          - 00ff00
                        fade-colors:
                          - "#0000ff"
                        trail: true
                        flicker: true
                """);

        final FireworkMeta meta = (FireworkMeta) blueprint.build().getItemMeta();
        assertNotNull(meta);
        assertEquals(2, meta.getPower());
        assertEquals(1, meta.getEffectsSize());
        final FireworkEffect effect = meta.getEffects().get(0);
        assertEquals(FireworkEffect.Type.BALL, effect.getType());
        assertTrue(effect.getColors().contains(Color.fromRGB(0xFF0000)));
        assertTrue(effect.getColors().contains(Color.fromRGB(0x00FF00)));
        assertTrue(effect.getFadeColors().contains(Color.fromRGB(0x0000FF)));
        assertTrue(effect.hasTrail());
        assertTrue(effect.hasFlicker());
    }

    @Test
    void buildsFireworkStars() {
        final ItemBlueprint blueprint = compile("""
                material: FIREWORK_STAR
                components:
                  firework-effect:
                    shape: star
                    colors:
                      - "#123456"
                    fade-colors: []
                """);

        final FireworkEffectMeta meta = (FireworkEffectMeta) blueprint.build().getItemMeta();
        assertNotNull(meta);
        assertTrue(meta.hasEffect());
        assertEquals(FireworkEffect.Type.STAR, meta.getEffect().getType());
        assertEquals(java.util.List.of(Color.fromRGB(0x123456)), meta.getEffect().getColors());
        assertTrue(meta.getEffect().getFadeColors().isEmpty());
    }

    @Test
    void reportsFireworkErrors() {
        assertError(compileAll("""
                material: FIREWORK_ROCKET
                components:
                  firework: nope
                """), BlueprintResult.INVALID_SHAPE, "components.firework");
        assertError(compileAll("""
                material: FIREWORK_ROCKET
                components:
                  firework:
                    power: 256
                """), BlueprintResult.INVALID_VALUE, "components.firework.power");
        assertError(compileAll("""
                material: FIREWORK_ROCKET
                components:
                  firework:
                    effects: nope
                """), BlueprintResult.INVALID_SHAPE, "components.firework.effects");
        assertError(compileAll("""
                material: FIREWORK_ROCKET
                components:
                  firework:
                    effects:
                      - nope
                """), BlueprintResult.INVALID_SHAPE, "components.firework.effects[0]");
        assertError(compileAll("""
                material: FIREWORK_ROCKET
                components:
                  firework:
                    effects:
                      - shape: ball
                """), BlueprintResult.MISSING_FIELD, "components.firework.effects[0].colors");
        assertError(compileAll("""
                material: FIREWORK_ROCKET
                components:
                  firework:
                    effects:
                      - colors: []
                """), BlueprintResult.MISSING_FIELD, "components.firework.effects[0].colors");
        assertError(compileAll("""
                material: FIREWORK_ROCKET
                components:
                  firework:
                    effects:
                      - shape: triangle
                        colors:
                          - "#ffffff"
                """), BlueprintResult.INVALID_VALUE, "components.firework.effects[0].shape");
        assertError(compileAll("""
                material: FIREWORK_ROCKET
                components:
                  firework:
                    effects:
                      - colors:
                          - not-a-color
                """), BlueprintResult.INVALID_VALUE, "components.firework.effects[0].colors[0]");
        assertError(compileAll("""
                material: FIREWORK_ROCKET
                components:
                  firework:
                    effects:
                      - shape: ball
                        colors:
                          - "#ffffff"
                        trail: maybe
                """), BlueprintResult.INVALID_VALUE, "components.firework.effects[0].trail");
    }

    @Test
    void reportsFireworkEffectErrors() {
        assertError(compileAll("""
                material: FIREWORK_STAR
                components:
                  firework-effect: nope
                """), BlueprintResult.INVALID_SHAPE, "components.firework-effect");
        assertError(compileAll("""
                material: FIREWORK_STAR
                components:
                  firework-effect:
                    shape: star
                """), BlueprintResult.MISSING_FIELD, "components.firework-effect.colors");
        assertError(compileAll("""
                material: FIREWORK_STAR
                components:
                  firework-effect:
                    colors:
                      - "#ffffff"
                    fade-colors: nope
                """), BlueprintResult.INVALID_SHAPE, "components.firework-effect.fade-colors");
    }

    // --- food ---

    @Test
    void compilesValidFoodComponent() {
        final BlueprintResponse<ItemBlueprint> response = compileAll("""
                material: APPLE
                components:
                  food:
                    nutrition: 6
                    saturation: 0.8
                    can-always-eat: true
                    eat-seconds: 1.2
                """);
        assertTrue(response.isSuccess(), response.message());
    }

    @Test
    void reportsFoodErrors() {
        assertError(compileAll("""
                material: APPLE
                components:
                  food: nope
                """), BlueprintResult.INVALID_SHAPE, "components.food");
        assertError(compileAll("""
                material: APPLE
                components:
                  food:
                    nutrition: -1
                """), BlueprintResult.INVALID_VALUE, "components.food.nutrition");
        assertError(compileAll("""
                material: APPLE
                components:
                  food:
                    saturation: -0.5
                """), BlueprintResult.INVALID_VALUE, "components.food.saturation");
        assertError(compileAll("""
                material: APPLE
                components:
                  food:
                    eat-seconds: 0
                """), BlueprintResult.INVALID_VALUE, "components.food.eat-seconds");
        assertError(compileAll("""
                material: APPLE
                components:
                  food:
                    can-always-eat: sometimes
                """), BlueprintResult.INVALID_VALUE, "components.food.can-always-eat");
    }

    // --- tool ---

    @Test
    void compilesValidToolComponent() {
        final BlueprintResponse<ItemBlueprint> response = compileAll("""
                material: DIAMOND_PICKAXE
                components:
                  tool:
                    default-mining-speed: 8.0
                    damage-per-block: 2
                    rules:
                      - blocks:
                          - stone
                          - deepslate
                        speed: 12.0
                        correct-for-drops: true
                """);
        assertTrue(response.isSuccess(), response.message());
    }

    @Test
    void reportsToolErrors() {
        assertError(compileAll("""
                material: DIAMOND_PICKAXE
                components:
                  tool: nope
                """), BlueprintResult.INVALID_SHAPE, "components.tool");
        assertError(compileAll("""
                material: DIAMOND_PICKAXE
                components:
                  tool:
                    default-mining-speed: -1
                """), BlueprintResult.INVALID_VALUE, "components.tool.default-mining-speed");
        assertError(compileAll("""
                material: DIAMOND_PICKAXE
                components:
                  tool:
                    damage-per-block: -1
                """), BlueprintResult.INVALID_VALUE, "components.tool.damage-per-block");
        assertError(compileAll("""
                material: DIAMOND_PICKAXE
                components:
                  tool:
                    rules: nope
                """), BlueprintResult.INVALID_SHAPE, "components.tool.rules");
        assertError(compileAll("""
                material: DIAMOND_PICKAXE
                components:
                  tool:
                    rules:
                      - nope
                """), BlueprintResult.INVALID_SHAPE, "components.tool.rules[0]");
        assertError(compileAll("""
                material: DIAMOND_PICKAXE
                components:
                  tool:
                    rules:
                      - speed: 2
                """), BlueprintResult.MISSING_FIELD, "components.tool.rules[0].blocks");
        assertError(compileAll("""
                material: DIAMOND_PICKAXE
                components:
                  tool:
                    rules:
                      - blocks:
                          - stone
                        tag: mineable/pickaxe
                """), BlueprintResult.INVALID_VALUE, "components.tool.rules[0].blocks");
        assertError(compileAll("""
                material: DIAMOND_PICKAXE
                components:
                  tool:
                    rules:
                      - blocks: nope
                """), BlueprintResult.INVALID_SHAPE, "components.tool.rules[0].blocks");
        assertError(compileAll("""
                material: DIAMOND_PICKAXE
                components:
                  tool:
                    rules:
                      - blocks: []
                """), BlueprintResult.MISSING_FIELD, "components.tool.rules[0].blocks");
        assertError(compileAll("""
                material: DIAMOND_PICKAXE
                components:
                  tool:
                    rules:
                      - blocks:
                          - not_a_block
                """), BlueprintResult.INVALID_VALUE, "components.tool.rules[0].blocks[0]");
        assertError(compileAll("""
                material: DIAMOND_PICKAXE
                components:
                  tool:
                    rules:
                      - blocks:
                          - stone
                        speed: -1
                """), BlueprintResult.INVALID_VALUE, "components.tool.rules[0].speed");
        assertError(compileAll("""
                material: DIAMOND_PICKAXE
                components:
                  tool:
                    rules:
                      - blocks:
                          - stone
                        correct-for-drops: maybe
                """), BlueprintResult.INVALID_VALUE, "components.tool.rules[0].correct-for-drops");
    }

    private static final class RecordingBookMeta extends BookMetaMock {

        private Component recordedTitle;
        private Component recordedAuthor;
        private List<Component> recordedPages = List.of();
        private Generation recordedGeneration;

        private RecordingBookMeta() { }

        @Override
        public BookMeta title(final Component title) {
            this.recordedTitle = title;
            return this;
        }

        @Override
        public BookMeta author(final Component author) {
            this.recordedAuthor = author;
            return this;
        }

        @Override
        public Book pages(final List<Component> pages) {
            this.recordedPages = List.copyOf(pages);
            return this;
        }

        @Override
        public void setGeneration(final Generation generation) {
            this.recordedGeneration = generation;
        }
    }
}
