package com.kaifa.cms.categorypack;

import java.util.List;

/**
 * 导入栏目包之前给人看的清单：包里每个栏目、每个文件到了这个站点会怎么处理。
 * 页面上照这个列表显示，有冲突的让人勾选要不要覆盖。
 */
public record CategoryImportPlan(List<CategoryRow> categories, List<FileRow> files) {

    /** 栏目会怎么处理 */
    public enum CategoryAction {
        /** 这个站点没有这个英文代号的栏目：新建 */
        CREATE,
        /** 已经有同代号、同类型的栏目：默认跳过，勾了"覆盖"就照包里的改栏目设置（内容不动） */
        EXISTS,
        /** 已经有同代号的栏目，但类型或者上级栏目不一样：不能导入 */
        TYPE_MISMATCH
    }

    /** 文件会怎么处理 */
    public enum FileAction {
        /** 站点里没有：放进去 */
        NEW,
        /** 站点里有，内容一模一样：不动，直接用 */
        SAME,
        /** 站点里有，内容不一样：默认保留站点里的，勾了"覆盖"才换成包里的 */
        CONFLICT,
        /** 只有不导入的栏目（类型对不上的）用它：不放 */
        UNUSED
    }

    /**
     * 一个栏目。parentCode 是它的上级栏目的英文代号（大栏目是 null）；templates 是它用的模板，用顿号连起来；
     * existingName 是站点里同代号的那个栏目现在的名字（新建时为 null）
     */
    public record CategoryRow(String code, String parentCode, String name, String typeName, String templates,
            CategoryAction action, String existingName) {
    }

    /**
     * 一个文件：模板写的是文件名（例如 list_news.ftlh），样式文件写的是在静态文件夹里的位置（例如 theme/docs.css）。
     * usedBy 是站点里现在用着这个模板的栏目，覆盖时这些栏目也跟着变；样式文件为 null
     */
    public record FileRow(String file, String kindLabel, FileAction action, String usedBy) {
    }

    /** 有没有要人选的：同代号的栏目、内容不一样的文件 */
    public boolean hasChoices() {
        return categories.stream().anyMatch(row -> row.action() == CategoryAction.EXISTS)
                || files.stream().anyMatch(row -> row.action() == FileAction.CONFLICT);
    }
}
