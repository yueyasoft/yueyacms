package com.kaifa.cms.sitepack;

import java.util.List;

/**
 * 整站包按差异导入时的清单：包里的每一样和站点里现有的比一遍，列给人看、让人勾选。
 * 一样的不用导；新的、不一样的默认勾上；内容和友情链接是整块替换，只在站点那边是空的时候默认勾上。
 */
public record SiteImportPlan(List<SettingRow> settings, List<CategoryRow> categories, List<FileRow> templates,
        List<FileRow> themeFiles, List<FileRow> uploads, List<ContentRow> contents, LinksRow links) {

    /** 比对结果 */
    public enum Action {
        /** 站点里没有 */
        NEW,
        /** 站点里有，不一样 */
        DIFFERENT,
        /** 一模一样 */
        SAME,
        /** 站点里有、包里没有，保留不动 */
        SITE_ONLY,
        /** 站点里有同代号的栏目，类型或上级不同，不导入 */
        TYPE_MISMATCH;

        /** 能勾选导入的 */
        public boolean selectable() {
            return this == NEW || this == DIFFERENT;
        }
    }

    /** 站点设置的一项：key 是提交时用的名字 */
    public record SettingRow(String key, String label, String siteValue, String packageValue, Action action) {
    }

    /** 一个栏目 */
    public record CategoryRow(String code, String parentCode, String name, String typeName, String templates,
            Action action, String siteName) {
    }

    /** 一个模板、样式文件或上传的文件 */
    public record FileRow(String file, Action action) {
    }

    /** 一个栏目的内容：站点里几条、包里几条 */
    public record ContentRow(String code, String name, int siteCount, int packageCount) {

        /** 站点里这个栏目是空的，替换不会丢东西，默认勾上 */
        public boolean checkedByDefault() {
            return siteCount == 0;
        }
    }

    /** 友情链接：站点里几条、包里几条；包里没有时是 null */
    public record LinksRow(int siteCount, int packageCount) {

        public boolean checkedByDefault() {
            return siteCount == 0;
        }
    }

    /** 人勾选了哪些 */
    public record Selection(List<String> settings, List<String> categories, List<String> templates,
            List<String> themeFiles, List<String> uploads, List<String> contents, boolean links) {
    }
}
