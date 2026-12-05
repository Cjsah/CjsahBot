package net.cjsah.bot.core.plugin;

import com.google.gson.JsonNull;
import lombok.extern.slf4j.Slf4j;
import net.cjsah.bot.core.api.BotApiClient;
import net.cjsah.bot.core.cache.BotCache;
import net.cjsah.bot.core.command.CommandDispatcher;
import net.cjsah.bot.core.command.Commands;
import net.cjsah.bot.core.command.argument.more.AtArgument;
import net.cjsah.bot.core.command.source.CommandSource;
import net.cjsah.bot.core.command.source.FriendCommandSource;
import net.cjsah.bot.core.command.source.GroupCommandSource;
import net.cjsah.bot.core.data.AtScope;
import net.cjsah.bot.core.data.AtUser;
import net.cjsah.bot.core.data.Interaction;
import net.cjsah.bot.core.data.Message;
import net.cjsah.bot.core.data.req.MessageBuilder;
import net.cjsah.bot.core.event.events.BotDispatchEvent;
import net.cjsah.bot.core.event.events.FriendMessageEvent;
import net.cjsah.bot.core.event.events.GroupMessageEvent;
import net.cjsah.bot.core.event.events.InteractionEvent;
import net.cjsah.bot.core.event.events.MessageEvent;
import net.cjsah.bot.core.exception.CommandException;
import net.cjsah.bot.core.qq.OpEvent;

import java.util.List;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
public final class CorePlugin implements Plugin {
    public static final String ID = "core";
    static final PluginMetadata METADATA = new PluginMetadata(ID, "builtin", "CorePlugin", "框架内置插件",
        List.of(), CorePlugin.class.getName(), List.of(), JsonNull.INSTANCE);

    private static final Pattern LINE_BREAK = Pattern.compile("\\R");

    private final CommandDispatcher commands;

    CorePlugin(CommandDispatcher commands) {
        this.commands = commands;
    }

    @Override
    public void load(PluginContext context) {
        var registry = context.commands();
        registry.register(registry.literal("help")
            .description("查看可用命令")
            .executes(command -> this.sendHelp(command.getSource())));
        context.subscribe(BotDispatchEvent.class, event -> this.publishMessage(context, event));
        context.subscribe(OpEvent.INTERACTION_CREATE.eventId(), event -> this.handleInteraction(context, event));
        context.subscribe(MessageEvent.class, this::handleMessage);
    }

    private int sendHelp(CommandSource<?> source) throws CommandException {
        StringJoiner feedback = new StringJoiner("\n- ", "## 可用命令\n- ", "");
        feedback.setEmptyValue("当前没有可用命令");
        synchronized (this.commands) {
            for (var entry : Commands.getHelp(this.commands, null, source)) {
                String usage = entry.getKey();
                String description = entry.getValue();
                feedback.add(description == null || description.isBlank() ? usage : usage + " - " + description);
            }
        }
        source.sendFeedback(MessageBuilder.markdown(feedback.toString()));
        return 1;
    }

    private void publishMessage(PluginContext context, BotDispatchEvent<?> event) {
        if (!(event.data().data() instanceof Message message)) {
            return;
        }
        switch (event.data().event()) {
            case C2C_MESSAGE_CREATE -> context.publish(new FriendMessageEvent(event.connectionId(), event.sequence(), message));
            case GROUP_MESSAGE_CREATE, GROUP_AT_MESSAGE_CREATE ->
                context.publish(new GroupMessageEvent(event.connectionId(), event.sequence(), message));
            default -> {
            }
        }
    }

    private void handleInteraction(PluginContext context, BotDispatchEvent<?> event) {
        if (event.data().data() instanceof Interaction interaction) {
            var interactionEvent = new InteractionEvent(event.connectionId(), event.sequence(), interaction);
            context.publish(interactionEvent);
            if (interactionEvent.type().isCallback()) {
                BotApiClient.interaction(interaction.id(), interactionEvent.response());
            }
        }
    }

    private static void logMessage(MessageEvent event) {
        Message message = event.message();
        var sender = message.sender();
        String name = sender.getShowName();
        if (name.isBlank()) {
            name = sender.name();
        }
        String displayName = singleLine(name);
        String content = singleLine(formatMessageContent(message));
        if (event instanceof GroupMessageEvent group) {
            String openid = group.groupId();
            var info = BotCache.getGroupInfo(openid);
            String groupName = info == null ? openid : info.name();
            log.info("[群聊] [{}] [{}]: {}", singleLine(groupName), displayName, content);
        } else {
            log.info("[私聊] [{}]: {}", displayName, content);
        }
    }

    private static String formatMessageContent(Message message) {
        String content = message.content();
        if (message.mentions().isEmpty()) {
            return content;
        }
        return AtArgument.MENTION.matcher(content).replaceAll(match -> {
            String targetId = match.group(1);
            if ("all".equalsIgnoreCase(targetId)) {
                return match.group();
            }
            return message.mentions().stream()
                .filter(mention -> mention.scope() == AtScope.SINGLE && targetId.equals(mention.id()))
                .map(AtUser::getShowName)
                .filter(name -> !name.isBlank())
                .findFirst()
                .map(name -> Matcher.quoteReplacement("<@" + name + ">"))
                .orElseGet(match::group);
        });
    }

    private static String singleLine(String value) {
        return LINE_BREAK.matcher(value).replaceAll("↵");
    }

    private void handleMessage(MessageEvent event) {
        logMessage(event);
        Message message = event.message();
        if (message.sender().bot()) {
            return;
        }
        String content = message.content().strip();
        if (event instanceof GroupMessageEvent) {
            content = stripLeadingBotMention(message, content);
        }
        if (!content.startsWith("/")) {
            return;
        }
        String input = content.substring(1).stripLeading();
        if (input.isEmpty()) {
            return;
        }
        CommandSource<?> source = switch (event) {
            case FriendMessageEvent friend -> new FriendCommandSource(friend);
            case GroupMessageEvent group -> new GroupCommandSource(group);
        };
        try {
            this.commands.execute(input, source);
        } catch (CommandException failure) {
            Commands.log.debug("消息命令解析或执行失败，原因={}", failure.getMessage());
        }
    }

    private static String stripLeadingBotMention(Message message, String content) {
        var prefix = AtArgument.MENTION.matcher(content);
        if (!prefix.lookingAt()) {
            return content;
        }
        String targetId = prefix.group(1);
        boolean mentionsBot = message.mentions().stream()
            .anyMatch(mention -> mention.you() && mention.scope() == AtScope.SINGLE && targetId.equals(mention.id()));
        return mentionsBot ? content.substring(prefix.end()).stripLeading() : content;
    }
}
