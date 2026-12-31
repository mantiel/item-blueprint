package team.bytephoria.itemblueprint.component.builtin;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;
import team.bytephoria.itemblueprint.BlueprintResult;
import team.bytephoria.itemblueprint.component.CompiledComponent;
import team.bytephoria.itemblueprint.component.CompiledMetaComponent;
import team.bytephoria.itemblueprint.component.ItemComponent;
import team.bytephoria.itemblueprint.context.BlueprintContext;
import team.bytephoria.itemblueprint.util.ConfigNodes;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Configures the tool data component with optional {@code default-mining-speed},
 * {@code damage-per-block} and {@code rules}. Each rule targets either a list of {@code blocks}
 * or a block {@code tag}, and may set {@code speed} and {@code correct-for-drops}.
 */
public final class ToolComponent implements ItemComponent {

    /**
     * Creates a new ToolComponent.
     */
    public ToolComponent() { }

    @Override
    public @NotNull BlueprintResponse<CompiledComponent> compile(final @NotNull ConfigurationNode configurationNode) {
        if (ConfigNodes.isAbsent(configurationNode)) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }
        if (!configurationNode.isMap()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "The tool component must be a map."
            );
        }

        Float defaultMiningSpeed = null;
        if (!ConfigNodes.isAbsent(configurationNode.node("default-mining-speed"))) {
            final BlueprintResponse<Double> speedResponse = ConfigNodes.doubleField(configurationNode, "default-mining-speed", 1.0);
            if (!speedResponse.isSuccess()) {
                return speedResponse.propagate("");
            }
            final double value = speedResponse.value();
            if (!Double.isFinite(value) || value < 0.0) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "default-mining-speed",
                        "Field 'default-mining-speed' must be a non-negative finite number."
                );
            }
            defaultMiningSpeed = (float) value;
        }

        Integer damagePerBlock = null;
        if (!ConfigNodes.isAbsent(configurationNode.node("damage-per-block"))) {
            final BlueprintResponse<Integer> damageResponse = ConfigNodes.intField(configurationNode, "damage-per-block", 1);
            if (!damageResponse.isSuccess()) {
                return damageResponse.propagate("");
            }
            damagePerBlock = damageResponse.value();
            if (damagePerBlock < 0) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "damage-per-block",
                        "Field 'damage-per-block' must be 0 or greater (got " + damagePerBlock + ")."
                );
            }
        }

        final List<CompiledRule> rules = new ArrayList<>();
        final ConfigurationNode rulesNode = configurationNode.node("rules");
        if (!ConfigNodes.isAbsent(rulesNode)) {
            if (!rulesNode.isList()) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_SHAPE,
                        "rules",
                        "Field 'rules' must be a list of tool rules."
                );
            }

            int index = 0;
            for (final ConfigurationNode entry : rulesNode.childrenList()) {
                final BlueprintResponse<CompiledRule> ruleResponse = compileRule(entry);
                if (!ruleResponse.isSuccess()) {
                    return ruleResponse.propagate("rules[" + index + "]");
                }
                rules.add(ruleResponse.value());
                index++;
            }
        }

        final Float finalDefaultMiningSpeed = defaultMiningSpeed;
        final Integer finalDamagePerBlock = damagePerBlock;
        final List<CompiledRule> finalRules = List.copyOf(rules);
        if (finalDefaultMiningSpeed == null && finalDamagePerBlock == null && finalRules.isEmpty()) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }

        return BlueprintResponse.success(new CompiledMetaComponent() {
            @Override
            public boolean applyMeta(
                    final @NotNull ItemStack itemStack,
                    final @NotNull ItemMeta meta,
                    final @NotNull BlueprintContext context
            ) {
                final org.bukkit.inventory.meta.components.ToolComponent tool = meta.getTool();
                if (finalDefaultMiningSpeed != null) {
                    tool.setDefaultMiningSpeed(finalDefaultMiningSpeed);
                }
                if (finalDamagePerBlock != null) {
                    tool.setDamagePerBlock(finalDamagePerBlock);
                }
                for (final CompiledRule rule : finalRules) {
                    if (rule.tag() != null) {
                        tool.addRule(rule.tag(), rule.speed(), rule.correctForDrops());
                    } else if (rule.blocks() != null) {
                        tool.addRule(rule.blocks(), rule.speed(), rule.correctForDrops());
                    }
                }
                meta.setTool(tool);
                return true;
            }
        });
    }

    private static @NotNull BlueprintResponse<CompiledRule> compileRule(final @NotNull ConfigurationNode entry) {
        if (!entry.isMap()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "Tool rule must be a map."
            );
        }

        final boolean hasBlocks = !ConfigNodes.isAbsent(entry.node("blocks"));
        final boolean hasTag = !ConfigNodes.isAbsent(entry.node("tag"));
        if (!hasBlocks && !hasTag) {
            return BlueprintResponse.error(
                    BlueprintResult.MISSING_FIELD,
                    "blocks",
                    "Tool rule must define either 'blocks' or 'tag'."
            );
        }
        if (hasBlocks && hasTag) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_VALUE,
                    "blocks",
                    "Tool rule cannot define both 'blocks' and 'tag'."
            );
        }

        List<Material> blocks = null;
        Tag<Material> tag = null;
        if (hasBlocks) {
            final BlueprintResponse<List<Material>> blocksResponse = readBlocks(entry.node("blocks"));
            if (!blocksResponse.isSuccess()) {
                return blocksResponse.propagate("");
            }
            blocks = blocksResponse.value();
        } else {
            final BlueprintResponse<String> tagResponse = ConfigNodes.requiredString(entry, "tag");
            if (!tagResponse.isSuccess()) {
                return tagResponse.propagate("");
            }
            tag = resolveBlockTag(tagResponse.value());
            if (tag == null) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "tag",
                        "Unknown block tag '" + tagResponse.value() + "'."
                );
            }
        }

        Float speed = null;
        if (!ConfigNodes.isAbsent(entry.node("speed"))) {
            final BlueprintResponse<Double> speedResponse = ConfigNodes.doubleField(entry, "speed", 1.0);
            if (!speedResponse.isSuccess()) {
                return speedResponse.propagate("");
            }
            final double value = speedResponse.value();
            if (!Double.isFinite(value) || value < 0.0) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "speed",
                        "Field 'speed' must be a non-negative finite number."
                );
            }
            speed = (float) value;
        }

        Boolean correctForDrops = null;
        if (!ConfigNodes.isAbsent(entry.node("correct-for-drops"))) {
            final BlueprintResponse<Boolean> correctResponse = ConfigNodes.booleanField(entry, "correct-for-drops", false);
            if (!correctResponse.isSuccess()) {
                return correctResponse.propagate("");
            }
            correctForDrops = correctResponse.value();
        }

        return BlueprintResponse.success(new CompiledRule(blocks, tag, speed, correctForDrops));
    }

    private static @NotNull BlueprintResponse<List<Material>> readBlocks(final @NotNull ConfigurationNode blocksNode) {
        if (!blocksNode.isList()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "blocks",
                    "Field 'blocks' must be a list of block names."
            );
        }

        final List<Material> blocks = new ArrayList<>();
        int index = 0;
        for (final ConfigurationNode blockNode : blocksNode.childrenList()) {
            if (blockNode.isMap() || blockNode.isList()) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "blocks[" + index + "]",
                        "Block must be a material name."
                );
            }
            final String rawBlock = blockNode.getString("");
            final Material material = ConfigNodes.materialByName(rawBlock);
            if (material == null || !material.isBlock() || material.isAir()) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "blocks[" + index + "]",
                        "Unknown block material '" + rawBlock + "'."
                );
            }
            blocks.add(material);
            index++;
        }

        if (blocks.isEmpty()) {
            return BlueprintResponse.error(
                    BlueprintResult.MISSING_FIELD,
                    "blocks",
                    "Field 'blocks' must contain at least one block."
            );
        }
        return BlueprintResponse.success(List.copyOf(blocks));
    }

    private static @Nullable Tag<Material> resolveBlockTag(final @NotNull String raw) {
        final String normalized = raw.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        if (normalized.isEmpty()) {
            return null;
        }

        final NamespacedKey key;
        try {
            key = NamespacedKey.fromString(normalized);
        } catch (final IllegalArgumentException exception) {
            return null;
        }
        if (key == null) {
            return null;
        }
        return Bukkit.getTag(Tag.REGISTRY_BLOCKS, key, Material.class);
    }

    private record CompiledRule(
            @Nullable List<Material> blocks,
            @Nullable Tag<Material> tag,
            @Nullable Float speed,
            @Nullable Boolean correctForDrops
    ) { }
}
