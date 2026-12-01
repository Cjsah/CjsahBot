package net.cjsah.bot.core.qq;

import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import lombok.extern.slf4j.Slf4j;
import net.cjsah.bot.core.data.Interaction;
import net.cjsah.bot.core.data.Message;
import net.cjsah.bot.core.data.dispatch.ReadyPacket;
import net.cjsah.bot.core.util.CodecUtil;
import net.cjsah.bot.core.util.ExtraCodecs;
import org.jspecify.annotations.Nullable;

/** QQ 网关分发事件的类型，对应消息中的 {@code t} 字段。 */
@Slf4j
public enum OpEvent {
    /** 消息未指定分发事件类型。 */
    NONE,
    /** 网关鉴权成功并建立新会话，载荷包含新会话 ID。 */
    READY(ReadyPacket.CODEC),
    /** 网关已恢复之前的会话，并补发完遗漏的事件。 */
    RESUMED,

    /** 机器人加入一个 QQ 频道。 */
    GUILD_CREATE,
    /** QQ 频道的资料发生变更。 */
    GUILD_UPDATE,
    /** 机器人离开 QQ 频道。 */
    GUILD_DELETE,
    /** QQ 频道中新建子频道。 */
    CHANNEL_CREATE,
    /** 子频道的资料发生变更。 */
    CHANNEL_UPDATE,
    /** 子频道被删除。 */
    CHANNEL_DELETE,
    /** QQ 频道中新建身份组。 */
    GUILD_ROLE_CREATE,
    /** QQ 频道的身份组发生变更。 */
    GUILD_ROLE_UPDATE,
    /** QQ 频道的身份组被删除。 */
    GUILD_ROLE_DELETE,
    /** 子频道的置顶消息列表发生变更。 */
    CHANNEL_PINS_UPDATE,
    /** 用户加入 QQ 频道。 */
    GUILD_MEMBER_ADD,
    /** QQ 频道成员的资料发生变更。 */
    GUILD_MEMBER_UPDATE,
    /** 用户离开 QQ 频道或被移出频道。 */
    GUILD_MEMBER_REMOVE,

    /** QQ 频道子频道收到一条新消息。 */
    MESSAGE_CREATE,
    /** QQ 频道子频道中的消息被删除。 */
    MESSAGE_DELETE,
    /** 用户给 QQ 频道消息添加表情表态。 */
    MESSAGE_REACTION_ADD,
    /** 用户移除 QQ 频道消息上的表情表态。 */
    MESSAGE_REACTION_REMOVE,
    /** 机器人收到一条 QQ 频道私信。 */
    DIRECT_MESSAGE_CREATE,
    /** 一条 QQ 频道私信被删除。 */
    DIRECT_MESSAGE_DELETE,
    /** 机器人在 QQ 频道子频道中收到一条提及它的消息。 */
    AT_MESSAGE_CREATE,
    /** 公域订阅范围内的 QQ 频道消息被删除。 */
    PUBLIC_MESSAGE_DELETE,
    /** 提交审核的消息通过审核。 */
    MESSAGE_AUDIT_PASS,
    /** 提交审核的消息未通过审核。 */
    MESSAGE_AUDIT_REJECT,

    /** 机器人在 QQ 群中收到一条提及它的消息。 */
    GROUP_AT_MESSAGE_CREATE(Message.CODEC),
    /** 机器人开启接收所有消息后，QQ 群中收到一条消息。 */
    GROUP_MESSAGE_CREATE(Message.CODEC),
    /** 机器人被添加到 QQ 群。 */
    GROUP_ADD_ROBOT,
    /** 机器人被移出 QQ 群。 */
    GROUP_DEL_ROBOT,
    /** QQ 群管理员关闭机器人的主动消息通知。 */
    GROUP_MSG_REJECT,
    /** QQ 群管理员开启机器人的主动消息通知。 */
    GROUP_MSG_RECEIVE,
    /** 用户加入 QQ 群。 */
    GROUP_MEMBER_ADD,
    /** 用户退出 QQ 群或被移出群聊。 */
    GROUP_MEMBER_REMOVE,
    /** 用户申请加入 QQ 群，机器人为群管理员时可接收。 */
    GROUP_JOIN_REQUEST,

    /** 机器人收到用户发来的 QQ 单聊消息。 */
    C2C_MESSAGE_CREATE(Message.CODEC),
    /** 用户添加并开始使用 QQ 单聊机器人。 */
    FRIEND_ADD,
    /** 用户删除 QQ 单聊机器人。 */
    FRIEND_DEL,
    /** 用户在机器人资料卡中关闭单聊主动消息推送。 */
    C2C_MSG_REJECT,
    /** 用户在机器人资料卡中开启单聊主动消息推送。 */
    C2C_MSG_RECEIVE,
    /** 用户的订阅消息状态发生变更。 */
    SUBSCRIBE_MESSAGE_STATUS,
    /** 用户进入聊天会话界面。 */
    ENTER_AIO,
    /** 用户触发机器人交互，例如点击消息按钮。 */
    INTERACTION_CREATE(Interaction.CODEC),

