package net.cjsah.bot.core.data.req;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.api.ApiRequestBody;
import net.cjsah.bot.core.util.CodecUtil;

import java.util.List;

public record GroupMembersRemoveRequest(List<String> memberIds) implements ApiRequestBody {
    public static final Codec<GroupMembersRemoveRequest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.listOf().fieldOf("member_openids").forGetter(GroupMembersRemoveRequest::memberIds)
    ).apply(instance, GroupMembersRemoveRequest::new));

    @Override
    public String payload() {
        return CodecUtil.encode(CODEC, this).orThrow();
    }
}
