package com.kaifa.cms.common;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 把时间变成页面上显示的文字，全站统一用"年-月-日 时:分"。
 */
public final class TimeText {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private TimeText() {
    }

    /** 没有时间返回空字符串 */
    public static String format(LocalDateTime time) {
        return time == null ? "" : time.format(FORMAT);
    }
}
