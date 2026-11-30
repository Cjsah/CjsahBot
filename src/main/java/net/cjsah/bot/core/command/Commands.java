package net.cjsah.bot.core.command;

import cn.hutool.core.lang.Pair;
import lombok.AccessLevel;
import lombok.extern.slf4j.Slf4j;
import net.cjsah.bot.core.command.context.ParsedCommandNode;
import net.cjsah.bot.core.command.source.CommandSource;
import net.cjsah.bot.core.command.tree.CommandNode;
import net.cjsah.bot.core.exception.BuiltinExceptions;
import net.cjsah.bot.core.exception.CommandException;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

@Slf4j(topic = "CommandManager", access = AccessLevel.PUBLIC)
public class Commands {
    public static List<Pair<String, String>> getHelp(CommandDispatcher dispatcher, @Nullable String command, CommandSource<?> source) throws CommandException {
        CommandNode node = parseCommandNode(dispatcher, command, source);
        String prefix = node == dispatcher.getRoot() ? "" : command + " ";

        Map<CommandNode, String> usages = dispatcher.getSmartUsage(node, source);

        return usages.entrySet().stream()
            .map(it -> Pair.of("/" + prefix + it.getValue(), it.getKey().getDescription()))
            .toList();
    }

    private static CommandNode parseCommandNode(CommandDispatcher dispatcher, @Nullable String command, CommandSource<?> source) throws CommandException {
        if (command == null || command.isEmpty()) return dispatcher.getRoot();

        ParseResults results = dispatcher.parse(command, source);
        List<ParsedCommandNode> nodes = results.context().getNodes();

        if (nodes.isEmpty()) {
            throw BuiltinExceptions.DISPATCHER_UNKNOWN_COMMAND.create();
        }

        return nodes.getLast().node();
    }


    public static <S> Predicate<S> passRequirement() {
        return _ -> true;
    }

}
