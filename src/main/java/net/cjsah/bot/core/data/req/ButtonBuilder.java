package net.cjsah.bot.core.data.req;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.cjsah.bot.core.util.CodecUtil;

import java.util.List;
import java.util.Optional;

@Data
@AllArgsConstructor
@Accessors(fluent = true)
public class ButtonBuilder {
    public static final Codec<ButtonBuilder> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Render.CODEC.fieldOf("render_data").forGetter(ButtonBuilder::render),
        Action.CODEC.fieldOf("action").forGetter(ButtonBuilder::action),
        Codec.STRING.optionalFieldOf("id", "").forGetter(ButtonBuilder::id),
        Codec.STRING.optionalFieldOf("group_id", "").forGetter(ButtonBuilder::group)
    ).apply(instance, ButtonBuilder::new));
    public static final Codec<List<List<ButtonBuilder>>> CODEC_KEYBOARD = CODEC
        .listOf().fieldOf("buttons").codec()
        .listOf().fieldOf("rows").codec();


    private final Render render;
    private final Action action;
    private String id = "";
    private String group = "";

    public ButtonBuilder(String text) {
        this.render = new Render(text);
        this.action = new Action();
    }

    public ButtonBuilder copy() {
        return new ButtonBuilder(this.render.copy(), this.action.copy(), this.id, this.group);
    }

    @Data
    @RequiredArgsConstructor
    @AllArgsConstructor
    @Accessors(fluent = true)
    public static class Render {
        public static final Codec<Render> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("label").forGetter(Render::text),
            Codec.STRING.optionalFieldOf("visited_label", "").forGetter(Render::clicked),
            Style.CODEC.optionalFieldOf("style", Style.NONE).forGetter(Render::style)
        ).apply(instance, Render::new));

        private final String text;
        private String clicked = "";
        private Style style = Style.NONE;

        private Render copy() {
            return new Render(this.text, this.clicked, this.style);
        }

        @RequiredArgsConstructor
        public enum Style {
            NONE(-1),
            GRAY_BORDER(0),
            BLUE_BORDER(1),
            RED_TEXT(3),
            WHITE_TEXT(4);

            public static final Codec<Style> CODEC = CodecUtil.fromEnumValue(Style.class, it -> it.value, Codec.INT);
            private final int value;
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Accessors(fluent = true)
    public static class Action {
        public static final Codec<Action> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Type.CODEC.fieldOf("type").forGetter(Action::type),
            Codec.STRING.fieldOf("data").forGetter(Action::data),
            Codec.STRING.optionalFieldOf("unsupport_tips", "").forGetter(Action::unsupportedText),
            Codec.BOOL.optionalFieldOf("enter", false).forGetter(Action::enter),
            Codec.BOOL.optionalFieldOf("reply", false).forGetter(Action::reply),
            Codec.INT.optionalFieldOf("anchor", 0).forGetter(Action::anchor),
            Permission.CODEC.fieldOf("permission").forGetter(Action::permission),
            Modal.CODEC.optionalFieldOf("modal").forGetter(it -> it.modal)
        ).apply(instance, Action::new));

        private Type type;
        private String data;
        private String unsupportedText = "";
        private boolean enter = false;
        private boolean reply = false;
        private int anchor = 0;
        private Permission permission = Permission.all();
        @Getter(AccessLevel.NONE)
        @Setter(AccessLevel.NONE)
        private Optional<Modal> modal = Optional.empty();

        private Action copy() {
            return new Action(this.type, this.data, this.unsupportedText, this.enter, this.reply, this.anchor, this.permission, this.modal.map(Modal::copy));
        }

        public Modal modal(String text) {
            if (this.modal.isEmpty()) {
                this.modal = Optional.of(new Modal(text));
            }
            return this.modal.get();
        }

        @RequiredArgsConstructor
        public enum Type {
            JUMP(0),
            CALLBACK(1),
            COMMAND(2);

            public static final Codec<Type> CODEC = CodecUtil.fromEnumValue(Type.class, it -> it.type, Codec.INT);
            private final int type;
        }

        public record Permission(Type type, List<String> available) {
            public static final Codec<Permission> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Type.CODEC.fieldOf("type").forGetter(Permission::type),
                Codec.STRING.listOf().optionalFieldOf("specify_user_ids", List.of()).forGetter(Permission::available)
            ).apply(instance, Permission::new));

            public static Permission specify(List<String> available) {
                return new Permission(Type.SPECIFY, available);
            }

            public static Permission admin() {
                return new Permission(Type.ADMIN, List.of());
            }

            public static Permission all() {
                return new Permission(Type.ALL, List.of());
            }

            @RequiredArgsConstructor
            public enum Type {
                NONE(-1),
                SPECIFY(0),
                ADMIN(1),
                ALL(2);

                public static final Codec<Type> CODEC = CodecUtil.fromEnumValue(Type.class, it -> it.type, Codec.INT);
                private final int type;
            }
        }

        @Data
        @AllArgsConstructor
        @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
        public static class Modal {
            public static final Codec<Modal> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("content").forGetter(Modal::content),
                Codec.STRING.optionalFieldOf("confirm_text", "").forGetter(Modal::confirm),
                Codec.STRING.optionalFieldOf("cancel_text", "").forGetter(Modal::cancel)


            ).apply(instance, Modal::new));

            private final String content;
            private String confirm = "";
            private String cancel = "";

            private Modal copy() {
                return new Modal(this.content, this.confirm, this.cancel);
            }
        }
    }
}
