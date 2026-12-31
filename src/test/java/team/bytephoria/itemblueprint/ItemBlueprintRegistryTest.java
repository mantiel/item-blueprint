package team.bytephoria.itemblueprint;

import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import team.bytephoria.itemblueprint.component.CompiledMetaComponent;
import team.bytephoria.itemblueprint.context.BlueprintContext;
import team.bytephoria.itemblueprint.text.TextSerializers;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemBlueprintRegistryTest {

    @BeforeAll
    static void setUp() {
        MockBukkit.mock();
    }

    @AfterAll
    static void tearDown() {
        MockBukkit.unmock();
    }

    private static ItemBlueprintRegistry plainRegistry() {
        return ItemBlueprintRegistry.create(TextSerializers.plain());
    }

    private static BlueprintResponse<ItemBlueprint> compile(final String yaml) {
        return plainRegistry().compile(TestSupport.yaml(yaml));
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

    @Test
    void buildsMaterialItemWithCommonFields() {
        final ItemBlueprint blueprint = compile("""
                material: DIAMOND_SWORD
                name: Test Sword
                lore:
                  - First line
                  - Second line
                amount: 2
                custom-model-data: 42
                glow: true
                unbreakable: true
                hide-flags:
                  - hide-enchants
                  - hide-attributes
                """).orElseThrow();

        final ItemStack itemStack = blueprint.build();
        final ItemMeta meta = itemStack.getItemMeta();

        assertEquals(Material.DIAMOND_SWORD, itemStack.getType());
        assertEquals(2, itemStack.getAmount());
        assertNotNull(meta);
        assertEquals("Test Sword", PlainTextComponentSerializer.plainText().serialize(meta.displayName()));
        assertEquals(TextDecoration.State.FALSE, meta.displayName().decoration(TextDecoration.ITALIC));
        assertNotNull(meta.lore());
        assertEquals(2, meta.lore().size());
        assertEquals("First line", PlainTextComponentSerializer.plainText().serialize(meta.lore().get(0)));
        assertEquals(TextDecoration.State.FALSE, meta.lore().get(0).decoration(TextDecoration.ITALIC));
        assertEquals(42, meta.getCustomModelData());
        assertTrue(meta.isUnbreakable());
        assertTrue(meta.hasItemFlag(ItemFlag.HIDE_ENCHANTS));
        assertTrue(meta.hasItemFlag(ItemFlag.HIDE_ATTRIBUTES));
        // MockBukkit 4.15's ItemMetaMock copy constructor drops the glint override on setItemMeta,
        // so the glow flag is verified at compile time only.
    }

    @Test
    void acceptsGlowFlag() {
        final ItemBlueprint blueprint = compile("material: STONE\nglow: true\n").orElseThrow();
        assertEquals(Material.STONE, blueprint.build().getType());
    }

    @Test
    void appliesAmountWithoutTouchingMeta() {
        final ItemBlueprint blueprint = compile("""
                material: STONE
                amount: 7
                """).orElseThrow();

        final ItemStack itemStack = blueprint.build();
        assertEquals(7, itemStack.getAmount());
        assertEquals(Material.STONE, itemStack.getType());
    }

    @Test
    void resolvesMixedStaticAndDynamicLoreLines() {
        final ItemBlueprint blueprint = compile("""
                material: STONE
                lore:
                  - Static line
                  - "Hello {player}"
                  - Static footer
                """).orElseThrow();

        final ItemStack first = blueprint.build(BlueprintContext.builder()
                .placeholder("player", "Steve")
                .build());
        final ItemStack second = blueprint.build(BlueprintContext.builder()
                .placeholder("player", "Alex")
                .build());

        final var firstLore = first.getItemMeta().lore();
        final var secondLore = second.getItemMeta().lore();
        assertNotNull(firstLore);
        assertNotNull(secondLore);
        assertEquals("Static line", PlainTextComponentSerializer.plainText().serialize(firstLore.get(0)));
        assertEquals("Hello Steve", PlainTextComponentSerializer.plainText().serialize(firstLore.get(1)));
        assertEquals("Static footer", PlainTextComponentSerializer.plainText().serialize(firstLore.get(2)));
        assertEquals("Hello Alex", PlainTextComponentSerializer.plainText().serialize(secondLore.get(1)));
    }

    @Test
    void flushesSharedMetaBeforeLegacyComponentsAndContinuesAfter() {
        final ItemBlueprintRegistry registry = plainRegistry();
        registry.components().register("legacy-lore", node -> BlueprintResponse.success((itemStack, context) -> {
            final ItemMeta meta = itemStack.getItemMeta();
            if (meta == null) {
                return;
            }
            final var name = meta.displayName();
            if (name != null) {
                meta.lore(java.util.List.of(name));
            }
            itemStack.setItemMeta(meta);
        }));

        final ItemBlueprint blueprint = registry.compile(TestSupport.yaml("""
                material: DIAMOND_SWORD
                name: Order Test
                lore:
                  - Common lore
                components:
                  enchantments:
                    - id: sharpness
                      level: 1
                  legacy-lore: {}
                  attributes:
                    - attribute: generic.attack_damage
                      amount: 2
                      operation: add_number
                """)).orElseThrow();

        final ItemMeta meta = blueprint.build().getItemMeta();
        assertNotNull(meta);
        assertEquals("Order Test", PlainTextComponentSerializer.plainText().serialize(meta.displayName()));
        assertEquals(1, meta.lore().size());
        assertEquals("Order Test", PlainTextComponentSerializer.plainText().serialize(meta.lore().get(0)));
        final var enchantmentRegistry = io.papermc.paper.registry.RegistryAccess.registryAccess()
                .getRegistry(io.papermc.paper.registry.RegistryKey.ENCHANTMENT);
        assertEquals(1, meta.getEnchantLevel(enchantmentRegistry.get(org.bukkit.NamespacedKey.minecraft("sharpness"))));
        assertTrue(meta.hasAttributeModifiers());
    }

    @Test
    void nonMutatingMetaComponentsDoNotSwallowLegacyChanges() {
        final ItemBlueprintRegistry registry = plainRegistry();
        registry.components().register("legacy-name", node -> BlueprintResponse.success((itemStack, context) -> {
            final ItemMeta meta = itemStack.getItemMeta();
            if (meta == null) {
                return;
            }
            meta.displayName(net.kyori.adventure.text.Component.text("Legacy"));
            itemStack.setItemMeta(meta);
        }));

        final ItemBlueprint blueprint = registry.compile(TestSupport.yaml("""
                material: DIAMOND_SWORD
                components:
                  trim:
                    material: gold
                    pattern: coast
                  legacy-name: {}
                  enchantments:
                    - id: sharpness
                      level: 1
                """)).orElseThrow();

        final ItemMeta meta = blueprint.build().getItemMeta();
        assertNotNull(meta);
        assertEquals("Legacy", PlainTextComponentSerializer.plainText().serialize(meta.displayName()));
        final var enchantmentRegistry = io.papermc.paper.registry.RegistryAccess.registryAccess()
                .getRegistry(io.papermc.paper.registry.RegistryKey.ENCHANTMENT);
        assertEquals(1, meta.getEnchantLevel(enchantmentRegistry.get(org.bukkit.NamespacedKey.minecraft("sharpness"))));
    }

    @Test
    void skipsSetItemMetaWhenNoMetaComponentApplies() {
        final AtomicInteger setMetaCalls = new AtomicInteger();
        final ItemBlueprintRegistry registry = plainRegistry();
        registry.bases().register("counting", node -> BlueprintResponse.success(context -> new ItemStack(Material.DIAMOND_SWORD) {
            @Override
            public boolean setItemMeta(final ItemMeta itemMeta) {
                setMetaCalls.incrementAndGet();
                return super.setItemMeta(itemMeta);
            }
        }));
        registry.components().register("never-applies", node -> BlueprintResponse.success(new CompiledMetaComponent() {
            @Override
            public boolean applyMeta(
                    final @NonNull ItemStack itemStack,
                    final @NonNull ItemMeta meta,
                    final @NonNull BlueprintContext context
            ) {
                return false;
            }
        }));

        final ItemBlueprint blueprint = registry.compile(TestSupport.yaml("""
                type: counting
                components:
                  trim:
                    material: gold
                    pattern: coast
                  never-applies: {}
                """)).orElseThrow();

        assertEquals(Material.DIAMOND_SWORD, blueprint.build().getType());
        assertEquals(0, setMetaCalls.get());
    }

    @Test
    void resolvesPlaceholdersAtBuildTime() {
        final ItemBlueprint blueprint = compile("""
                material: STONE
                name: "Hello {player}"
                lore:
                  - "Price: {price}"
                """).orElseThrow();

        final ItemStack itemStack = blueprint.build(BlueprintContext.builder()
                .placeholder("player", "Steve")
                .placeholder("price", "100")
                .build());
        final ItemMeta meta = itemStack.getItemMeta();

        assertEquals("Hello Steve", PlainTextComponentSerializer.plainText().serialize(meta.displayName()));
        assertEquals("Price: 100", PlainTextComponentSerializer.plainText().serialize(meta.lore().get(0)));
    }

    @Test
    void buildsWithEmptyAndDefaults() {
        final ItemBlueprint blueprint = compile("""
                material: stone
                """).orElseThrow();

        final ItemStack itemStack = blueprint.build();
        final ItemMeta meta = itemStack.getItemMeta();

        assertEquals(Material.STONE, itemStack.getType());
        assertEquals(1, itemStack.getAmount());
        assertEquals(null, meta.displayName());
        assertFalse(meta.isUnbreakable());
    }

    @Test
    void reportsMissingMaterialAtExactPath() {
        assertError(compile("name: Broken\n"), BlueprintResult.MISSING_FIELD, "material");
    }

    @Test
    void reportsUnknownBaseAtTypePath() {
        assertError(compile("type: unknown\nmaterial: STONE\n"), BlueprintResult.UNKNOWN_TYPE, "type");
    }

    @Test
    void reportsUnknownMaterial() {
        assertError(compile("material: NOT_A_MATERIAL\n"), BlueprintResult.INVALID_VALUE, "material");
    }

    @Test
    void rejectsNonItemAndAirMaterials() {
        assertError(compile("material: WATER\n"), BlueprintResult.INVALID_VALUE, "material");
        assertError(compile("material: AIR\n"), BlueprintResult.INVALID_VALUE, "material");
    }

    @Test
    void validatesCommonFieldShapes() {
        assertError(compile("material: STONE\nlore: single line\n"), BlueprintResult.INVALID_VALUE, "lore");
        assertError(compile("material: STONE\nlore:\n  - ok\n  - [nested]\n"), BlueprintResult.INVALID_VALUE, "lore[1]");
        assertError(compile("material: STONE\nhide-flags: hide-enchants\n"), BlueprintResult.INVALID_VALUE, "hide-flags");
        assertError(compile("material: STONE\nhide-flags:\n  - nope\n"), BlueprintResult.INVALID_VALUE, "hide-flags[0]");
        assertError(compile("material: STONE\namount: many\n"), BlueprintResult.INVALID_VALUE, "amount");
        assertError(compile("material: STONE\namount: 0\n"), BlueprintResult.INVALID_VALUE, "amount");
        assertError(compile("material: STONE\namount: 100\n"), BlueprintResult.INVALID_VALUE, "amount");
        assertError(compile("material: STONE\nglow: maybe\n"), BlueprintResult.INVALID_VALUE, "glow");
        assertError(compile("material: STONE\nunbreakable: 5\n"), BlueprintResult.INVALID_VALUE, "unbreakable");
        assertError(compile("material: STONE\ncustom-model-data: abc\n"), BlueprintResult.INVALID_VALUE, "custom-model-data");
        assertError(compile("material: STONE\nname:\n  nested: value\n"), BlueprintResult.INVALID_VALUE, "name");
    }

    @Test
    void rejectsMalformedComponentsNode() {
        assertError(compile("material: STONE\ncomponents: hello\n"), BlueprintResult.INVALID_SHAPE, "components");
        assertError(compile("material: STONE\ncomponents:\n  - enchantments\n"), BlueprintResult.INVALID_SHAPE, "components");
    }

    @Test
    void skipsUnknownComponentsWhenLenient() {
        final ItemBlueprintRegistry registry = ItemBlueprintRegistry.create(ItemBlueprintOptions.builder()
                .textSerializer(TextSerializers.plain())
                .lenientComponents()
                .build());

        final BlueprintResponse<ItemBlueprint> response = registry.compile(TestSupport.yaml("""
                material: STONE
                components:
                  does-not-exist:
                    foo: bar
                """));

        assertTrue(response.isSuccess());
        assertEquals(Material.STONE, response.orElseThrow().build().getType());
    }

    @Test
    void rejectsUnknownComponentsByDefault() {
        assertError(
                compile("material: STONE\ncomponents:\n  does-not-exist: {}\n"),
                BlueprintResult.UNKNOWN_TYPE,
                "components.does-not-exist"
        );
    }

    @Test
    void rejectsCaseInsensitiveDuplicateComponents() {
        final BlueprintResponse<ItemBlueprint> response = plainRegistry().compile(TestSupport.yaml("""
                material: STONE
                components:
                  trim:
                    material: gold
                    pattern: coast
                  TRIM:
                    material: iron
                    pattern: coast
                """));

        assertError(response, BlueprintResult.INVALID_VALUE, "components.TRIM");
    }

    @Test
    void componentErrorsCarryComponentIdAndIndex() {
        assertError(
                compile("material: STONE\ncomponents:\n  enchantments:\n    - level: 2\n"),
                BlueprintResult.MISSING_FIELD,
                "components.enchantments[0].id"
        );
        assertError(
                compile("material: STONE\ncomponents:\n  enchantments:\n    id: sharpness\n"),
                BlueprintResult.INVALID_SHAPE,
                "components.enchantments"
        );
        assertError(
                compile("material: STONE\ncomponents:\n  enchantments:\n    - [not-a-map]\n"),
                BlueprintResult.INVALID_SHAPE,
                "components.enchantments[0]"
        );
    }

    @Test
    void compileResultCannotBePropagatedAsSuccess() {
        assertThrows(IllegalStateException.class, () -> BlueprintResponse.success("x").propagate("p"));
    }

    @Test
    void resetToDefaultsRestoresBuiltins() {
        final ItemBlueprintRegistry registry = plainRegistry();
        assertTrue(registry.components().isRegistered("enchantments"));
        registry.clear();
        assertFalse(registry.components().isRegistered("enchantments"));
        assertFalse(registry.bases().isRegistered("material"));

        registry.resetToDefaults();

        assertTrue(registry.components().isRegistered("enchantments"));
        assertTrue(registry.bases().isRegistered("material"));
    }

    @Test
    void deniedDuplicateRegistrations() {
        final ItemBlueprintRegistry registry = plainRegistry();
        assertThrows(IllegalStateException.class, () -> registry.bases().register("material", new team.bytephoria.itemblueprint.base.builtin.MaterialBase()));
        assertThrows(IllegalStateException.class, () -> registry.components().register("trim", new team.bytephoria.itemblueprint.component.builtin.TrimComponent()));
        assertThrows(IllegalArgumentException.class, () -> registry.components().register("  ", new team.bytephoria.itemblueprint.component.builtin.TrimComponent()));
    }

}
