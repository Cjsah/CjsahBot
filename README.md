# Cjsah Official QQ Bot Framework

## 启动

使用 Java 25。在项目目录运行 `./gradlew build`（Windows：`./gradlew.bat build`），构建后的 `build/libs/` 包含主 JAR、`lib/` 运行时依赖和 `start.bat` / `start.sh`。部署时请保留此目录结构。Windows 运行 `start.bat`，Linux/macOS 运行 `sh start.sh`。脚本以所在目录为工作目录，首次启动会在此生成 `credential.json` 和 `config/bot/config.json`。

开发时也可在项目目录运行 `./gradlew runMain`（Windows：`./gradlew.bat runMain`），配置文件会生成在 `run/` 下。直接运行主类时，路径相对于当前工作目录。

```json
{
  "appId": "",
  "appSecret": "",
  "token": "",
  "expire": 0
}
```

填入 QQ 开放平台的 `appId` 和 `appSecret` 后重新运行。`token` 和 `expire` 由程序写入，`expire` 是 Unix 时间戳，单位为秒。Token 存在且剩余有效期超过 5 分钟时会复用。剩余 5 分钟或更少时，下次网关鉴权时会重新请求凭据。

`config/bot/config.json` 的 `intents` 用枚举名称和布尔值控制 QQ 网关事件订阅。首次生成的配置列出全部订阅项，只有 `GROUP_AND_C2C_EVENT` 默认开启。省略的订阅项使用各自的默认值。

```json
{
  "intents": {
    "GROUP_AND_C2C_EVENT": true,
    "GROUP_MEMBER_EVENT": false,
    "INTERACTION": false,
    "PUBLIC_GUILD_MESSAGES": false
  }
}
```

