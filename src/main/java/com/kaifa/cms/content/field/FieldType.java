package com.kaifa.cms.content.field;

/**
 * 栏目字段的类型。每种类型决定：表单上用什么输入框、数据库里用什么样的字段来存。
 */
public enum FieldType {

    /** 一行字，比如型号、版本号 */
    TEXT(true),
    /** 一大段字，不带排版，比如规格参数、更新说明 */
    TEXTAREA(false),
    /** 带排版的正文，能加粗、分段、插图 */
    RICHTEXT(false),
    /** 整数，比如库存、下载次数 */
    INTEGER(true),
    /** 带小数的数字，比如价格 */
    DECIMAL(true),
    /** 日期时间 */
    DATETIME(true),
    /** 一张图 */
    IMAGE(false),
    /** 多张图，比如产品图集、软件截图 */
    IMAGES(false),
    /** 几个选项里选一个 */
    SELECT(true),
    /** 附件：上传一个文件供人下载 */
    FILE(false),
    /** 网址 */
    URL(false);

    /** 单行文字最多能设到多少个字 */
    public static final int TEXT_MAX_LENGTH_LIMIT = 500;
    /** 小数最多能保留几位 */
    public static final int DECIMAL_SCALE_LIMIT = 6;
    /** 小数连同小数位一共最多多少位数字 */
    public static final int DECIMAL_PRECISION = 18;
    /** 下拉选择的一个选项最多多少个字 */
    public static final int SELECT_OPTION_MAX_LENGTH = 100;

    /** 网址最多多少个字符 */
    public static final int URL_MAX_LENGTH = 500;

    private final boolean indexable;

    FieldType(boolean indexable) {
        this.indexable = indexable;
    }

    /** 这种类型的字段能不能建索引（用来按它排序、筛选）。大段文字和图片不能 */
    public boolean isIndexable() {
        return indexable;
    }

    /** 这种类型在数据库里用什么样的字段来存。field 里带着长度、小数位这些设置 */
    public String columnType(CategoryField field) {
        return switch (this) {
            case TEXT -> "VARCHAR(" + field.getMaxLength() + ")";
            case TEXTAREA -> "MEDIUMTEXT";
            case RICHTEXT -> "LONGTEXT";
            case INTEGER -> "BIGINT";
            case DECIMAL -> "DECIMAL(" + DECIMAL_PRECISION + "," + field.getDecimalScale() + ")";
            case DATETIME -> "DATETIME";
            case IMAGE -> "VARCHAR(300)";
            case IMAGES -> "TEXT";
            case SELECT -> "VARCHAR(" + SELECT_OPTION_MAX_LENGTH + ")";
            case FILE -> "VARCHAR(300)";
            case URL -> "VARCHAR(" + URL_MAX_LENGTH + ")";
        };
    }
}
