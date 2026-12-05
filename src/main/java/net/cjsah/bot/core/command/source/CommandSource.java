package net.cjsah.bot.core.command.source;

import lombok.Getter;
import net.cjsah.bot.core.data.req.MessageBuilder;
import net.cjsah.bot.core.data.res.MessageResponse;
import org.jspecify.annotations.Nullable;

public abstract class CommandSource<T extends CommandSender> {
    @Getter
    protected final T sender;
//    private final UserRole role;

    protected CommandSource(T sender) {
        this.sender = sender;
    }

    /** 发送命令反馈并返回 QQ 消息响应。控制台仅输出日志并返回 {@code null}。 */
    public abstract @Nullable MessageResponse sendFeedback(MessageBuilder message);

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
