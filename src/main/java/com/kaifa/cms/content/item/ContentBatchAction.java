package com.kaifa.cms.content.item;

import java.util.Arrays;
import java.util.List;

import com.kaifa.cms.content.category.Category;

/**
 * 后台内容列表上能对勾选的多条内容一起做的操作。
 * 要增减批量操作只改这里，页面上的按钮是照这里列出来的。
 * review 是做操作的人所在的角色要不要审核：要审核的人点"发布"是提交审核，"通过""退回"不给他用。
 * 看回收站时只有"恢复""彻底删除"，平时没有这两个。移动到别的栏目要选目标栏目，不在这里，见 ContentController。
 */
public enum ContentBatchAction {

    PUBLISH("publish", "发布") {
        @Override
        public void apply(ContentService service, Category category, long id, boolean review) {
            service.publish(category, id, review);
        }

        @Override
        public String labelFor(boolean review) {
            return review ? "提交审核" : getLabel();
        }
    },
    APPROVE("approve", "通过") {
        @Override
        public void apply(ContentService service, Category category, long id, boolean review) {
            service.approve(category, id);
        }

        @Override
        public boolean isReviewerOnly() {
            return true;
        }
    },
    REJECT("reject", "退回") {
        @Override
        public void apply(ContentService service, Category category, long id, boolean review) {
            service.reject(category, id);
        }

        @Override
        public boolean isReviewerOnly() {
            return true;
        }
    },
    OFFLINE("offline", "下线") {
        @Override
        public void apply(ContentService service, Category category, long id, boolean review) {
            service.offline(category, id);
        }
    },
    TOP("top", "置顶") {
        @Override
        public void apply(ContentService service, Category category, long id, boolean review) {
            service.setMark(category, id, ContentMark.TOP, true);
        }
    },
    UNTOP("untop", "取消置顶") {
        @Override
        public void apply(ContentService service, Category category, long id, boolean review) {
            service.setMark(category, id, ContentMark.TOP, false);
        }
    },
    RECOMMEND("recommend", "设为推荐") {
        @Override
        public void apply(ContentService service, Category category, long id, boolean review) {
            service.setMark(category, id, ContentMark.RECOMMEND, true);
        }
    },
    UNRECOMMEND("unrecommend", "取消推荐") {
        @Override
        public void apply(ContentService service, Category category, long id, boolean review) {
            service.setMark(category, id, ContentMark.RECOMMEND, false);
        }
    },
    HEADLINE("headline", "设为头条") {
        @Override
        public void apply(ContentService service, Category category, long id, boolean review) {
            service.setMark(category, id, ContentMark.HEADLINE, true);
        }
    },
    UNHEADLINE("unheadline", "取消头条") {
        @Override
        public void apply(ContentService service, Category category, long id, boolean review) {
            service.setMark(category, id, ContentMark.HEADLINE, false);
        }
    },
    DELETE("delete", "删除") {
        @Override
        public void apply(ContentService service, Category category, long id, boolean review) {
            service.delete(category, id);
        }

        @Override
        public String getConfirmText() {
            return "确定把勾选的 {count} 条内容放进回收站吗？在状态里选「在回收站」可以找回来";
        }
    },
    RESTORE("restore", "恢复") {
        @Override
        public void apply(ContentService service, Category category, long id, boolean review) {
            service.restore(category, id, review);
        }

        @Override
        public boolean isRecycleBinOnly() {
            return true;
        }
    },
    PURGE("purge", "彻底删除") {
        @Override
        public void apply(ContentService service, Category category, long id, boolean review) {
            service.purge(category, id);
        }

        @Override
        public boolean isRecycleBinOnly() {
            return true;
        }

        @Override
        public String getConfirmText() {
            return "确定彻底删除勾选的 {count} 条内容吗？彻底删除后不能恢复";
        }
    };

    /** 表单里用的代号 */
    private final String code;
    /** 按钮上的字，也是写进操作日志和提示里的说法 */
    private final String label;

    ContentBatchAction(String code, String label) {
        this.code = code;
        this.label = label;
    }

    /** 对一条内容做这个操作，做不了时抛出 BusinessException */
    public abstract void apply(ContentService service, Category category, long id, boolean review);

    /** 按钮上的字。要审核的人看到的"发布"是"提交审核" */
    public String labelFor(boolean review) {
        return label;
    }

    /** 是不是审核用的操作（通过、退回）：只有不用审核的人能用 */
    public boolean isReviewerOnly() {
        return false;
    }

    /** 是不是回收站里用的操作（恢复、彻底删除）：只在看回收站时有 */
    public boolean isRecycleBinOnly() {
        return false;
    }

    /** 点了以后要先问的话，{count} 换成勾了几条；不用问的返回 null */
    public String getConfirmText() {
        return null;
    }

    /** 这个人现在能用的批量操作：要审核的人没有"通过""退回"；看回收站时只有"恢复""彻底删除" */
    public static List<ContentBatchAction> available(boolean review, boolean recycleBin) {
        return Arrays.stream(values())
                .filter(action -> !review || !action.isReviewerOnly())
                .filter(action -> action.isRecycleBinOnly() == recycleBin)
                .toList();
    }

    /** 按代号找操作，没有这个代号返回 null */
    public static ContentBatchAction of(String code) {
        for (ContentBatchAction action : values()) {
            if (action.code.equals(code)) {
                return action;
            }
        }
        return null;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    /** 是不是删除：页面上删除按钮用醒目的颜色 */
    public boolean isDanger() {
        return this == DELETE || this == PURGE;
    }
}
