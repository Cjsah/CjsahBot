package net.cjsah.bot.core.command.source;

import net.cjsah.bot.core.data.MemberRole;

public interface CommandSender {
    String getUserId();
    MemberRole role();
}
