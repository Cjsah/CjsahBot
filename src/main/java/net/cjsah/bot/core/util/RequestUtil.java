package net.cjsah.bot.core.util;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;

import java.util.function.Consumer;

public class RequestUtil {
    private static final Consumer<HttpRequest> NO_CONFIGURATION = _ -> {};

    public static <T> Either<T, Error> get(String url, Codec<T> codec) {
        return get(url, codec, NO_CONFIGURATION);
    }

    public static <T> Either<T, Error> get(String url, Codec<T> codec, Consumer<HttpRequest> configure) {
        HttpRequest request = HttpRequest.get(url);
        configure.accept(request);
        return request(request, codec);
    }

    public static <T> Either<T, Error> post(String url, String body, Codec<T> codec) {
        return post(url, body, codec, NO_CONFIGURATION);
    }

    public static <T> Either<T, Error> post(String url, String body, Codec<T> codec, Consumer<HttpRequest> configure) {
        HttpRequest request = HttpRequest.post(url)
            .header("Content-Type", "application/json")
            .body(body);
        configure.accept(request);
        return request(request, codec);
    }

    public static <T> Either<T, Error> put(String url, String body, Codec<T> codec) {
        return put(url, body, codec, NO_CONFIGURATION);
    }

    public static <T> Either<T, Error> put(String url, String body, Codec<T> codec, Consumer<HttpRequest> configure) {
        HttpRequest request = HttpRequest.put(url)
            .header("Content-Type", "application/json")
            .body(body);
        configure.accept(request);
        return request(request, codec);
    }

    public static <T> Either<T, Error> delete(String url, Codec<T> codec) {
        return delete(url, codec, NO_CONFIGURATION);
    }

    public static <T> Either<T, Error> delete(String url, Codec<T> codec, Consumer<HttpRequest> configure) {
        HttpRequest request = HttpRequest.delete(url);
        configure.accept(request);
        return request(request, codec);
    }

    public static <T> Either<T, Error> request(HttpRequest request, Codec<T> codec) {
        try (HttpResponse response = request.execute()) {
            if (response.getStatus() != 200) {
                return Either.right(new Error(response.getStatus(), response.body()));
            }
            String body = response.body();
            Either<T, String> decode = CodecUtil.decode(codec, body);
            if (decode.isLeft()) {
                T value = decode.left().orElseThrow();
                return Either.left(value);
            }
            String error = decode.right().orElseThrow();
            return Either.right(new Error(1500, error));
        }
    }

    public record Error(int code, String message) {
        @Override
        public String toString() {
            return "[" + this.code + "]" + this.message;
        }
    }
}
