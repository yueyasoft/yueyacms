package com.kaifa.cms.content.type;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.kaifa.cms.content.field.FieldType;

/**
 * 全部栏目类型：文章、产品、软件下载、图片集、视频、招聘、案例、专题、单页。栏目类型是固定的，用户不能自己加。
 * 标题、关键词、描述、副标题、缩略图、标签、作者、来源这些每个栏目都有，不在这里；
 * 这里列的是每种类型自己特有的字段，新建栏目时照着建，发内容的页面也就照着出。
 * 要加新的类型，在这个文件里加。已经用出去的类型要加字段：加在这里，另外写一个数据库升级步骤给已有的这类栏目补上
 * （例子见 ProductContactFieldsMigration），老库升级后和新建的栏目一模一样。
 */
@Component
public class BuiltInCategoryTypes {

    /** 新建栏目时默认选中的类型 */
    public static final String DEFAULT_CODE = "article";
    private static final String SINGLE_PAGE_CODE = "page";
    /** 产品类型的代号 */
    public static final String PRODUCT_CODE = "product";
    /** 产品后来加的两个字段的英文代号（第 2 号数据库升级给已有的产品栏目补上，见 ProductContactFieldsMigration） */
    public static final String PRODUCT_CONTACT_PHONE = "contact_phone";
    public static final String PRODUCT_COMPANY_ADDRESS = "company_address";

    /** 专题类型的代号：专题栏目里的每条内容是一个专题页，按关键词把"调用栏目"里的内容聚到一起 */
    public static final String SPECIAL_CODE = "special";

    private final Map<String, CategoryTypeDefinition> types = new LinkedHashMap<>();

    public BuiltInCategoryTypes() {
        add(DEFAULT_CODE, "文章",
                rich("body", "正文"),
                text("editor", "责任编辑"),
                images("gallery", "图集"),
                file("attachment", "附件"));
        add(PRODUCT_CODE, "产品",
                text("model", "型号"),
                text("brand", "品牌"),
                indexed(decimal("price", "价格")),
                decimal("market_price", "市场价"),
                integer("stock", "库存"),
                text("unit", "单位"),
                area("specs", "规格参数"),
                images("gallery", "产品图集"),
                area("features", "产品特点"),
                rich("detail", "详细介绍"),
                file("manual", "说明书下载"),
                url("buy_url", "购买网址"),
                // 下面两个是第 2 号数据库升级加的，已有的产品栏目由 ProductContactFieldsMigration 补上
                text(PRODUCT_CONTACT_PHONE, "联系电话"),
                text(PRODUCT_COMPANY_ADDRESS, "公司地址"));
        add("software", "软件下载",
                text("version", "版本号"),
                text("file_size", "软件大小"),
                select("language", "软件语言", "简体中文", "繁体中文", "英文", "多国语言"),
                select("license", "授权方式", "免费软件", "共享软件", "商业软件", "开源软件"),
                text("platform", "运行环境"),
                text("developer", "开发商"),
                url("website", "官方网站"),
                time("update_date", "更新时间"),
                file("package", "安装包"),
                url("pc_url", "电脑版下载地址"),
                url("android_url", "安卓版下载地址"),
                url("ios_url", "苹果版下载地址"),
                url("backup_url", "备用下载地址"),
                text("extract_code", "提取码"),
                images("screenshots", "软件截图"),
                rich("intro", "软件介绍"),
                area("changelog", "更新说明"),
                area("install_guide", "安装说明"),
                integer("downloads", "下载次数"));
        add("gallery", "图片集",
                images("gallery", "图集"),
                hint(area("captions", "图片说明"), "一行对应一张图，顺序和上面的图集一样"),
                time("shot_at", "拍摄时间"),
                text("location", "拍摄地点"),
                rich("intro", "介绍"));
        add("video", "视频",
                url("video_url", "视频地址"),
                text("duration", "视频时长"),
                select("quality", "清晰度", "标清", "高清", "超清"),
                text("cast", "主讲或主演"),
                rich("intro", "介绍"));
        add("job", "招聘",
                text("position", "岗位名称"),
                text("department", "所属部门"),
                text("location", "工作地点"),
                integer("headcount", "招聘人数"),
                text("salary", "薪资范围"),
                select("education", "学历要求", "不限", "大专", "本科", "硕士", "博士"),
                select("experience", "经验要求", "不限", "应届生", "1 年以上", "3 年以上", "5 年以上"),
                select("job_type", "工作性质", "全职", "兼职", "实习"),
                area("duties", "岗位职责"),
                area("requirements", "任职要求"),
                text("contact", "联系方式"),
                time("deadline", "截止日期"));
        add("case", "案例",
                text("client", "客户名称"),
                text("industry", "所属行业"),
                time("finished_at", "完成时间"),
                images("gallery", "案例图集"),
                rich("intro", "项目介绍"),
                url("case_url", "案例网址"));
        // 专题：标题、副标题、关键词、描述、大图（缩略图）每个栏目都有，这里只多一个正文
        add(SPECIAL_CODE, "专题",
                rich("body", "正文"));
        // 单页栏目不发内容：栏目页打开就是它的单页模板，所以没有字段
        add(SINGLE_PAGE_CODE, "单页（栏目页直接显示自己那一页模板，不发内容）");
    }

