package team.bytephoria.itemblueprint;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import team.bytephoria.itemblueprint.text.TextSerializers;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuiltinComponentsTest {

    private static final String VALID_TEXTURE_ID = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    @BeforeAll
    static void setUp() {
        MockBukkit.mock();
    }

    @AfterAll
    static void tearDown() {
        MockBukkit.unmock();
    }

    private static ItemBlueprintRegistry registry() {
        return ItemBlueprintRegistry.create(TextSerializers.plain());
    }

    private static ItemBlueprint compile(final String yaml) {
        return registry().compile(TestSupport.yaml(yaml)).orElseThrow();
    }

    private static void assertError(
            final BlueprintResponse<ItemBlueprint> response,
            final BlueprintResult result,
            final String path
    ) {
        assertFalse(response.isSuccess(), "Expected failure but got success");
        assertEquals(result, response.result());
        assertEquals(path, response.path());
    }

    // --- enchantments ---

    @Test
    void buildsEnchantments() {
        final ItemBlueprint blueprint = compile("""
                material: DIAMOND_SWORD
                components:
                  enchantments:
                    - id: sharpness
                      level: 5
                    - id: minecraft:unbreaking
                      level: 3
                """);

        final ItemMeta meta = blueprint.build().getItemMeta();
        final var registry = io.papermc.paper.registry.RegistryAccess.registryAccess()
                .getRegistry(io.papermc.paper.registry.RegistryKey.ENCHANTMENT);
        assertNotNull(meta);
        assertEquals(5, meta.getEnchantLevel(registry.get(NamespacedKey.minecraft("sharpness"))));
        assertEquals(3, meta.getEnchantLevel(registry.get(NamespacedKey.minecraft("unbreaking"))));
    }

    @Test
    void reportsEnchantmentErrors() {
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: STONE
                        components:
                          enchantments:
                            - id: sharpness
                              level: 0
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.enchantments[0].level"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: STONE
                        components:
                          enchantments:
                            - id: not_an_enchantment
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.enchantments[0].id"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: STONE
                        components:
                          enchantments:
                            - id: sharpness
                              level: 1.5
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.enchantments[0].level"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: STONE
                        components:
                          enchantments:
                            - id: sharpness
                              level: 256
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.enchantments[0].level"
        );
    }

    @Test
    void emptyEnchantmentsComponentIsNoOp() {
        final ItemBlueprint blueprint = compile("""
                material: STONE
                components:
                  enchantments:
                """);
        assertEquals(Material.STONE, blueprint.build().getType());
    }

    // --- attributes ---

    @Test
    void buildsAttributes() {
        final ItemBlueprint blueprint = compile("""
                material: DIAMOND_SWORD
                components:
                  attributes:
                    - attribute: generic.max_health
                      amount: 4
                      operation: add_number
                      slot: mainhand
                    - attribute: generic.attack_damage
                      amount: 1.5
                      operation: add_scalar
                """);

        final ItemStack stack = blueprint.build();
        final ItemMeta meta = stack.getItemMeta();
        assertNotNull(meta);
        assertTrue(meta.hasAttributeModifiers());
        assertEquals(2, meta.getAttributeModifiers().size());
    }

    @Test
    void reportsAttributeErrors() {
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: STONE
                        components:
                          attributes:
                            - amount: 4
                              operation: add_number
                        """)),
                BlueprintResult.MISSING_FIELD,
                "components.attributes[0].attribute"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: STONE
                        components:
                          attributes:
                            - attribute: generic.max_health
                              operation: add_number
                              amount: lots
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.attributes[0].amount"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: STONE
                        components:
                          attributes:
                            - attribute: generic.max_health
                              amount: 1
                              operation: not_an_operation
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.attributes[0].operation"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: STONE
                        components:
                          attributes:
                            - attribute: generic.max_health
                              amount: 1
                              operation: add_number
                              slot: not_a_slot
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.attributes[0].slot"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: STONE
                        components:
                          attributes:
                            attribute: generic.max_health
                        """)),
                BlueprintResult.INVALID_SHAPE,
                "components.attributes"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: STONE
                        components:
                          attributes:
                            - just-a-string
                        """)),
                BlueprintResult.INVALID_SHAPE,
                "components.attributes[0]"
        );
    }

    // --- trim ---

    @Test
    void reportsTrimErrors() {
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: DIAMOND_CHESTPLATE
                        components:
                          trim:
                            pattern: coast
                        """)),
                BlueprintResult.MISSING_FIELD,
                "components.trim.material"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: DIAMOND_CHESTPLATE
                        components:
                          trim:
                            material: gold
                            pattern: not_a_pattern
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.trim.pattern"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: DIAMOND_CHESTPLATE
                        components:
                          trim: gold
                        """)),
                BlueprintResult.INVALID_SHAPE,
                "components.trim"
        );
    }

    // --- banner patterns ---

    @Test
    void buildsBannerPatterns() {
        final ItemBlueprint blueprint = compile("""
                material: WHITE_BANNER
                components:
                  banner-patterns:
                    - pattern: stripe_bottom
                      color: red
                    - pattern: cross
                      color: blue
                """);

        final ItemStack stack = blueprint.build();
        final BannerMeta meta = (BannerMeta) stack.getItemMeta();
        assertNotNull(meta);
        assertEquals(2, meta.numberOfPatterns());
        final var patternRegistry = io.papermc.paper.registry.RegistryAccess.registryAccess()
                .getRegistry(io.papermc.paper.registry.RegistryKey.BANNER_PATTERN);
        assertEquals("stripe_bottom", patternRegistry.getKey(meta.getPattern(0).getPattern()).getKey());
        assertEquals("cross", patternRegistry.getKey(meta.getPattern(1).getPattern()).getKey());
    }

    @Test
    void reportsBannerPatternErrorsWithoutDuplicatePath() {
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: WHITE_BANNER
                        components:
                          banner-patterns:
                            - pattern: stripe_bottom
                        """)),
                BlueprintResult.MISSING_FIELD,
                "components.banner-patterns[0].color"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: WHITE_BANNER
                        components:
                          banner-patterns:
                            - pattern: stripe_bottom
                              color: not_a_color
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.banner-patterns[0].color"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: WHITE_BANNER
                        components:
                          banner-patterns:
                            - pattern: not_a_pattern
                              color: red
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.banner-patterns[0].pattern"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: WHITE_BANNER
                        components:
                          banner-patterns:
                            pattern: cross
                        """)),
                BlueprintResult.INVALID_SHAPE,
                "components.banner-patterns"
        );
    }

    // --- dyed color ---

    @Test
    void buildsDyedLeatherArmor() {
        final ItemBlueprint blueprint = compile("""
                material: LEATHER_CHESTPLATE
                components:
                  dyed-color: "#ff0000"
                """);

        final LeatherArmorMeta meta = (LeatherArmorMeta) blueprint.build().getItemMeta();
        assertNotNull(meta);
        assertEquals(Color.fromRGB(0xFF0000), meta.getColor());
    }

    @Test
    void reportsDyedColorErrors() {
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: LEATHER_CHESTPLATE
                        components:
                          dyed-color: red
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.dyed-color"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: LEATHER_CHESTPLATE
                        components:
                          dyed-color:
                            color: red
                        """)),
                BlueprintResult.INVALID_SHAPE,
                "components.dyed-color"
        );
    }

    // --- potion ---

    @Test
    void reportsPotionErrors() {
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: POTION
                        components:
                          potion:
                            type: not_a_potion
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.potion.type"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: POTION
                        components:
                          potion:
                            color: not_a_color
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.potion.color"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: POTION
                        components:
                          potion:
                            effects: nope
                        """)),
                BlueprintResult.INVALID_SHAPE,
                "components.potion.effects"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: POTION
                        components:
                          potion:
                            effects:
                              - type: speed
                                duration: -2
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.potion.effects[0].duration"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: POTION
                        components:
                          potion:
                            effects:
                              - type: speed
                                amplifier: 300
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.potion.effects[0].amplifier"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: POTION
                        components:
                          potion:
                            effects:
                              - duration: 20
                        """)),
                BlueprintResult.MISSING_FIELD,
                "components.potion.effects[0].type"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: POTION
                        components:
                          potion:
                            effects:
                              - type: not_an_effect
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.potion.effects[0].type"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: POTION
                        components:
                          potion: nope
                        """)),
                BlueprintResult.INVALID_SHAPE,
                "components.potion"
        );
    }

    @Test
    void buildsPotion() {
        final ItemBlueprint blueprint = compile("""
                material: POTION
                components:
                  potion:
                    type: water
                    color: "#00ff00"
                    effects:
                      - type: speed
                        duration: 100
                        amplifier: 1
                """);

        final ItemStack stack = blueprint.build();
        assertEquals(Material.POTION, stack.getType());
        assertNotNull(stack.getItemMeta());
    }

    // --- custom data ---

    @Test
    void buildsCustomDataInDefaultNamespace() {
        final ItemBlueprint blueprint = compile("""
                material: STONE
                components:
                  custom-data:
                    item-id: sword
                    greeting: "Hello {player}"
                    "other:key": explicit-value
                """);

        final ItemStack stack = blueprint.build(team.bytephoria.itemblueprint.context.BlueprintContext.builder()
                .placeholder("player", "Steve")
                .build());
        final var container = stack.getItemMeta().getPersistentDataContainer();

        assertEquals("sword", container.get(new NamespacedKey("item-blueprint", "item-id"), PersistentDataType.STRING));
        assertEquals("Hello Steve", container.get(new NamespacedKey("item-blueprint", "greeting"), PersistentDataType.STRING));
        assertEquals("explicit-value", container.get(new NamespacedKey("other", "key"), PersistentDataType.STRING));
    }

    @Test
    void usesConfiguredNamespaceForCustomDataAndAttributes() {
        final ItemBlueprintRegistry registry = ItemBlueprintRegistry.create(ItemBlueprintOptions.builder()
                .textSerializer(TextSerializers.plain())
                .namespace("my-plugin")
                .build());

        final ItemBlueprint blueprint = registry.compile(TestSupport.yaml("""
                material: STONE
                components:
                  custom-data:
                    item-id: sword
                """)).orElseThrow();

        final var container = blueprint.build().getItemMeta().getPersistentDataContainer();
        assertEquals("sword", container.get(new NamespacedKey("my-plugin", "item-id"), PersistentDataType.STRING));
    }

    @Test
    void reportsCustomDataErrors() {
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: STONE
                        components:
                          custom-data:
                            MyKey: value
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.custom-data.MyKey"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: STONE
                        components:
                          custom-data:
                            key:
                              nested: value
                        """)),
                BlueprintResult.INVALID_VALUE,
                "components.custom-data.key"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        material: STONE
                        components:
                          custom-data: nope
                        """)),
                BlueprintResult.INVALID_SHAPE,
                "components.custom-data"
        );
    }

    // --- skull ---

    @Test
    void buildsDeterministicSkullProfiles() {
        final ItemBlueprint blueprint = compile("""
                type: skull
                source: texture-id
                value: %s
                """.formatted(VALID_TEXTURE_ID));

        final var first = (org.bukkit.inventory.meta.SkullMeta) blueprint.build().getItemMeta();
        final var second = (org.bukkit.inventory.meta.SkullMeta) blueprint.build().getItemMeta();
        assertNotNull(first);
        assertNotNull(second);
        assertNotNull(first.getPlayerProfile());
        assertNotNull(second.getPlayerProfile());
        final UUID firstId = first.getPlayerProfile().getId();
        final UUID secondId = second.getPlayerProfile().getId();
        assertNotNull(firstId);
        assertEquals(firstId, secondId);
        assertNotSame(first.getPlayerProfile(), second.getPlayerProfile());
    }

    @Test
    void buildsSkullWithDynamicTextureIdAndCachesProfileData() {
        final ItemBlueprint blueprint = compile("""
                type: skull
                source: texture-id
                value: "{texture}"
                """);

        final var context = team.bytephoria.itemblueprint.context.BlueprintContext.builder()
                .placeholder("texture", VALID_TEXTURE_ID)
                .build();
        final var first = (org.bukkit.inventory.meta.SkullMeta) blueprint.build(context).getItemMeta();
        final var second = (org.bukkit.inventory.meta.SkullMeta) blueprint.build(context).getItemMeta();
        assertNotNull(first);
        assertNotNull(second);
        assertNotNull(first.getPlayerProfile());
        assertNotNull(second.getPlayerProfile());
        assertNotNull(first.getPlayerProfile().getId());
        assertEquals(first.getPlayerProfile().getId(), second.getPlayerProfile().getId());

        final var invalid = blueprint.build(team.bytephoria.itemblueprint.context.BlueprintContext.builder()
                .placeholder("texture", "short")
                .build());
        assertEquals(Material.PLAYER_HEAD, invalid.getType());
    }

    @Test
    void buildsSkullWithStaticBase64Profile() {
        final ItemBlueprint blueprint = compile("""
                type: skull
                source: base64
                value: "dGVzdA=="
                """);

        final var meta = (org.bukkit.inventory.meta.SkullMeta) blueprint.build().getItemMeta();
        assertNotNull(meta);
        assertNotNull(meta.getPlayerProfile());
        assertNotNull(meta.getPlayerProfile().getId());
    }

    @Test
    void buildsSkullWithDynamicBase64ProfileAndCachesValidValues() {
        final ItemBlueprint blueprint = compile("""
                type: skull
                source: base64
                value: "{texture}"
                """);

        final var validContext = team.bytephoria.itemblueprint.context.BlueprintContext.builder()
                .placeholder("texture", "dGVzdA==")
                .build();
        final var first = blueprint.build(validContext).getItemMeta();
        final var second = blueprint.build(validContext).getItemMeta();
        assertNotNull(first);
        assertNotNull(second);
        assertNotNull(((org.bukkit.inventory.meta.SkullMeta) first).getPlayerProfile());
        assertEquals(
                ((org.bukkit.inventory.meta.SkullMeta) first).getPlayerProfile().getId(),
                ((org.bukkit.inventory.meta.SkullMeta) second).getPlayerProfile().getId()
        );

        final var invalid = blueprint.build(team.bytephoria.itemblueprint.context.BlueprintContext.builder()
                .placeholder("texture", "not-base64!")
                .build());
        assertEquals(Material.PLAYER_HEAD, invalid.getType());
    }

    @Test
    void reportsSkullErrorsWithExactPaths() {
        assertError(
                registry().compile(TestSupport.yaml("""
                        type: skull
                        value: Steve
                        """)),
                BlueprintResult.MISSING_FIELD,
                "source"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        type: skull
                        source: player
                        """)),
                BlueprintResult.MISSING_FIELD,
                "value"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        type: skull
                        source: magic
                        value: Steve
                        """)),
                BlueprintResult.INVALID_VALUE,
                "source"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        type: skull
                        source: player
                        value: "not a name!"
                        """)),
                BlueprintResult.INVALID_VALUE,
                "value"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        type: skull
                        source: base64
                        value: "not-base64!"
                        """)),
                BlueprintResult.INVALID_VALUE,
                "value"
        );
        assertError(
                registry().compile(TestSupport.yaml("""
                        type: skull
                        source: texture-id
                        value: short
                        """)),
                BlueprintResult.INVALID_VALUE,
                "value"
        );
    }

    @Test
    void skullPlaceholderValuesAreResolvedAndInvalidOnesDoNotCrash() {
        final ItemBlueprint blueprint = compile("""
                type: skull
                source: player
                value: "{player}"
                """);

        final ItemStack valid = blueprint.build(team.bytephoria.itemblueprint.context.BlueprintContext.builder()
                .placeholder("player", "Steve")
                .build());
        assertEquals(Material.PLAYER_HEAD, valid.getType());
        assertNotNull(((org.bukkit.inventory.meta.SkullMeta) valid.getItemMeta()).getPlayerProfile());

        final ItemStack invalid = blueprint.build(team.bytephoria.itemblueprint.context.BlueprintContext.builder()
                .placeholder("player", "not a name")
                .build());
        assertEquals(Material.PLAYER_HEAD, invalid.getType());
    }

}
