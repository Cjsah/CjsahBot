package net.cjsah.bot.core.command.context;

import net.cjsah.bot.core.command.tree.CommandNode;

public record ParsedCommandNode(CommandNode node, StringRange range) {

    @Override
    public String toString() {
        return this.node + "@" + this.range;
    }
}
