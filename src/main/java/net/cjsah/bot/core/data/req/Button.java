package net.cjsah.bot.core.data.req;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import java.util.List;

public class Button {
    public static final Codec<Button> CODEC = MapCodec.unitCodec(Button::new);
    public static final Codec<List<List<Button>>> CODEC_KEYBOARD = CODEC
        .listOf().fieldOf("buttons").codec()
        .listOf().fieldOf("rows").codec();



}
