package com.kaifa.cms.content.query;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import com.kaifa.cms.content.item.ContentRef;

/**
 * 随机取内容用的编号表：几个栏目里符合条件的全部已发布内容，第 i 条是 categoryIds[i] 栏目的 contentIds[i] 号。
 * 整批生成时读进内存一次（见 QueryCache），每页在里面随机挑，挑好再一次取出内容。只读，几个线程同时用没有问题。
 */
final class IdPool {

    private final int[] categoryIds;
    private final long[] contentIds;

    IdPool(int[] categoryIds, long[] contentIds) {
        this.categoryIds = categoryIds;
        this.contentIds = contentIds;
    }

    /**
     * 随机挑 count 条，每条内容被挑中的机会一样，不挑要排除的那一条（excludeCategoryId 是 null 表示不排除）；
     * 不够 count 条就有多少给多少，顺序是随机的。
     * 一共的条数不到 count 的两倍时，把能挑的都排出来打乱取前面的；多的时候随机挑位置，挑到重复的、要排除的再挑
     */
    List<ContentRef> pick(int count, Integer excludeCategoryId, Long excludeContentId, Random random) {
        int total = contentIds.length;
        List<Integer> chosen;
        if (total <= count * 2) {
            chosen = new ArrayList<>();
            for (int i = 0; i < total; i++) {
                if (!excluded(i, excludeCategoryId, excludeContentId)) {
                    chosen.add(i);
                }
            }
            Collections.shuffle(chosen, random);
            if (chosen.size() > count) {
                chosen = chosen.subList(0, count);
            }
        } else {
            // 能挑的至少有 count 条（最多排除一条），一定挑得满
            Set<Integer> picked = new LinkedHashSet<>();
            while (picked.size() < count) {
                int i = random.nextInt(total);
                if (!excluded(i, excludeCategoryId, excludeContentId)) {
                    picked.add(i);
                }
            }
            chosen = new ArrayList<>(picked);
        }
        List<ContentRef> refs = new ArrayList<>(chosen.size());
        for (int i : chosen) {
            ContentRef ref = new ContentRef();
            ref.setCategoryId(categoryIds[i]);
            ref.setContentId(contentIds[i]);
            refs.add(ref);
        }
        return refs;
    }

    private boolean excluded(int i, Integer excludeCategoryId, Long excludeContentId) {
        return excludeCategoryId != null && categoryIds[i] == excludeCategoryId
                && contentIds[i] == excludeContentId;
    }
}
