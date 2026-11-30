package net.cjsah.bot.core.data.res;

import java.util.List;

public interface Page<T> {
    List<T> list();

    /**
     * 返回下一页游标，空字符串表示已到末页。
     */
    String nextCursor();
}
