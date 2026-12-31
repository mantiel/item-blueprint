package team.bytephoria.itemblueprint;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public interface BlueprintResponse<T> {

    @NotNull BlueprintResult result();

    @Nullable T value();

    @NotNull String path();

    @NotNull String message();

    default boolean isSuccess() {
        return this.result().isSuccess();
    }

    default @NotNull T orElseThrow() {
        final T value = this.value();
        if (!this.isSuccess() || value == null) {
            throw new IllegalStateException("[" + this.path() + "] " + this.message());
        }

        return value;
    }

    @Contract("_ -> new")
    default <O> @NotNull BlueprintResponse<O> propagate(final @NotNull String pathPrefix) {
        if (this.isSuccess()) {
            throw new IllegalStateException("Cannot propagate a successful BlueprintResponse across types.");
        }

        return BlueprintResponse.error(this.result(), joinPath(pathPrefix, this.path()), this.message());
    }

    @Contract("_ -> new")
    static <T> @NotNull BlueprintResponse<T> success(final @NotNull T value) {
        return new Response<>(BlueprintResult.SUCCESS, Objects.requireNonNull(value, "value"), "", "");
    }

    @Contract("_, _, _ -> new")
    static <T> @NotNull BlueprintResponse<T> error(
            final @NotNull BlueprintResult result,
            final @NotNull String path,
            final @NotNull String message
    ) {
        if (result.isSuccess()) {
            throw new IllegalArgumentException("An error response cannot use the SUCCESS result.");
        }

        return new Response<>(result, null, path, message);
    }

    private static @NotNull String joinPath(final @NotNull String prefix, final @NotNull String path) {
        if (prefix.isEmpty()) {
            return path;
        }
        if (path.isEmpty()) {
            return prefix;
        }
        if (path.startsWith("[")) {
            return prefix + path;
        }
        return prefix + "." + path;
    }

    record Response<T>(
            @NotNull BlueprintResult result,
            @Nullable T value,
            @NotNull String path,
            @NotNull String message
    ) implements BlueprintResponse<T> {

        public Response {
            Objects.requireNonNull(result, "result");
            Objects.requireNonNull(path, "path");
            Objects.requireNonNull(message, "message");

            if (result.isSuccess() && value == null) {
                throw new IllegalArgumentException("A successful response must carry a value.");
            }
            if (!result.isSuccess() && value != null) {
                throw new IllegalArgumentException("A failed response cannot carry a value.");
            }
        }
    }

}
