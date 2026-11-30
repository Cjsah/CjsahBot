package net.cjsah.bot.core.command.source;

import lombok.Getter;
import net.cjsah.bot.core.data.req.MessageBuilder;

public abstract class CommandSource<T extends CommandSender> {
    @Getter
    protected final T sender;
//    private final UserRole role;

    protected CommandSource(T sender) {
        this.sender = sender;
    }

    public abstract void sendFeedback(MessageBuilder message);

//    public boolean hasPermission(UserRole required) {
//        return this.role.allows(required);
//    }

    public abstract boolean isGroup();

    public abstract boolean isConsole();

    public boolean isGroupAdmin() {
        return !this.isConsole() && this.sender.role().isAdmin();
    }

    public boolean isGroupOwner() {
        return !this.isConsole() && this.sender.role().isOwner();
    }
}
