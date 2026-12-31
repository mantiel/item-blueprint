package team.bytephoria.itemblueprint.component.builtin;

import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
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
import team.bytephoria.itemblueprint.text.TextSerializer;
import team.bytephoria.itemblueprint.text.TextSerializers;
import team.bytephoria.itemblueprint.util.ConfigNodes;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Configures written books with optional {@code title}, {@code author}, {@code pages} and
 * {@code generation}. Text fields use the registry's {@link TextSerializer} and resolve
 * placeholders at build time.
 */
public final class BookComponent implements ItemComponent {

    private final @NotNull TextSerializer textSerializer;

    /**
     * Creates a component that serializes book text with MiniMessage.
     */
    public BookComponent() {
        this(TextSerializers.miniMessage());
    }

    /**
     * Creates a component that serializes book text with the given serializer.
     *
     * @param textSerializer serializer used for the title, author and pages
     */
    public BookComponent(final @NotNull TextSerializer textSerializer) {
        this.textSerializer = Objects.requireNonNull(textSerializer, "textSerializer");
    }

    @Override
    public @NotNull BlueprintResponse<CompiledComponent> compile(final @NotNull ConfigurationNode configurationNode) {
        if (ConfigNodes.isAbsent(configurationNode)) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }
        if (!configurationNode.isMap()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "The book component must be a map."
            );
        }

        final BlueprintResponse<String> titleResponse = ConfigNodes.stringField(configurationNode, "title", "");
        if (!titleResponse.isSuccess()) {
            return titleResponse.propagate("");
        }
        final String rawTitle = titleResponse.value();
        final boolean hasTitle = !rawTitle.isBlank();
        final @Nullable PreparedText title = hasTitle ? this.prepareText(rawTitle) : null;

        final BlueprintResponse<String> authorResponse = ConfigNodes.stringField(configurationNode, "author", "");
        if (!authorResponse.isSuccess()) {
            return authorResponse.propagate("");
        }
        final String rawAuthor = authorResponse.value();
        final boolean hasAuthor = !rawAuthor.isBlank();
        final @Nullable PreparedText author = hasAuthor ? this.prepareText(rawAuthor) : null;

        final boolean hasPagesField = !ConfigNodes.isAbsent(configurationNode.node("pages"));
        final BlueprintResponse<List<String>> pagesResponse = readStringList(configurationNode.node("pages"), "pages");
        if (!pagesResponse.isSuccess()) {
            return pagesResponse.propagate("");
        }
        final List<String> rawPages = pagesResponse.value();
        final List<PreparedText> pages = new ArrayList<>(rawPages.size());
        for (final String rawPage : rawPages) {
            pages.add(this.prepareText(rawPage));
        }

        BookMeta.Generation generation = null;
        if (!ConfigNodes.isAbsent(configurationNode.node("generation"))) {
            final BlueprintResponse<String> generationResponse = ConfigNodes.stringField(configurationNode, "generation", "");
            if (!generationResponse.isSuccess()) {
                return generationResponse.propagate("");
            }
            generation = ConfigNodes.kebabToEnum(generationResponse.value(), BookMeta.Generation.class);
            if (generation == null) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "generation",
                        "Unknown book generation '" + generationResponse.value() + "'."
                );
            }
        }

        final boolean hasGeneration = generation != null;
        if (!hasTitle && !hasAuthor && !hasPagesField && !hasGeneration) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }

        final BookMeta.Generation finalGeneration = generation;
        final List<PreparedText> finalPages = List.copyOf(pages);
        return BlueprintResponse.success(new CompiledMetaComponent() {
            @Override
            public boolean applyMeta(
                    final @NotNull ItemStack itemStack,
                    final @NotNull ItemMeta meta,
                    final @NotNull BlueprintContext context
            ) {
                if (!(meta instanceof final BookMeta bookMeta)) {
                    return false;
                }

                if (title != null) {
                    bookMeta.title(title.resolve(context, textSerializer));
                }
                if (author != null) {
                    bookMeta.author(author.resolve(context, textSerializer));
                }
                if (hasPagesField) {
                    final List<Component> lines = new ArrayList<>(finalPages.size());
                    for (final PreparedText page : finalPages) {
                        lines.add(page.resolve(context, textSerializer));
                    }
                    bookMeta.pages(lines);
                }
                if (hasGeneration && finalGeneration != null) {
                    bookMeta.setGeneration(finalGeneration);
                }
                return true;
            }
        });
    }

    private @NotNull PreparedText prepareText(final @NotNull String raw) {
        if (BlueprintContext.hasPlaceholders(raw)) {
            return new PreparedText(null, raw);
        }
        return new PreparedText(this.textSerializer.serialize(raw), null);
    }

    private static @NotNull BlueprintResponse<List<String>> readStringList(
            final @NotNull ConfigurationNode node,
            final @NotNull String field
    ) {
        if (ConfigNodes.isAbsent(node)) {
            return BlueprintResponse.success(List.of());
        }
        if (!node.isList()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    field,
                    "Field '" + field + "' must be a list of strings."
            );
        }

        final List<String> values = new ArrayList<>();
        int index = 0;
        for (final ConfigurationNode child : node.childrenList()) {
            if (child.isMap() || child.isList()) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        field + "[" + index + "]",
                        "Book page must be a string."
                );
            }
            final String value = child.getString();
            if (value == null) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        field + "[" + index + "]",
                        "Book page must be a string."
                );
            }
            values.add(value);
            index++;
        }
        return BlueprintResponse.success(List.copyOf(values));
    }

    private record PreparedText(
            @Nullable Component staticComponent,
            @Nullable String dynamicRaw
    ) {

        @NotNull Component resolve(final @NotNull BlueprintContext context, final @NotNull TextSerializer serializer) {
            if (this.staticComponent != null) {
                return this.staticComponent;
            }
            return serializer.serialize(context.resolve(this.dynamicRaw != null ? this.dynamicRaw : ""));
        }
    }
}
