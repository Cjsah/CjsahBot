package net.cjsah.bot.core.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Unit;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.Encoder;
import com.mojang.serialization.JsonOps;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.function.Function;
import java.util.function.Supplier;

@SuppressWarnings("unused")
public class ExtraCodecs {
    public static final Codec<JsonElement> JSON = Codec.PASSTHROUGH.xmap(
        dynamic -> dynamic.convert(JsonOps.INSTANCE).getValue(),
        object -> new Dynamic<>(JsonOps.INSTANCE, object)
    );

    public static final Codec<JsonObject> JSON_OBJECT = Codec.PASSTHROUGH.comapFlatMap(
        dynamic -> {
            JsonElement value = dynamic.convert(JsonOps.INSTANCE).getValue();
            return value.isJsonObject() ?
                DataResult.success(value.getAsJsonObject()) :
                DataResult.error(() -> "Not a JSON object");
        },
        object -> new Dynamic<>(JsonOps.INSTANCE, object)
    );

    public static final Codec<JsonArray> JSON_ARRAY = Codec.PASSTHROUGH.comapFlatMap(
        dynamic -> {
            JsonElement value = dynamic.convert(JsonOps.INSTANCE).getValue();
            return value.isJsonArray() ?
                DataResult.success(value.getAsJsonArray()) :
                DataResult.error(() -> "Not a JSON array");
        },
        object -> new Dynamic<>(JsonOps.INSTANCE, object)
    );

    public static final Codec<Unit> UNIT = JSON.xmap(_ -> Unit.INSTANCE, _ -> new JsonObject());

    public static final Codec<Instant> TIMESTAMP = Codec.LONG.xmap(Instant::ofEpochSecond, Instant::getEpochSecond);

    public static final Codec<Integer> STR_TO_INT = string2Number(Codec.INT, Integer::parseInt);
    public static final Codec<Long> STR_TO_LONG = string2Number(Codec.LONG, Long::parseLong);

    public static final Codec<String> TEXT = Codec.either(Codec.STRING, Codec.PASSTHROUGH).comapFlatMap(
        value -> value.map(DataResult::success, number -> number.asNumber().map(Number::toString)), Either::left);

    public static final Codec<Instant> ISO8601 = Codec.STRING.xmap(
        it -> OffsetDateTime.parse(it).toInstant(),
        Instant::toString
    );

    public static final Codec<OffsetDateTime> ISO8601_DATE = ISO8601.xmap(
        instant -> instant.atOffset(ZoneOffset.ofHours(8)),
        OffsetDateTime::toInstant
    );

    public static final Codec<BufferedImage> IMAGE_PNG = Codec.STRING.flatXmap(
        it -> {
            String base64 = it.replace("data:image/png;base64,", "");
            try (ByteArrayInputStream bis = new ByteArrayInputStream(base64(base64))) {
                return DataResult.success(ImageIO.read(bis));
            } catch (IOException e) {
                return DataResult.error(e::getMessage);
            }
        },
        it -> {
            if (it == null) return DataResult.error(() -> "Image is null");
            try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                ImageIO.write(it, "png", baos);
                return DataResult.success("data:image/png;base64," + base64(baos.toByteArray()));
            } catch (IOException e) {
                return DataResult.error(e::getMessage);
            }
        }
    );

    public static <T> Codec<T> supplier(Supplier<T> factory) {
        return Codec.of(Encoder.empty(), Decoder.unit(factory)).codec();
    }

    public static <T> Codec<T> string2Number(Codec<T> codec, Function<String, T> factory) {
        return Codec.either(codec, Codec.STRING)
            .comapFlatMap(either -> either.map(DataResult::success, it -> {
                try {
                    return DataResult.success(factory.apply(it));
                } catch (NumberFormatException e) {
                    return DataResult.error(e::getMessage);
                }
            }), Either::left);
    }

    public static String base64(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }

    public static byte[] base64(String base64) {
        return Base64.getDecoder().decode(base64);
    }

}
