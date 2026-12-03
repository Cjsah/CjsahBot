package net.cjsah.bot.core.data.req;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.cjsah.bot.core.api.ApiRequestBody;
import net.cjsah.bot.core.util.CodecUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

@Data
@Accessors(fluent = true)
@RequiredArgsConstructor
public class MessageBuilder implements ApiRequestBody {
    private final Type type;

    private String content;
    private String markdown;
    private String file;
    private CardInfo cardInfo;
    private int inputTime;

    private List<List<ButtonBuilder>> keyboard;
    private String reply;
    private String reference;

    public static MessageBuilder text(String content) {
        return new MessageBuilder(Type.TEXT).content(content);
    }

    public static MessageBuilder markdown(String content) {
        return new MessageBuilder(Type.MARKDOWN).content(content);
    }

    public static MessageBuilder input(int seconds) {
        return new MessageBuilder(Type.INPUT).inputTime(seconds);
    }

    public static MessageBuilder media(String file) {
        return new MessageBuilder(Type.MEDIA).file(file);
    }

    public static MessageBuilder card(CardInfo card) {
        return new MessageBuilder(Type.CARD).cardInfo(card);
    }

    public MessageBuilder keyboard(ButtonBuilder button) {
        ArrayList<ButtonBuilder> list = new ArrayList<>(3);
        list.add(button);
        return this.keyboard(list);
    }

    public MessageBuilder keyboard(List<ButtonBuilder> row) {
        if (row == null || row.isEmpty()) return this;
        if (this.keyboard == null) this.keyboard = new ArrayList<>(2);
        this.keyboard.add(row);
        return this;
    }

    /** Returns an independent copy of this message, including its keyboard and buttons. */
    public MessageBuilder copy() {
        MessageBuilder copy = new MessageBuilder(this.type);
        copy.content = this.content;
        copy.markdown = this.markdown;
        copy.file = this.file;
        copy.cardInfo = this.cardInfo;
        copy.inputTime = this.inputTime;
        copy.reply = this.reply;
        copy.reference = this.reference;

        if (this.keyboard != null) {
            copy.keyboard = new ArrayList<>(this.keyboard.size());
            for (List<ButtonBuilder> row : this.keyboard) {
                if (row == null) {
                    copy.keyboard.add(null);
                    continue;
                }
                List<ButtonBuilder> rowCopy = new ArrayList<>(row.size());
                for (ButtonBuilder button : row) {
                    rowCopy.add(button == null ? null : button.copy());
                }
                copy.keyboard.add(rowCopy);
            }
        }
        return copy;
    }

    public String build() {
        JsonObject object = new JsonObject();
        this.type.encoder.accept(object, this);
        object.addProperty("msg_type", this.type.code);
        if (this.reply != null) {
            object.addProperty("msg_id", this.reply);
        }
        if (this.reference != null) {
            JsonObject reference = new JsonObject();
            object.add("message_reference", reference);
            reference.addProperty("message_id", this.reference);
        }
        if (this.keyboard != null && !this.keyboard.isEmpty()) {
            List<List<ButtonBuilder>> buttons = this.keyboard.stream()
                .<List<ButtonBuilder>>map(row -> {
                    if (row == null || row.isEmpty()) return List.of();
                    return row.stream().filter(Objects::nonNull).toList();
                })
                .filter(it -> !it.isEmpty())
                .toList();

            if (!buttons.isEmpty()) {
                JsonElement element = CodecUtil.encodeOrigin(ButtonBuilder.CODEC_KEYBOARD, buttons).orElse(_ -> JsonNull.INSTANCE);
                if (!element.isJsonNull()) {
                    JsonObject keyboard = new JsonObject();
                    object.add("keyboard", keyboard);
                    keyboard.add("content", element);
                }
            }
        }
        return CodecUtil.GSON.toJson(object);
    }

    @Override
    public String toString() {
        return switch (this.type) {
            case TEXT, MARKDOWN -> this.content;
            case INPUT -> "[INPUT] %ds".formatted(this.inputTime);
            case MEDIA -> "[MEDIA] " + this.file;
            case CARD -> "[CARD] %s\n%s".formatted(this.cardInfo.title(), this.cardInfo.description());
        };
    }

    @Override
    public String payload() {
        return this.build();
    }

    @RequiredArgsConstructor
    private enum Type {
        TEXT(0, (json, builder) -> json.addProperty("content", builder.content)),
        MARKDOWN(2, (json, builder) -> {
            JsonObject markdown = new JsonObject();
            json.add("markdown", markdown);
            markdown.addProperty("content", builder.content);
        }),
        INPUT(6, (json, builder) -> {
            JsonObject input = new JsonObject();
            json.add("input_notify", input);
            input.addProperty("input_type", 1);
            input.addProperty("input_second", builder.inputTime);
        }),
        MEDIA(7, (json, builder) -> {
            JsonObject markdown = new JsonObject();
            json.add("media", markdown);
            markdown.addProperty("file_info", builder.file);

        }),
        CARD(8, (json, builder) -> {
            JsonElement content = CodecUtil.encodeOrigin(CardInfo.CODEC, builder.cardInfo).orElse(_ -> JsonNull.INSTANCE);
            JsonObject card = new JsonObject();
            json.add("card", card);
            card.addProperty("type", "tuwen");
            card.add("content", content);
        }),
        ;

        private final int code;
        private final BiConsumer<JsonObject, MessageBuilder> encoder;
    }
}
