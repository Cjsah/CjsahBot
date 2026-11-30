package net.cjsah.bot.core.data.req;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.api.ApiRequestBody;
import net.cjsah.bot.core.data.res.MuteMember;
import net.cjsah.bot.core.util.CodecUtil;

import java.util.List;

public record GroupMemberMuteRequest(List<MuteMember> members) implements ApiRequestBody {
    public static final Codec<GroupMemberMuteRequest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        MuteMember.CODEC.listOf().optionalFieldOf("members", List.of()).forGetter(GroupMemberMuteRequest::members)
    ).apply(instance, GroupMemberMuteRequest::new));

    @Override
    public String payload() {
        return CodecUtil.encode(CODEC, this).orThrow();
    }
}
