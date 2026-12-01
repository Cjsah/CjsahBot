package net.cjsah.bot.core.qq;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/**
 * QQ WebSocket 网关在 Identify 时使用的事件订阅位。
 * 多个订阅位可通过按位或运算 {@code |} 合并。实际可订阅的事件取决于机器人的权限。
 *
 * @see <a href="https://bot.q.qq.com/wiki/develop/api-v2/dev-prepare/interface-framework/event-emit.html">QQ 开放平台事件订阅文档</a>
 * @see <a href="https://github.com/tencent-connect/botpy/blob/master/botpy/flags.py">官方 Python SDK 的订阅位</a>
 * @see <a href="https://github.com/tencent-connect/botgo/blob/master/dto/websocket_intent.go">官方 Go SDK 的订阅位</a>
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum Intents {
    /**
     * 频道及子频道的生命周期事件。
     * 对应 {@code GUILD_CREATE}、{@code GUILD_UPDATE}、{@code GUILD_DELETE}、
     * {@code CHANNEL_CREATE}、{@code CHANNEL_UPDATE} 和 {@code CHANNEL_DELETE}。
     * Go SDK 的常量注释还列出 {@code GUILD_ROLE_CREATE}、{@code GUILD_ROLE_UPDATE}、
     * {@code GUILD_ROLE_DELETE} 和 {@code CHANNEL_PINS_UPDATE}。
     */
    GUILDS(1 << 0),

    /**
     * 频道成员加入、资料变更及离开事件。
     * 对应 {@code GUILD_MEMBER_ADD}、{@code GUILD_MEMBER_UPDATE} 和 {@code GUILD_MEMBER_REMOVE}。
     */
    GUILD_MEMBERS(1 << 1),

    /** Go SDK 声明的频道封禁订阅位。公开文档未列出对应的事件。 */
    GUILD_BANS(1 << 2),

    /** Go SDK 声明的频道表情订阅位。公开文档未列出对应的事件。 */
    GUILD_EMOJIS(1 << 3),

    /** Go SDK 声明的频道集成订阅位。公开文档未列出对应的事件。 */
    GUILD_INTEGRATIONS(1 << 4),

    /** Go SDK 声明的频道 Webhook 变更订阅位。公开文档未列出对应的事件。 */
    GUILD_WEBHOOKS(1 << 5),

    /** Go SDK 声明的频道邀请订阅位。公开文档未列出对应的事件。 */
    GUILD_INVITES(1 << 6),

    /** Go SDK 声明的频道语音状态订阅位。公开文档未列出对应的事件。 */
    GUILD_VOICE_STATES(1 << 7),

    /** Go SDK 声明的频道成员在线状态订阅位。公开文档未列出对应的事件。 */
    GUILD_PRESENCES(1 << 8),

    /**
     * 频道内全部消息的发送与撤回事件。仅私域机器人可订阅。
     * 对应 {@code MESSAGE_CREATE} 和 {@code MESSAGE_DELETE}。
     */
    GUILD_MESSAGES(1 << 9),

    /**
     * 频道消息的表情表态添加与移除事件。
     * 对应 {@code MESSAGE_REACTION_ADD} 和 {@code MESSAGE_REACTION_REMOVE}。
     */
    GUILD_MESSAGE_REACTIONS(1 << 10),

    /** Go SDK 声明的频道消息输入状态订阅位。公开文档未列出对应的事件。 */
    GUILD_MESSAGE_TYPING(1 << 11),

    /**
     * 用户向机器人发送或撤回频道私信的事件。
     * 对应 {@code DIRECT_MESSAGE_CREATE} 和 {@code DIRECT_MESSAGE_DELETE}。
     */
    DIRECT_MESSAGE(1 << 12, true),

    /** Go SDK 声明的频道私信表态订阅位。公开文档未列出对应的事件。 */
    DIRECT_MESSAGE_REACTIONS(1 << 13),

    /** Go SDK 声明的频道私信输入状态订阅位。公开文档未列出对应的事件。 */
    DIRECT_MESSAGE_TYPING(1 << 14),

    /**
     * 公开论坛的主题、帖子和回复变更事件。
     * 对应 {@code OPEN_FORUM_THREAD_CREATE}、{@code OPEN_FORUM_THREAD_UPDATE}、
     * {@code OPEN_FORUM_THREAD_DELETE}、{@code OPEN_FORUM_POST_CREATE}、
     * {@code OPEN_FORUM_POST_DELETE}、{@code OPEN_FORUM_REPLY_CREATE} 和 {@code OPEN_FORUM_REPLY_DELETE}。
     */
    OPEN_FORUM_EVENT(1 << 18),

    /**
     * 成员进入或离开音视频子频道、直播子频道的事件。
     * 频道专题文档列出的事件名为 {@code AUDIO_OR_LIVE_CHANNEL_MEMBER_ENTER} 和
     * {@code AUDIO_OR_LIVE_CHANNEL_MEMBER_EXIT}。
     */
    AUDIO_OR_LIVE_CHANNEL_MEMBER(1 << 19),

    /** Go SDK 声明的进入会话事件 {@code ENTER_AIO}。 */
    ENTER_AIO(1 << 23),

    /** QQ 群成员事件，对应 {@code GROUP_MEMBER_ADD}、{@code GROUP_MEMBER_REMOVE} 和 {@code GROUP_JOIN_REQUEST}。 */
    GROUP_MEMBER_EVENT(1 << 24),

    /**
     * QQ 群和单聊事件。接收全量群消息还需要在平台开启「接收所有消息」。
     * <ul>
     *     <li>群聊：{@code GROUP_AT_MESSAGE_CREATE}、{@code GROUP_MESSAGE_CREATE}、{@code GROUP_ADD_ROBOT}、
     *         {@code GROUP_DEL_ROBOT}、{@code GROUP_MSG_REJECT} 和 {@code GROUP_MSG_RECEIVE}。</li>
     *     <li>单聊：{@code C2C_MESSAGE_CREATE}、{@code FRIEND_ADD}、{@code FRIEND_DEL}、
     *         {@code C2C_MSG_REJECT} 和 {@code C2C_MSG_RECEIVE}。</li>
     * </ul>
     * Go SDK 还将 {@code SUBSCRIBE_MESSAGE_STATUS} 映射至此订阅位。
     */
    GROUP_AND_C2C_EVENT(1 << 25, true),

    /** 机器人交互事件，例如消息按钮点击。对应 {@code INTERACTION_CREATE}。 */
    INTERACTION(1 << 26, true),

    /** 消息审核结果事件，对应 {@code MESSAGE_AUDIT_PASS} 和 {@code MESSAGE_AUDIT_REJECT}。 */
    MESSAGE_AUDIT(1 << 27),

    /**
     * 论坛的主题、帖子、回复变更和发表审核结果。仅私域机器人可订阅。
     * 对应 {@code FORUM_THREAD_CREATE}、{@code FORUM_THREAD_UPDATE}、{@code FORUM_THREAD_DELETE}、
     * {@code FORUM_POST_CREATE}、{@code FORUM_POST_DELETE}、{@code FORUM_REPLY_CREATE}、
     * {@code FORUM_REPLY_DELETE} 和 {@code FORUM_PUBLISH_AUDIT_RESULT}。
     */
    FORUMS_EVENT(1 << 28),

    /**
     * 音频播放开始、结束及上下麦事件。
     * 对应 {@code AUDIO_START}、{@code AUDIO_FINISH}、{@code AUDIO_ON_MIC} 和 {@code AUDIO_OFF_MIC}。
     */
    AUDIO_ACTION(1 << 29),

    /** 公域频道的机器人提及与消息删除事件，对应 {@code AT_MESSAGE_CREATE} 和 {@code PUBLIC_MESSAGE_DELETE}。 */
    PUBLIC_GUILD_MESSAGES(1 << 30);

    /**
     * 返回该订阅项的网关位掩码。
     *
     * @return 可通过按位或与其他订阅项组合的整数
     */
    private final int mask;

    /**
     * 配置文件中的默认值。
     */
    private final boolean defaultState;

    Intents(int mask) {
        this.mask = mask;
        this.defaultState = false;
    }
}