    /** 论坛子频道中发布新主题。 */
    FORUM_THREAD_CREATE,
    /** 论坛子频道的主题被编辑。 */
    FORUM_THREAD_UPDATE,
    /** 论坛子频道的主题被删除。 */
    FORUM_THREAD_DELETE,
    /** 论坛主题下发布新帖子。 */
    FORUM_POST_CREATE,
    /** 论坛主题下的帖子被删除。 */
    FORUM_POST_DELETE,
    /** 论坛帖子收到新回复。 */
    FORUM_REPLY_CREATE,
    /** 论坛帖子下的回复被删除。 */
    FORUM_REPLY_DELETE,
    /** 网关通知论坛内容的发表审核结果。 */
    FORUM_PUBLISH_AUDIT_RESULT,
    /** 公开论坛中发布新主题。 */
    OPEN_FORUM_THREAD_CREATE,
    /** 公开论坛的主题被编辑。 */
    OPEN_FORUM_THREAD_UPDATE,
    /** 公开论坛的主题被删除。 */
    OPEN_FORUM_THREAD_DELETE,
    /** 公开论坛主题下发布新帖子。 */
    OPEN_FORUM_POST_CREATE,
    /** 公开论坛主题下的帖子被删除。 */
    OPEN_FORUM_POST_DELETE,
    /** 公开论坛的帖子收到新回复。 */
    OPEN_FORUM_REPLY_CREATE,
    /** 公开论坛帖子下的回复被删除。 */
    OPEN_FORUM_REPLY_DELETE,

    /** QQ 频道中的音频开始播放。 */
    AUDIO_START,
    /** QQ 频道中的音频播放结束。 */
    AUDIO_FINISH,
    /** 机器人在语音子频道上麦。 */
    AUDIO_ON_MIC,
    /** 机器人在语音子频道下麦。 */
    AUDIO_OFF_MIC,
    /** 成员进入音视频或直播子频道。 */
    AUDIO_OR_LIVE_CHANNEL_ENTER,
    /** 成员离开音视频或直播子频道。 */
    AUDIO_OR_LIVE_CHANNEL_EXIT,
    /** 成员进入音视频或直播子频道，对应频道专题文档中的事件名。 */
    AUDIO_OR_LIVE_CHANNEL_MEMBER_ENTER(ExtraCodecs.JSON_OBJECT),
    /** 成员离开音视频或直播子频道，对应频道专题文档中的事件名。 */
    AUDIO_OR_LIVE_CHANNEL_MEMBER_EXIT(ExtraCodecs.JSON_OBJECT);

    public static final Codec<OpEvent> CODEC = CodecUtil.fromEnumValue(OpEvent.class, OpEvent::eventId, Codec.STRING);

    private final @Nullable Codec<?> dataCodec;

    OpEvent() {
        this(null);
    }

    OpEvent(@Nullable Codec<?> dataCodec) {
        this.dataCodec = dataCodec;
    }

    public String eventId() {
        return this == NONE ? "" : this.name();
    }

    @Nullable Codec<?> dataCodec() {
        return this.dataCodec;
    }

    /**
     * 分发事件及其解码后的载荷。
     *
     * @param event 网关事件类型
     * @param data 解码后的载荷，无法解码时为 {@code null}
     * @param <T> 事件载荷的类型
     */
    public record Data<T>(OpEvent event, @Nullable T data) {
        /**
         * 使用事件类型配置的编解码器解析载荷。
         *
         * @param event 网关事件类型
         * @param json 事件的原始 JSON 载荷
         * @param <T> 与事件编解码器匹配的载荷类型
         * @return 保留事件类型的结果，编解码器缺失或解码失败时载荷为 {@code null}
         */
        @SuppressWarnings("unchecked")
        public static <T> Data<T> of(OpEvent event, JsonElement json) {
            if (event.dataCodec == null) {
                return new Data<>(event, null);
            }
            try {
                Either<T, String> decode = CodecUtil.decode((Codec<T>) event.dataCodec, json);
                decode.ifRight(error -> log.warn("QQ 网关事件 {} 载荷解码失败，原因={}",
                    event.eventId(), error.replaceFirst("(?s)(?: in |: ).*$", "（已省略原始数据）")));
                return new Data<>(event, decode.left().orElse(null));
            } catch (RuntimeException failure) {
                log.warn("QQ 网关事件 {} 载荷解码失败", event.eventId(), failure);
                return new Data<>(event, null);
            }
        }
    }
}