    /** 全部类型：代号 → 类型的内容，按上面写的顺序 */
    public Map<String, CategoryTypeDefinition> all() {
        return types;
    }

    /** 没有这个代号的类型返回 null */
    public CategoryTypeDefinition find(String code) {
        return types.get(code);
    }

    /** 这个类型是不是单页：单页栏目不发内容，栏目页直接显示它的单页模板 */
    public boolean isSinglePage(String code) {
        return SINGLE_PAGE_CODE.equals(code);
    }

    /** 这个类型是不是专题 */
    public boolean isSpecial(String code) {
        return SPECIAL_CODE.equals(code);
    }

    private void add(String code, String name, TypeField... fields) {
        CategoryTypeDefinition definition = new CategoryTypeDefinition();
        definition.setCode(code);
        definition.setName(name);
        List<TypeField> list = new ArrayList<>();
        for (TypeField field : fields) {
            // 排序数字照写的先后给，隔 10 个数，方便以后在中间插字段
            field.setSort((list.size() + 1) * 10);
            list.add(field);
        }
        definition.setFields(list);
        types.put(code, definition);
    }

    private TypeField field(String code, String name, FieldType type) {
        TypeField field = new TypeField();
        field.setCode(code);
        field.setName(name);
        field.setFieldType(type);
        return field;
    }

    private TypeField text(String code, String name) {
        return field(code, name, FieldType.TEXT);
    }

    private TypeField area(String code, String name) {
        return field(code, name, FieldType.TEXTAREA);
    }

    private TypeField rich(String code, String name) {
        return field(code, name, FieldType.RICHTEXT);
    }

    private TypeField integer(String code, String name) {
        return field(code, name, FieldType.INTEGER);
    }

    private TypeField decimal(String code, String name) {
        return field(code, name, FieldType.DECIMAL);
    }

    private TypeField time(String code, String name) {
        return field(code, name, FieldType.DATETIME);
    }

    private TypeField images(String code, String name) {
        return field(code, name, FieldType.IMAGES);
    }

    private TypeField file(String code, String name) {
        return field(code, name, FieldType.FILE);
    }

    private TypeField url(String code, String name) {
        return field(code, name, FieldType.URL);
    }

    private TypeField select(String code, String name, String... options) {
        TypeField field = field(code, name, FieldType.SELECT);
        field.setOptions(String.join("\n", options));
        return field;
    }

    /** 给字段建索引：以后要按它排序、筛选 */
    private TypeField indexed(TypeField field) {
        field.setIndexed(true);
        return field;
    }

    /** 给字段加一句填写说明 */
    private TypeField hint(TypeField field, String hint) {
        field.setHint(hint);
        return field;
    }
}