QQ 群开启「接收所有消息」后，普通群消息会以 `GROUP_MESSAGE_CREATE` 下发，沿用默认开启的 `GROUP_AND_C2C_EVENT`。群成员加入、退出和申请入群事件由 `GROUP_MEMBER_EVENT` 控制，入群申请还要求机器人是群管理员。参见 QQ 开放平台的[群消息（全量模式）](https://bot.q.qq.com/wiki/develop/api-v2/autogen/event/group_message_create.html)和[用户申请加群事件](https://bot.q.qq.com/wiki/develop/api-v2/autogen/event/group_join_request.html)。

框架在每次连接 QQ WebSocket 网关前，使用访问令牌调用 `GET /gateway` 获取通用 WSS 接入点，并连接响应中的 `url`。连接建立后等待 Hello，再在发送 Resume 或 Identify 前同步获取访问令牌。获取失败时，每隔 3 秒在当前连接上重试，直到获取成功或连接断开。框架使用 HTTP 获取访问令牌和网关接入点，也用于发送命令的文本回复。会话 ID 非空且事件序号非零时发送 Resume，否则发送 Identify。会话 ID 变化时，程序将新 ID 写入 `credential.json` 的 `session` 字段，并将 `sequence` 归零。收到 READY 时先完成会话切换，再在内存中记录该包携带的序号。WebSocket 关闭或程序退出时，只有当前会话 ID 与凭据中保存的会话一致，程序才会将更新后的事件序号写入凭据。首次登录收到 READY 或 RESUMED 后，程序按 Hello 给出的间隔主动发送心跳（`op=1`）。同一连接再次收到 Hello 时，程序关闭旧心跳并按新的间隔启动。收到网关发来的心跳时，程序立即回复 ACK（`op=11`）。主动心跳超时未收到 ACK 会触发重连，恢复会话失败时会重新鉴权。

## 插件

框架启动时最先加载内置的 `CorePlugin`，并保留插件 ID `core`。运行期间调用 `PluginManager.unload("core")` 会返回 `false`。关闭插件管理器时，框架按加载顺序倒序卸载插件，最后卸载 `CorePlugin`。

将插件 JAR 放入 `plugins/`。JAR 根目录的 `plugin.json` 声明入口类和元数据，插件加载时会在工作目录下创建 `config/<id>/`，插件可通过 `context.dataDirectory()` 获取该路径。

```json
{
  "id": "example",
  "version": "1.0.0",
  "name": "Example",
  "entrypoint": "example.ExamplePlugin",
  "authors": ["Example Author"],
  "libs": ["example-lib.jar"]
}
```

`libs` 是可选的 JAR 文件名列表。将示例中的依赖打包到插件 JAR 内的 `META-INF/libs/example-lib.jar`。框架将插件 JAR 和声明的依赖加入该插件自己的类加载器，依赖按列表顺序加入。需要一起使用的传递依赖也应打包到此目录并列入 `libs`。声明的 JAR 缺失或无法读取时，该插件加载失败。

入口类实现 V2 的 `Plugin` 接口并提供公开无参构造器。插件编译时依赖 V2 core，运行时由框架提供该依赖。入口对象上的 `@SubscribeEvent` 方法会自动注册，也可以在 `load` 中调用 `context.register` 或 `context.subscribe`。

```java
package example;

import net.cjsah.bot.core.event.SubscribeEvent;
import net.cjsah.bot.core.event.events.BotDispatchEvent;
import net.cjsah.bot.core.plugin.Plugin;
import net.cjsah.bot.core.plugin.PluginContext;

public final class ExamplePlugin implements Plugin {
    @Override
    public void load(PluginContext context) {
        context.subscribe("READY",
            event -> System.out.println(event.sequence()));
    }

    @SubscribeEvent
    void onGatewayEvent(BotDispatchEvent<?> event) {
        System.out.println(event.data().event());
    }
}
```

- `BotDispatchEvent<T>` 对应 QQ WebSocket 网关下发的事件。可以按 Java 类型或 QQ 事件名称订阅。通过 `connectionId()` 和 `sequence()` 获取连接 ID 和序号，网关未提供序号时为 `0`。`data()` 返回 `OpEvent.Data<T>`，其中 `event()` 返回事件类型，`data()` 返回解码后的载荷。缺少编解码器或解码失败时，载荷为 `null`。
- `FriendMessageEvent` 对应 QQ 好友消息，`GroupMessageEvent` 对应普通群消息和群 @ 机器人消息。两者都实现 `MessageEvent`，订阅 `MessageEvent.class` 就能收到两类消息。同一条分发只发布一个具体事件，消息数据通过 `event.message()` 获取。
- 好友和群消息的原始 `BotDispatchEvent` 仍可按 QQ 事件名称订阅，成功解码时载荷为 `Message`。群成员加入与退出、入群申请目前只分发事件类型，载荷为 `null`。
- `AtUser.CODEC` 用于解析单个 `mentions` 元素。`scope` 为 `all` 时，缺失的用户名、群成员 OpenID、群昵称和群角色保留为 `null`，编码时省略这些字段。
- 插件通过 `PluginContext` 订阅 WebSocket 事件。访问令牌由框架内部管理。
- 插件可发布自定义事件和注册定时任务。卸载时框架移除订阅、停止定时任务、注销命令并调用 `unload()`。
- `context.requestReconnect()` 和 `context.requestShutdown()` 分别触发可取消的手动重连和停止事件。连接故障会自动重连，JVM 退出会关闭连接并卸载插件。

如果在宿主代码中直接构造 `PluginManager`，构造参数依次为 `EventBus`、`BotGateway` 和停止请求回调。构造时会加载 `CorePlugin`，加载失败时会抛出异常。

### 按钮交互

`event.type()` 返回网关载荷外层的 `Interaction.Type`。`event.interaction().data()` 对应 `data.resolved`，可直接读取按钮、消息反馈和授权字段。`data.messageScene()` 直接返回 `message_scene.ext` 对应的字符串列表，缺失时返回空列表。缺失的字符串用空字符串表示。

在配置中启用 `INTERACTION`。收到 `INTERACTION_CREATE` 后，`CorePlugin` 会发布 `InteractionEvent`。监听器通过 `event.respond(code)` 提交结果，第一个提交的结果生效。事件分发结束后，`CorePlugin` 从 `event.response()` 读取结果并向 QQ 回调。没有监听器提交结果时使用 `InteractionCode.FAILURE`。

```java
import net.cjsah.bot.core.data.Interaction;
import net.cjsah.bot.core.data.InteractionCode;
import net.cjsah.bot.core.event.SubscribeEvent;
import net.cjsah.bot.core.event.events.InteractionEvent;

@SubscribeEvent
void onButton(InteractionEvent event) {
    if (event.type() == Interaction.Type.INLINE_KEYBOARD
        && "1234".equals(event.interaction().data().buttonData())) {
        event.respond(InteractionCode.SUCCESS);
    }
}
```

### QQ OpenAPI

插件可直接调用 `net.cjsah.bot.core.api.BotApiClient` 的同步方法。框架负责获取、缓存和刷新访问令牌。

| 功能 | 方法 |
| --- | --- |
| 单聊与群聊 | `sendFriendMessage`、`sendGroupMessage`、`sendFriendStreamMessage`、`recallFriendMessage`、`recallGroupMessage`、`getFriendInfo` |
| 群管理 | `getGroupInfo`、`getGroupBotState`、`getGroupMembers`、`getGroupMember`、`removeGroupMembers`，以及入群申请、黑名单和成员禁言接口 |
| 好友与群聊文件上传 | `uploadFriendMedia`、`uploadGroupMedia` |
| 互动与分享 | `interaction`、`generateShareLink` |
| 机器人与网关 | `getBotInfo`、`getWebsocketUrl` |

复杂请求使用 `net.cjsah.bot.core.data.req` 中的实体。群成员禁言使用 `GroupMemberMuteRequest.Member`。请求实体按[官方 OpenAPI 文档](https://bot.q.qq.com/wiki/develop/api-v2/autogen/index.html)编码请求字段。群管理和文件上传的结构化响应使用 `net.cjsah.bot.core.data.res` 中的实体。`getGroupMembers(groupId)`和 `getGroupJoinRequests(groupId)` 会自动逐页获取数据，返回完整列表。接口所需权限由 QQ 开放平台控制。

```java
import net.cjsah.bot.core.api.BotApiClient;
import net.cjsah.bot.core.data.req.MessageBuilder;

var reply = MessageBuilder.text("你好").reply(incomingMessageId);
var sent = BotApiClient.sendFriendMessage(userOpenId, reply);

var image = BotApiClient.uploadGroupMedia(groupOpenId, 1, "image.png", imageBytes, false);
BotApiClient.sendGroupMessage(groupOpenId, MessageBuilder.media(image.fileInfo()));
```

`MessageBuilder.copy()` 和 `ButtonBuilder.copy()` 返回深拷贝。可以用 `reply.copy().reply(anotherMessageId)` 复用消息内容并更换回复目标。键盘、按钮和按钮的可变配置可在副本中独立修改。

好友和群聊文件上传均支持传入 `File`，或者传入文件名和 `byte[]`。文件大小不超过 4 MiB 时直接上传，超过 4 MiB 时自动申请分片、逐片上传并确认，全部成功后提交合并。两种方式都返回 `MediaUploadResponse`。

群聊日志优先显示群名称。`net.cjsah.bot.core.cache.BotCache.getGroupInfo(groupOpenId)` 在首次查询时返回 `null` 并排队获取群信息，此时日志显示群 OpenID。缓存自成功获取起有效 10 分钟，过期后的首次查询会返回上次获取的信息，同时排队刷新。

### 消息命令

`CorePlugin` 将好友和群组中以 `/` 开头的文本交给命令分发器。插件通过 `context.commands()` 注册命令，使用 `literal(...)` 时，命令名无需带 `/`。同一顶级命令名由一个插件注册。

在好友私聊或群聊中发送 `/help`，机器人会回复当前可用命令的用法和已配置的描述。 群聊中也可以先 @ 当前机器人，再输入 `/help`。

发送 `/test`，机器人会回复「测试成功」。这个内置命令使用 `@SimpleCommand("/test")` 声明，并在插件加载时注册。

发送 `/jrrp` 查询自己的今日人品，也可以在群聊中发送 `/jrrp @某人` 查询一位群成员。分数为 0～100，同一个 OpenID 在北京时间同一天内的分数固定。

```java
var commands = context.commands();
commands.register(commands.literal("ping").executes(command -> {
    command.getSource().sendFeedback(MessageBuilder.text("pong"));
    return 1;
}));
```

发送 `/ping` 即可运行此命令。`sendFeedback(...)` 在好友或群聊中发送成功后会返回 `MessageResponse`，可通过 `response.id()` 获取消息 ID。在控制台中只输出日志并返回 `null`。

命令解析成功后，框架在回调执行前发布 `CommandExecutionEvent`。监听器可以通过 `event.context()` 读取命令上下文，也可以调用 `event.cancel()` 阻止执行。好友和群消息默认都使用 `UserRole.USER` 权限。
