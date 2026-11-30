package net.cjsah.bot.core.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.util.ExtraCodecs;

import java.time.OffsetDateTime;
import java.util.List;

public record Message(
    String id,
    UserInfo sender,
    String content,
    MessageType type,
    OffsetDateTime time,
    JsonElement scene,

    List<AtUser> mentions,
    List<Attachment> attachments,
    JsonElement ark,

    String groupId
) {
    public static final Codec<Message> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("id").forGetter(Message::id),
        UserInfo.CODEC.fieldOf("author").forGetter(Message::sender),
        Codec.STRING.fieldOf("content").forGetter(Message::content),
        MessageType.CODEC.fieldOf("message_type").forGetter(Message::type),
        ExtraCodecs.ISO8601_DATE.fieldOf("timestamp").forGetter(Message::time),
        ExtraCodecs.JSON.fieldOf("message_scene").forGetter(Message::scene),
        AtUser.CODEC.listOf().optionalFieldOf("mentions", List.of()).forGetter(Message::mentions),
        Attachment.CODEC.listOf().optionalFieldOf("attachments", List.of()).forGetter(Message::attachments),
        ExtraCodecs.JSON.optionalFieldOf("ark_data", JsonNull.INSTANCE).forGetter(Message::ark),
        Codec.STRING.optionalFieldOf("union_group_openid", "").forGetter(Message::groupId)
    ).apply(instance, Message::new));
}
