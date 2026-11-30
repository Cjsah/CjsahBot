package net.cjsah.bot.core.command.builder;

import lombok.Getter;
import net.cjsah.bot.core.command.tree.CommandNode;
import net.cjsah.bot.core.command.tree.LiteralCommandNode;
import org.jetbrains.annotations.Nullable;

@Getter
public class LiteralArgumentBuilder extends ArgumentBuilder<LiteralArgumentBuilder> {
    private final String literal;

    private LiteralArgumentBuilder(@Nullable final String pluginId, final String literal) {
        this.literal = literal;
        this.byPlugin(pluginId);
    }

    public static LiteralArgumentBuilder literal(String pluginId, final String name) {
        return new LiteralArgumentBuilder(pluginId, name);
    }

    @Override
    protected LiteralArgumentBuilder getThis() {
        return this;
    }

    @Override
    public LiteralCommandNode build() {
        final LiteralCommandNode result = new LiteralCommandNode(
            this.getLiteral(),
            this.getPluginIds(),
            this.getCommand(),
            this.getRequirement(),
            this.getDescription()
        );

        for (final CommandNode argument : this.getArguments()) {
            result.addChild(argument);
        }

        return result;
    }
}
