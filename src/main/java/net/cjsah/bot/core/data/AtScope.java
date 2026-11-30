package net.cjsah.bot.core.data;

import com.mojang.serialization.Codec;
import lombok.RequiredArgsConstructor;
import net.cjsah.bot.core.util.CodecUtil;

@RequiredArgsConstructor
public enum AtScope {
    SINGLE("single"),
    ALL("all"),
    ;

    public static final Codec<AtScope> CODEC = CodecUtil.fromEnumStr(AtScope.class, it -> it.scope);

    private final String scope;
}
