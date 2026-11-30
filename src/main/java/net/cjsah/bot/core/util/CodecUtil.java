package net.cjsah.bot.core.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@SuppressWarnings("unused")
public final class CodecUtil {
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public static <T> Either<T, String> decode(Codec<T> codec, String jsonStr) {
        return decode(codec, JsonParser.parseString(jsonStr), Function.identity());
    }

    public static <T> Either<T, String> decode(Codec<T> codec, JsonElement json) {
        return decode(codec, json, Function.identity());
    }

    public static <T, R> Either<T, R> decode(Codec<T> codec, String jsonStr, Function<String, R> failMapping) {
        return decode(codec, JsonParser.parseString(jsonStr), failMapping);
    }

    public static <T, R> Either<T, R> decode(Codec<T> codec, JsonElement json, Function<String, R> failMapping) {
        DataResult<T> parseResult = codec.parse(JsonOps.INSTANCE, json);
        Optional<DataResult.Error<T>> error = parseResult.error();
        Optional<T> result = parseResult.result();
        return result.<Either<T, R>>map(Either::left).orElseGet(() -> {
            String msg = error.map(DataResult.Error::message).orElse("Unknown");
            return Either.right(failMapping.apply(msg));
        });
    }

    public static <T> Either<String, String> encode(Codec<T> codec, T data) {
        return encode(codec, data, Function.identity());
    }

    public static <T, R> Either<String, R> encode(Codec<T> codec, T data, Function<String, R> failMapping) {
        DataResult<JsonElement> parseResult = codec.encodeStart(JsonOps.INSTANCE, data);
        Optional<JsonElement> result = parseResult.result();
        Optional<DataResult.Error<JsonElement>> error = parseResult.error();
        if (result.isPresent()) {
            return Either.left(GSON.toJson(result.get()));
        } else {
            String msg = error.map(DataResult.Error::message).orElse("Unknown");
            return Either.right(failMapping.apply(msg));
        }
    }

    public static <T> Either<JsonElement, String> encodeOrigin(Codec<T> codec, T data) {
        DataResult<JsonElement> parseResult = codec.encodeStart(JsonOps.INSTANCE, data);
        Optional<JsonElement> result = parseResult.result();
        Optional<DataResult.Error<JsonElement>> error = parseResult.error();
        if (result.isPresent()) {
            return Either.left(result.get());
        } else {
            String msg = error.map(DataResult.Error::message).orElse("Unknown");
            return Either.right(msg);
        }
    }

    public static <T extends Enum<T>> Codec<T> fromEnum(Class<T> clazz) {
        return fromEnum(clazz, false);
    }

    public static <T extends Enum<T>> Codec<T> fromEnum(Class<T> clazz, boolean defaultLast) {
        T[] enums = clazz.getEnumConstants();
        Map<Integer, T> map = Arrays.stream(enums).collect(Collectors.toMap(Enum::ordinal, Function.identity()));
        if (defaultLast) {
            T last = enums[enums.length - 1];
            return Codec.INT.xmap(it -> map.getOrDefault(it, last), Enum::ordinal);
        } else {
            return Codec.INT.comapFlatMap(
                it -> Optional.ofNullable(map.get(it))
                    .map(DataResult::success)
                    .orElseGet(() -> DataResult.error(() -> "Unknown enum value: " + it)),
                Enum::ordinal
            );
        }
    }

    public static <T extends Enum<T>> Codec<T> fromEnumName(Class<T> clazz) {
        return fromEnumStr(clazz, Enum::name);
    }

    public static <T extends Enum<T>> Codec<T> fromEnumStr(Class<T> clazz, Function<T, String> keyMapping) {
        T[] enums = clazz.getEnumConstants();
        Map<String, T> map = Arrays.stream(enums).collect(Collectors.toMap(keyMapping, Function.identity()));
        return Codec.STRING.comapFlatMap(
            it -> Optional.ofNullable(map.get(it))
                .map(DataResult::success)
                .orElseGet(() -> DataResult.error(() -> "Unknown enum name: " + it)),
            keyMapping
        );

    }

    public static <T extends Enum<T>, K> Codec<T> fromEnumValue(Class<T> clazz, Function<T, K> keyMapping, Codec<K> baseCodec) {
        T[] enums = clazz.getEnumConstants();
        Map<K, T> map = Arrays.stream(enums).collect(Collectors.toMap(keyMapping, Function.identity()));
        return baseCodec.comapFlatMap(
            it -> Optional.ofNullable(map.get(it))
                .map(DataResult::success)
                .orElseGet(() -> DataResult.error(() -> "Unknown enum mapping: " + it)),
            keyMapping
        );

    }
}
