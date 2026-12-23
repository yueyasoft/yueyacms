package com.kaifa.cms.content.item;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 整批生成内容页时一次取出来的一批已发布内容（见 ContentService.publishedBatch），按编号从小到大。
 * 栏目里的上一篇、下一篇按编号算，这一批又是一段连续的已发布内容，所以相邻的两条就是彼此的上一篇、下一篇；
 * 头一条的上一篇、末一条的下一篇是另外查好放进来的。
 */
public class PublishedBatch {

    private final List<Content> contents;
    /** 内容编号 → 它在 contents 里排第几 */
    private final Map<Long, Integer> positions = new HashMap<>();
    /** 头一条的上一篇；没有是 null */
    private final Content before;
    /** 末一条的下一篇；没有是 null */
    private final Content after;

    PublishedBatch(List<Content> contents, Content before, Content after) {
        this.contents = contents;
        this.before = before;
        this.after = after;
        for (int i = 0; i < contents.size(); i++) {
            positions.put(contents.get(i).getId(), i);
        }
    }

    /** 这一批里的全部内容，编号从小到大 */
    public List<Content> getContents() {
        return contents;
    }

    /** 编号是 id 的那条；不在这一批里（取的时候已经不是已发布的了）返回 null */
    public Content find(long id) {
        Integer position = positions.get(id);
        return position == null ? null : contents.get(position);
    }

    /** 编号是 id 的那条的上一篇；没有返回 null。id 要在这一批里 */
    public Content previousOf(long id) {
        int position = positions.get(id);
        return position == 0 ? before : contents.get(position - 1);
    }

    /** 编号是 id 的那条的下一篇；没有返回 null。id 要在这一批里 */
    public Content nextOf(long id) {
        int position = positions.get(id);
        return position == contents.size() - 1 ? after : contents.get(position + 1);
    }
}
