package team.bytephoria.itemblueprint.component.builtin;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;
import team.bytephoria.itemblueprint.BlueprintResult;
import team.bytephoria.itemblueprint.ItemBlueprintOptions;
import team.bytephoria.itemblueprint.component.CompiledComponent;
import team.bytephoria.itemblueprint.component.ItemComponent;
import team.bytephoria.itemblueprint.util.ConfigNodes;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Applies attribute modifiers from a list of {@code attribute}, {@code amount},
 * {@code operation} and optional {@code slot} entries. Generated modifier keys use the configured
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

        int index = 0;
        for (final ConfigurationNode entry : configurationNode.childrenList()) {
            final BlueprintResponse<CompiledModifier> modifierResponse = this.compileModifier(entry, index, attributeRegistry);
            if (!modifierResponse.isSuccess()) {
                return modifierResponse.propagate("[" + index + "]");
            }

            modifiers.add(modifierResponse.value());
            index++;
        }

        final List<CompiledModifier> finalModifiers = List.copyOf(modifiers);
        return BlueprintResponse.success((itemStack, context) -> {
            final ItemMeta meta = itemStack.getItemMeta();
            if (meta == null) {
                return;
            }

            finalModifiers.forEach(modifier -> meta.addAttributeModifier(modifier.attribute(), modifier.toBukkitModifier()));
            itemStack.setItemMeta(meta);
        });
    }

    private @NotNull BlueprintResponse<CompiledModifier> compileModifier(
            final @NotNull ConfigurationNode entry,
            final int index,
            final @NotNull Registry<Attribute> attributeRegistry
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

        final NamespacedKey modifierKey = new NamespacedKey(this.namespace, "attribute-" + index);
        return BlueprintResponse.success(new CompiledModifier(attribute, modifierKey, amount, operation, slotGroup));
    }

    private record CompiledModifier(
            @NotNull Attribute attribute,
            @NotNull NamespacedKey key,
            double amount,
            @NotNull AttributeModifier.Operation operation,
            @NotNull EquipmentSlotGroup slotGroup
    ) {

        @NotNull AttributeModifier toBukkitModifier() {
            return new AttributeModifier(this.key, this.amount, this.operation, this.slotGroup);
        }
    }
}
