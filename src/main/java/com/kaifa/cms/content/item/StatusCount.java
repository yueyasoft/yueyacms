package com.kaifa.cms.content.item;

/**
 * 一种状态的内容有多少条。按状态数内容时，数据库查出来的每一行就是一个它。
 */
public class StatusCount {

    private int status;
    private long total;

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }
}
