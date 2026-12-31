package team.bytephoria.itemblueprint;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Result of a parsing or validation step: either a value with {@link BlueprintResult#SUCCESS}, or
 * an error carrying a {@link BlueprintResult}, a config {@link #path()} such as
 * {@code components.enchantments[0].level} and a human-readable message.
 *
 * @param <T> type of the produced value
 */
public interface BlueprintResponse<T> {

    /**
     * Returns the outcome of this response.
     *
     * @return the result, never {@link BlueprintResult#SUCCESS} on an error response
     */
    @NotNull BlueprintResult result();

    /**
     * Returns the value when this response is successful.
     *
     * @return the value, or {@code null} on an error response
     */
    @Nullable T value();

    /**
     * Returns the config path the error refers to, relative to the node being compiled.
     *
     * @return the path, or an empty string for the root
     */
    @NotNull String path();

    /**
     * Returns a human-readable error message, or an empty string on success.
     *
     * @return the message
     */
    @NotNull String message();

    /**
     * Returns whether this response is successful.
     *
     * @return {@code true} when {@link #result()} is {@link BlueprintResult#SUCCESS}
     */
    default boolean isSuccess() {
        return this.result().isSuccess();
    }

    /**
     * Returns the value or throws when this response is an error.
     *
     * @return the non-null value
     * @throws IllegalStateException if this response is not successful
     */
    default @NotNull T orElseThrow() {
        final T value = this.value();
        if (!this.isSuccess() || value == null) {
            throw new IllegalStateException("[" + this.path() + "] " + this.message());
        }

        return value;
    }

    /**
     * Returns an error response with {@code pathPrefix} prepended to the current path.
     * <p>
     * An empty prefix keeps the path unchanged; an indexed child path such as {@code [0].id} is
     * joined without a dot, producing {@code enchantments[0].id}.
     *
     * @param pathPrefix prefix to prepend
     * @param <O> unused target value type
     * @return a new error response
     * @throws IllegalStateException if this response is successful
     */
    @Contract("_ -> new")
    default <O> @NotNull BlueprintResponse<O> propagate(final @NotNull String pathPrefix) {
        if (this.isSuccess()) {
            throw new IllegalStateException("Cannot propagate a successful BlueprintResponse across types.");
        }

        return BlueprintResponse.error(this.result(), joinPath(pathPrefix, this.path()), this.message());
    }

    /**
     * Creates a successful response.
     *
     * @param value the non-null value
     * @param <T> value type
     * @return a successful response
     */
    @Contract("_ -> new")
    static <T> @NotNull BlueprintResponse<T> success(final @NotNull T value) {
        return new Response<>(BlueprintResult.SUCCESS, Objects.requireNonNull(value, "value"), "", "");
    }

    /**
     * Creates an error response.
     *
     * @param result failure result, must not be {@link BlueprintResult#SUCCESS}
     * @param path config path of the error
     * @param message human-readable message
     * @param <T> value type
     * @return an error response
     */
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

    /**
     * Immutable {@link BlueprintResponse} implementation.
     *
     * @param result outcome
     * @param value value for successful responses, {@code null} for errors
     * @param path config path of the error
     * @param message human-readable message
     * @param <T> value type
     */
    record Response<T>(
            @NotNull BlueprintResult result,
            @Nullable T value,
            @NotNull String path,
            @NotNull String message
    ) implements BlueprintResponse<T> {

        /**
         * Validates invariants between {@code result} and {@code value}.
         */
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
