package team.bytephoria.itemblueprint.common;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;
import team.bytephoria.itemblueprint.BlueprintResult;
import team.bytephoria.itemblueprint.component.CompiledComponent;
import team.bytephoria.itemblueprint.component.CompiledMetaComponent;
import team.bytephoria.itemblueprint.context.BlueprintContext;
import team.bytephoria.itemblueprint.text.TextSerializer;
import team.bytephoria.itemblueprint.util.ConfigNodes;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Parses common fields shared by all item blueprints: {@code amount}, {@code name},
 * {@code item-name}, {@code lore}, {@code custom-model-data}, {@code glow}, {@code unbreakable},
 * {@code hide-flags}, {@code hide-tooltip}, {@code fire-resistant}, {@code max-stack-size},
 * {@code rarity}, {@code damage} and {@code max-damage}.
 */
public final class CommonFieldsParser {

    /** Names of all common top-level fields recognized by this parser. */
    private static final @NotNull Set<String> FIELD_NAMES = Set.of(
            "amount",
            "name",
            "item-name",
            "lore",
            "custom-model-data",
            "glow",
            "unbreakable",
            "hide-flags",
            "hide-tooltip",
            "fire-resistant",
            "max-stack-size",
            "rarity",
            "damage",
            "max-damage"
    );

    private CommonFieldsParser() {
        throw new UnsupportedOperationException("This class cannot be instantiated.");
    }

    /**
     * Returns the names of all common top-level fields recognized by this parser.
     * <p>
     * The returned set does not include structural keys such as {@code type} or {@code components},
     * nor base-specific keys.
     *
     * @return immutable set of common field names
     */
    public static @NotNull Set<String> fieldNames() {
        return FIELD_NAMES;
    }

