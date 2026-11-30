package net.cjsah.bot.core.data;

import com.mojang.serialization.Codec;
import lombok.RequiredArgsConstructor;
import net.cjsah.bot.core.util.CodecUtil;

@RequiredArgsConstructor
public enum ReceiveSetting {
    ALL("all"),
    MENTION("only_mention"),
    MENTION_CONTEXT("mention_and_context"),
    ;

    public static final Codec<ReceiveSetting> CODEC = CodecUtil.fromEnumStr(ReceiveSetting.class, it -> it.type);

    private final String type;
}
