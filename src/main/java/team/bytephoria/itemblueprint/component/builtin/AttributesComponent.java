package team.bytephoria.itemblueprint.component.builtin;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;
import team.bytephoria.itemblueprint.BlueprintResult;
import team.bytephoria.itemblueprint.ItemBlueprintOptions;
import team.bytephoria.itemblueprint.component.CompiledComponent;
import team.bytephoria.itemblueprint.component.CompiledMetaComponent;
import team.bytephoria.itemblueprint.component.ItemComponent;
import team.bytephoria.itemblueprint.context.BlueprintContext;
import team.bytephoria.itemblueprint.util.ConfigNodes;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Applies attribute modifiers from a list of {@code attribute}, {@code amount},
 * {@code operation} and optional {@code slot} entries. An optional {@code id} sets the modifier
 * key explicitly; otherwise keys are generated as {@code attribute-<index>} in the configured
 * namespace.
 */
public final class AttributesComponent implements ItemComponent {

    private final @NotNull String namespace;

    /**
     * Creates a component that generates modifier keys in the default namespace.
     */
    public AttributesComponent() {
        this(ItemBlueprintOptions.DEFAULT_NAMESPACE);
    }

    /**
     * Creates a component that generates modifier keys in the given namespace.
     *
     * @param namespace key namespace
     */
    public AttributesComponent(final @NotNull String namespace) {
        this.namespace = Objects.requireNonNull(namespace, "namespace");
        if (NamespacedKey.fromString(namespace + ":probe") == null) {
            throw new IllegalArgumentException("Invalid namespace '" + namespace + "'.");
        }
    }

    @Override
    public @NotNull BlueprintResponse<CompiledComponent> compile(final @NotNull ConfigurationNode configurationNode) {
        if (ConfigNodes.isAbsent(configurationNode)) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }
        if (!configurationNode.isList()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "The attributes component must be a list of attribute modifiers."
            );
        }

        final Registry<Attribute> attributeRegistry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ATTRIBUTE);
        final List<CompiledModifier> modifiers = new ArrayList<>();
        final Set<NamespacedKey> usedKeys = new HashSet<>();

        int index = 0;
        for (final ConfigurationNode entry : configurationNode.childrenList()) {
            final BlueprintResponse<CompiledModifier> modifierResponse = this.compileModifier(entry, index, attributeRegistry, usedKeys);
            if (!modifierResponse.isSuccess()) {
                return modifierResponse.propagate("[" + index + "]");
            }

            modifiers.add(modifierResponse.value());
            index++;
        }

        if (modifiers.isEmpty()) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }

        final List<CompiledModifier> finalModifiers = List.copyOf(modifiers);
        return BlueprintResponse.success(new CompiledMetaComponent() {
            @Override
            public boolean applyMeta(
                    final @NotNull ItemStack itemStack,
                    final @NotNull ItemMeta meta,
                    final @NotNull BlueprintContext context
            ) {
                for (final CompiledModifier modifier : finalModifiers) {
                    meta.addAttributeModifier(modifier.attribute(), modifier.modifier());
                }
                return true;
            }
        });
    }

    private @NotNull BlueprintResponse<CompiledModifier> compileModifier(
            final @NotNull ConfigurationNode entry,
            final int index,
            final @NotNull Registry<Attribute> attributeRegistry,
            final @NotNull Set<NamespacedKey> usedKeys
    ) {
        if (!entry.isMap()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "Attribute modifier must be a map."
            );
        }

        final BlueprintResponse<String> attributeResponse = ConfigNodes.requiredString(entry, "attribute");
        if (!attributeResponse.isSuccess()) {
            return attributeResponse.propagate("");
        }

        final Attribute attribute = ConfigNodes.registryValue(attributeRegistry, attributeResponse.value());
        if (attribute == null) {
            return BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "attribute", "Unknown attribute '" + attributeResponse.value() + "'.");
        }

        final BlueprintResponse<Double> amountResponse = ConfigNodes.doubleField(entry, "amount", 0.0);
        if (!amountResponse.isSuccess()) {
            return amountResponse.propagate("");
        }
        final double amount = amountResponse.value();
        if (!Double.isFinite(amount)) {
            return BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "amount", "Field 'amount' must be a finite number.");
        }

        final BlueprintResponse<String> operationResponse = ConfigNodes.requiredString(entry, "operation");
        if (!operationResponse.isSuccess()) {
            return operationResponse.propagate("");
        }

        final AttributeModifier.Operation operation = ConfigNodes.kebabToEnum(operationResponse.value(), AttributeModifier.Operation.class);
        if (operation == null) {
            return BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "operation", "Unknown operation '" + operationResponse.value() + "'.");
        }

        final BlueprintResponse<String> slotResponse = ConfigNodes.stringField(entry, "slot", "any");
        if (!slotResponse.isSuccess()) {
            return slotResponse.propagate("");
        }
        final String rawSlot = slotResponse.value();
        final EquipmentSlotGroup slotGroup = EquipmentSlotGroup.getByName(rawSlot.trim().toLowerCase(Locale.ROOT));
        if (slotGroup == null) {
            return BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "slot", "Unknown equipment slot group '" + rawSlot + "'.");
        }

        final NamespacedKey modifierKey;
        if (!ConfigNodes.isAbsent(entry.node("id"))) {
            final BlueprintResponse<String> idResponse = ConfigNodes.requiredString(entry, "id");
            if (!idResponse.isSuccess()) {
                return idResponse.propagate("");
            }
            modifierKey = this.parseModifierKey(idResponse.value());
            if (modifierKey == null) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "id",
                        "Invalid attribute modifier id '" + idResponse.value() + "'."
                );
            }
        } else {
            modifierKey = new NamespacedKey(this.namespace, "attribute-" + index);
        }

        if (!usedKeys.add(modifierKey)) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_VALUE,
                    "id",
                    "Duplicate attribute modifier id '" + modifierKey + "'."
            );
        }

        final AttributeModifier modifier = new AttributeModifier(modifierKey, amount, operation, slotGroup);
        return BlueprintResponse.success(new CompiledModifier(attribute, modifier));
    }

    private @Nullable NamespacedKey parseModifierKey(final @NotNull String raw) {
        final String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }

        try {
            if (trimmed.indexOf(':') < 0) {
                return new NamespacedKey(this.namespace, trimmed);
            }
            return NamespacedKey.fromString(trimmed);
        } catch (final IllegalArgumentException exception) {
            return null;
        }
    }

    private record CompiledModifier(
            @NotNull Attribute attribute,
            @NotNull AttributeModifier modifier
    ) { }
}
