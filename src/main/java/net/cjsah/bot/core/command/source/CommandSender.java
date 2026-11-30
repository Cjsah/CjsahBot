package net.cjsah.bot.core.command.source;

import net.cjsah.bot.core.data.MemberRole;

public interface CommandSender {
    boolean isGroup();
    String getUserId();
    MemberRole role();
}