    /**
     * Compiles common fields of an item node into a component.
     * <p>
     * When no common field is configured the returned component is a no-op and does not touch the
     * item meta. Static names and lore lines are serialized once at compile time; only lines that
     * contain placeholders are resolved and serialized on each build.
     *
     * @param node root item node
     * @param textSerializer serializer used for name, item name and lore
     * @return the compiled component, or an error with a path relative to the item root
     */
    public static @NotNull BlueprintResponse<CompiledComponent> compile(
            final @NotNull ConfigurationNode node,
            final @NotNull TextSerializer textSerializer
    ) {
        final BlueprintResponse<Integer> amountResponse = ConfigNodes.intField(node, "amount", 1);
        if (!amountResponse.isSuccess()) {
            return amountResponse.propagate("");
        }
        final int amount = amountResponse.value();
        if (amount < 1 || amount > 99) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_VALUE,
                    "amount",
                    "Field 'amount' must be between 1 and 99 (got " + amount + ")."
            );
        }
        final boolean setsAmount = amount != 1 || !ConfigNodes.isAbsent(node.node("amount"));

        final BlueprintResponse<String> nameResponse = ConfigNodes.stringField(node, "name", "");
        if (!nameResponse.isSuccess()) {
            return nameResponse.propagate("");
        }
        final String rawName = nameResponse.value();
        final boolean hasName = !rawName.isBlank();
        final @Nullable PreparedText preparedName = hasName ? prepareText(rawName, textSerializer) : null;

        final BlueprintResponse<String> itemNameResponse = ConfigNodes.stringField(node, "item-name", "");
        if (!itemNameResponse.isSuccess()) {
            return itemNameResponse.propagate("");
        }
        final String rawItemName = itemNameResponse.value();
        final boolean hasItemName = !rawItemName.isBlank();
        final @Nullable PreparedText preparedItemName = hasItemName ? prepareText(rawItemName, textSerializer) : null;

        final BlueprintResponse<List<String>> loreResponse = readLore(node);
        if (!loreResponse.isSuccess()) {
            return loreResponse.propagate("");
        }
        final List<String> rawLore = loreResponse.value();
        final boolean hasLore = !rawLore.isEmpty();
        final PreparedText[] preparedLore;
        if (hasLore) {
            preparedLore = new PreparedText[rawLore.size()];
            for (int index = 0; index < rawLore.size(); index++) {
                preparedLore[index] = prepareText(rawLore.get(index), textSerializer);
            }
        } else {
            preparedLore = null;
        }

        Integer customModelData = null;
        if (!ConfigNodes.isAbsent(node.node("custom-model-data"))) {
            final BlueprintResponse<Integer> customModelDataResponse = ConfigNodes.intField(node, "custom-model-data", 0);
            if (!customModelDataResponse.isSuccess()) {
                return customModelDataResponse.propagate("");
            }
            customModelData = customModelDataResponse.value();
        }

        final boolean hasGlowField = !ConfigNodes.isAbsent(node.node("glow"));
        final BlueprintResponse<Boolean> glowResponse = ConfigNodes.booleanField(node, "glow", false);
        if (!glowResponse.isSuccess()) {
            return glowResponse.propagate("");
        }
        final @Nullable Boolean glowOverride = hasGlowField ? glowResponse.value() : null;

        final boolean hasUnbreakableField = !ConfigNodes.isAbsent(node.node("unbreakable"));
        final BlueprintResponse<Boolean> unbreakableResponse = ConfigNodes.booleanField(node, "unbreakable", false);
        if (!unbreakableResponse.isSuccess()) {
            return unbreakableResponse.propagate("");
        }
        final boolean unbreakable = unbreakableResponse.value();

        final BlueprintResponse<List<ItemFlag>> hideFlagsResponse = readHideFlags(node);
        if (!hideFlagsResponse.isSuccess()) {
            return hideFlagsResponse.propagate("");
        }
        final List<ItemFlag> hideFlags = hideFlagsResponse.value();
        final boolean hasHideFlags = !hideFlags.isEmpty();
        final ItemFlag[] hideFlagsArray = hasHideFlags ? hideFlags.toArray(new ItemFlag[0]) : null;

        final boolean hasHideTooltipField = !ConfigNodes.isAbsent(node.node("hide-tooltip"));
        final BlueprintResponse<Boolean> hideTooltipResponse = ConfigNodes.booleanField(node, "hide-tooltip", false);
        if (!hideTooltipResponse.isSuccess()) {
            return hideTooltipResponse.propagate("");
        }
        final boolean hideTooltip = hideTooltipResponse.value();

        final boolean hasFireResistantField = !ConfigNodes.isAbsent(node.node("fire-resistant"));
        final BlueprintResponse<Boolean> fireResistantResponse = ConfigNodes.booleanField(node, "fire-resistant", false);
        if (!fireResistantResponse.isSuccess()) {
            return fireResistantResponse.propagate("");
        }
        final boolean fireResistant = fireResistantResponse.value();

        Integer maxStackSize = null;
        if (!ConfigNodes.isAbsent(node.node("max-stack-size"))) {
            final BlueprintResponse<Integer> maxStackSizeResponse = ConfigNodes.intField(node, "max-stack-size", 1);
            if (!maxStackSizeResponse.isSuccess()) {
                return maxStackSizeResponse.propagate("");
            }
            maxStackSize = maxStackSizeResponse.value();
            if (maxStackSize < 1 || maxStackSize > 99) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "max-stack-size",
                        "Field 'max-stack-size' must be between 1 and 99 (got " + maxStackSize + ")."
                );
            }
        }

        ItemRarity rarity = null;
        if (!ConfigNodes.isAbsent(node.node("rarity"))) {
            final BlueprintResponse<String> rarityResponse = ConfigNodes.stringField(node, "rarity", "");
            if (!rarityResponse.isSuccess()) {
                return rarityResponse.propagate("");
            }
            rarity = ConfigNodes.kebabToEnum(rarityResponse.value(), ItemRarity.class);
            if (rarity == null) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "rarity",
                        "Unknown item rarity '" + rarityResponse.value() + "'."
                );
            }
        }

        Integer damage = null;
        if (!ConfigNodes.isAbsent(node.node("damage"))) {
            final BlueprintResponse<Integer> damageResponse = ConfigNodes.intField(node, "damage", 0);
            if (!damageResponse.isSuccess()) {
                return damageResponse.propagate("");
            }
            damage = damageResponse.value();
            if (damage < 0) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "damage",
                        "Field 'damage' must be 0 or greater (got " + damage + ")."
                );
            }
        }

        Integer maxDamage = null;
        if (!ConfigNodes.isAbsent(node.node("max-damage"))) {
            final BlueprintResponse<Integer> maxDamageResponse = ConfigNodes.intField(node, "max-damage", 1);
            if (!maxDamageResponse.isSuccess()) {
                return maxDamageResponse.propagate("");
            }
            maxDamage = maxDamageResponse.value();
            if (maxDamage < 1) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "max-damage",
                        "Field 'max-damage' must be 1 or greater (got " + maxDamage + ")."
                );
            }
        }

        final boolean hasMetaFields = hasName
                || hasItemName
                || hasLore
                || customModelData != null
                || glowOverride != null
                || hasUnbreakableField
                || hasHideFlags
                || hasHideTooltipField
                || hasFireResistantField
                || maxStackSize != null
                || rarity != null
                || damage != null
                || maxDamage != null;

        if (!hasMetaFields) {
            if (!setsAmount) {
                return BlueprintResponse.success((itemStack, context) -> { });
            }
            return BlueprintResponse.success((itemStack, context) -> itemStack.setAmount(amount));
        }

        final Integer finalCustomModelData = customModelData;
        final Integer finalMaxStackSize = maxStackSize;
        final ItemRarity finalRarity = rarity;
        final Integer finalDamage = damage;
        final Integer finalMaxDamage = maxDamage;
        return BlueprintResponse.success(new CompiledMetaComponent() {
            @Override
            public boolean applyMeta(
                    final @NotNull ItemStack itemStack,
                    final @NotNull ItemMeta meta,
                    final @NotNull BlueprintContext context
            ) {
                if (setsAmount) {
                    itemStack.setAmount(amount);
                }

                boolean changed = false;
                if (hasName && preparedName != null) {
                    meta.displayName(preparedName.resolve(context, textSerializer));
                    changed = true;
                }

                if (hasItemName && preparedItemName != null) {
                    meta.itemName(preparedItemName.resolve(context, textSerializer));
                    changed = true;
                }

                if (hasLore && preparedLore != null) {
                    final List<Component> lines = new ArrayList<>(preparedLore.length);
                    for (final PreparedText line : preparedLore) {
                        lines.add(line.resolve(context, textSerializer));
                    }
                    meta.lore(lines);
                    changed = true;
                }

                if (finalCustomModelData != null) {
                    meta.setCustomModelData(finalCustomModelData);
                    changed = true;
                }

                if (hasUnbreakableField) {
                    meta.setUnbreakable(unbreakable);
                    changed = true;
                }

                if (hasHideFlags) {
                    meta.addItemFlags(hideFlagsArray);
                    changed = true;
                }

                if (glowOverride != null) {
                    meta.setEnchantmentGlintOverride(glowOverride);
                    changed = true;
                }

                if (hasHideTooltipField) {
                    meta.setHideTooltip(hideTooltip);
                    changed = true;
                }

                if (hasFireResistantField) {
                    meta.setFireResistant(fireResistant);
                    changed = true;
                }

                if (finalMaxStackSize != null) {
                    meta.setMaxStackSize(finalMaxStackSize);
                    changed = true;
                }

                if (finalRarity != null) {
                    meta.setRarity(finalRarity);
                    changed = true;
                }

                if ((finalDamage != null || finalMaxDamage != null) && meta instanceof final Damageable damageable) {
                    if (finalDamage != null) {
                        damageable.setDamage(finalDamage);
                    }
                    if (finalMaxDamage != null) {
                        damageable.setMaxDamage(finalMaxDamage);
                    }
                    changed = true;
                }

                return changed;
            }
        });
    }

    private static @NotNull PreparedText prepareText(final @NotNull String raw, final @NotNull TextSerializer textSerializer) {
        if (BlueprintContext.hasPlaceholders(raw)) {
            return new PreparedText(null, raw);
        }
        return new PreparedText(withoutDefaultItalics(ConfigNodes.resolveText(raw, BlueprintContext.empty(), textSerializer)), null);
    }

    private static @NotNull BlueprintResponse<List<String>> readLore(final @NotNull ConfigurationNode node) {
        final ConfigurationNode loreNode = node.node("lore");
        if (ConfigNodes.isAbsent(loreNode)) {
            return BlueprintResponse.success(List.of());
        }
        if (!loreNode.isList()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_VALUE,
                    "lore",
                    "Field 'lore' must be a list of strings."
            );
        }

        final List<String> lines = new ArrayList<>();
        int index = 0;
        for (final ConfigurationNode lineNode : loreNode.childrenList()) {
            if (lineNode.isMap() || lineNode.isList()) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "lore[" + index + "]",
                        "Lore line must be a string."
                );
            }
            final String line = lineNode.getString();
            if (line == null) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "lore[" + index + "]",
                        "Lore line must be a string."
                );
            }
            lines.add(line);
            index++;
        }

        return BlueprintResponse.success(List.copyOf(lines));
    }

    private static @NotNull BlueprintResponse<List<ItemFlag>> readHideFlags(final @NotNull ConfigurationNode node) {
        final ConfigurationNode flagsNode = node.node("hide-flags");
        if (ConfigNodes.isAbsent(flagsNode)) {
            return BlueprintResponse.success(List.of());
        }
        if (!flagsNode.isList()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_VALUE,
                    "hide-flags",
                    "Field 'hide-flags' must be a list of item flags."
            );
        }

        final List<ItemFlag> flags = new ArrayList<>();
        int index = 0;
        for (final ConfigurationNode flagNode : flagsNode.childrenList()) {
            if (flagNode.isMap() || flagNode.isList()) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "hide-flags[" + index + "]",
                        "Item flag must be a string."
                );
            }
            final String rawFlag = flagNode.getString("");
            final ItemFlag flag = ConfigNodes.kebabToEnum(rawFlag, ItemFlag.class);
            if (flag == null) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "hide-flags[" + index + "]",
                        "Unknown item flag '" + rawFlag + "'."
                );
            }
            flags.add(flag);
            index++;
        }

        return BlueprintResponse.success(List.copyOf(flags));
    }

    private static @NotNull Component withoutDefaultItalics(final @NotNull Component component) {
        return component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    private record PreparedText(
            @Nullable Component staticComponent,
            @Nullable String dynamicRaw
    ) {

        @NotNull Component resolve(final @NotNull BlueprintContext context, final @NotNull TextSerializer textSerializer) {
            if (this.staticComponent != null) {
                return this.staticComponent;
            }
            return withoutDefaultItalics(ConfigNodes.resolveText(
                    this.dynamicRaw != null ? this.dynamicRaw : "",
                    context,
                    textSerializer
            ));
        }
    }
}
