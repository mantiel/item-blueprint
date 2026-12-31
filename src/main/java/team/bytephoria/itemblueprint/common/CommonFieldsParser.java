package team.bytephoria.itemblueprint.common;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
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

/**
 * Parses common fields shared by all item blueprints: {@code amount}, {@code name}, {@code lore},
 * {@code custom-model-data}, {@code glow}, {@code unbreakable} and {@code hide-flags}.
 */
public final class CommonFieldsParser {

    private CommonFieldsParser() {
        throw new UnsupportedOperationException("This class cannot be instantiated.");
    }

    /**
     * Compiles common fields of an item node into a component.
     * <p>
     * When no common field is configured the returned component is a no-op and does not touch the
     * item meta. Static names and lore lines are serialized once at compile time; only lines that
     * contain placeholders are resolved and serialized on each build.
     *
     * @param node root item node
     * @param textSerializer serializer used for name and lore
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
        final @Nullable Component staticName = hasName && !BlueprintContext.hasPlaceholders(rawName)
                ? withoutDefaultItalics(ConfigNodes.resolveText(rawName, BlueprintContext.empty(), textSerializer))
                : null;

        final BlueprintResponse<List<String>> loreResponse = readLore(node);
        if (!loreResponse.isSuccess()) {
            return loreResponse.propagate("");
        }
        final List<String> rawLore = loreResponse.value();
        final boolean hasLore = !rawLore.isEmpty();
        final @Nullable Component[] staticLore;
        final @Nullable String[] dynamicLore;
        if (hasLore) {
            staticLore = new Component[rawLore.size()];
            dynamicLore = new String[rawLore.size()];
            for (int index = 0; index < rawLore.size(); index++) {
                final String line = rawLore.get(index);
                if (BlueprintContext.hasPlaceholders(line)) {
                    dynamicLore[index] = line;
                } else {
                    staticLore[index] = withoutDefaultItalics(
                            ConfigNodes.resolveText(line, BlueprintContext.empty(), textSerializer)
                    );
                }
            }
        } else {
            staticLore = null;
            dynamicLore = null;
        }

        Integer customModelData = null;
        if (!ConfigNodes.isAbsent(node.node("custom-model-data"))) {
            final BlueprintResponse<Integer> customModelDataResponse = ConfigNodes.intField(node, "custom-model-data", 0);
            if (!customModelDataResponse.isSuccess()) {
                return customModelDataResponse.propagate("");
            }
            customModelData = customModelDataResponse.value();
        }

        final BlueprintResponse<Boolean> glowResponse = ConfigNodes.booleanField(node, "glow", false);
        if (!glowResponse.isSuccess()) {
            return glowResponse.propagate("");
        }
        final boolean glow = glowResponse.value();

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

        final boolean hasMetaFields = hasName
                || hasLore
                || customModelData != null
                || glow
                || hasUnbreakableField
                || hasHideFlags;

        if (!hasMetaFields) {
            if (!setsAmount) {
                return BlueprintResponse.success((itemStack, context) -> { });
            }
            return BlueprintResponse.success((itemStack, context) -> itemStack.setAmount(amount));
        }

        final Integer finalCustomModelData = customModelData;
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

                if (hasName) {
                    meta.displayName(staticName != null
                            ? staticName
                            : withoutDefaultItalics(ConfigNodes.resolveText(rawName, context, textSerializer)));
                }

                if (hasLore) {
                    final List<Component> lines = new ArrayList<>(rawLore.size());
                    for (int index = 0; index < staticLore.length; index++) {
                        final Component staticLine = staticLore[index];
                        lines.add(staticLine != null
                                ? staticLine
                                : withoutDefaultItalics(ConfigNodes.resolveText(dynamicLore[index], context, textSerializer)));
                    }
                    meta.lore(lines);
                }

                if (finalCustomModelData != null) {
                    meta.setCustomModelData(finalCustomModelData);
                }

                if (hasUnbreakableField) {
                    meta.setUnbreakable(unbreakable);
                }

                if (hasHideFlags) {
                    meta.addItemFlags(hideFlagsArray);
                }

                if (glow) {
                    meta.setEnchantmentGlintOverride(true);
                }
                return true;
            }
        });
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

}
