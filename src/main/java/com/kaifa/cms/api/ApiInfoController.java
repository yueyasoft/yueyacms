package com.kaifa.cms.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.field.CategoryField;
import com.kaifa.cms.content.field.FieldType;
import com.kaifa.cms.content.field.FileSource;
import com.kaifa.cms.content.item.ContentInput;
import com.kaifa.cms.content.item.ContentService;
import com.kaifa.cms.content.type.CategoryTypeService;
import com.kaifa.cms.system.site.Site;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 发布接口的两个查询地址，写采集规则时照着它们返回的清单配：
 * /api/categories 这个站点有哪些能发内容的栏目；
 * /api/fields?category=栏目英文代号 往这个栏目发内容时能提交哪些项目（每个栏目都有的那些 + 这个栏目自己的字段）。
 * 清单里每一项的 name 就是提交给 /api/publish 时用的参数名。
 */
@RestController
public class ApiInfoController {

    private static final String EXTERNAL_IMAGE_NOTE = "填图片的完整网址，以 http:// 或 https:// 开头";

    private final ApiSite apiSite;
    private final ContentService contentService;
    private final CategoryTypeService typeService;

    public ApiInfoController(ApiSite apiSite, ContentService contentService, CategoryTypeService typeService) {
        this.apiSite = apiSite;
        this.contentService = contentService;
        this.typeService = typeService;
    }

    @GetMapping("/api/categories")
    public Map<String, Object> categories(HttpServletRequest request) {
        Site site = apiSite.require(request);
        List<Map<String, Object>> categories = new ArrayList<>();
        for (Category category : apiSite.writableCategories(site)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("code", category.getCode());
            item.put("name", category.getName());
            item.put("type", typeService.typeName(category.getTypeCode()));
            categories.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", true);
        result.put("categories", categories);
        return result;
    }

    @GetMapping("/api/fields")
    public Map<String, Object> fields(@RequestParam(defaultValue = "") String category, HttpServletRequest request) {
        Site site = apiSite.require(request);
        Category target = apiSite.requireCategory(site, category);
        List<Map<String, Object>> fields = new ArrayList<>(fixedFields());
        for (CategoryField field : contentService.fields(target)) {
            fields.add(describe(field));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", true);
        result.put("category", target.getCode());
        result.put("categoryName", target.getName());
        result.put("fields", fields);
        return result;
    }

    /** 每个栏目都有的项目，加上只有发布接口才有的三个设置 */
    private List<Map<String, Object>> fixedFields() {
        List<Map<String, Object>> fields = new ArrayList<>();
        fields.add(item("category", "发到哪个栏目", "文字", true, null, "栏目的英文代号"));
        fields.add(item("title", "标题", "文字", true, ContentService.TITLE_MAX_LENGTH, null));
        fields.add(item("subtitle", "副标题", "文字", false, ContentService.SUBTITLE_MAX_LENGTH, null));
        fields.add(item("keywords", "关键词", "文字", false, ContentService.KEYWORDS_MAX_LENGTH, null));
        fields.add(item("description", "描述", "文字", false, ContentService.DESCRIPTION_MAX_LENGTH, null));
        fields.add(item("cover", "缩略图", "图片网址", false, FileSource.EXTERNAL_URL_MAX_LENGTH,
                EXTERNAL_IMAGE_NOTE));
        fields.add(item("tags", "标签", "文字", false, null, "多个用逗号隔开，一条内容最多 10 个，每个最多 30 个字"));
        fields.add(item("author", "作者", "文字", false, ContentService.AUTHOR_MAX_LENGTH, null));
        fields.add(item("source", "来源", "文字", false, ContentService.SOURCE_MAX_LENGTH, null));
        fields.add(item("sourceUrl", "来源网址", "网址", false, ContentService.URL_MAX_LENGTH, null));
        fields.add(item("publishAt", "发布时间", "日期时间", false, null,
                "写法是 2026-01-31T08:30 或 2026-01-31 08:30:00，不填就是提交时的时间"));
        fields.add(item("recommend", "推荐", "true 或 false", false, null, "不填是 false"));
        fields.add(item("headline", "头条", "true 或 false", false, null, "不填是 false"));
        fields.add(item("top", "置顶", "true 或 false", false, null, "不填是 false"));
        fields.add(item("sort", "排序", "整数", false, null, "数字小的排在前面，不填是 0"));
        fields.add(item("status", "状态", "文字", false, null, "写 draft 只存成草稿；不填就是直接发布"));
        fields.add(item("generate", "马上生成页面", "true 或 false", false, null,
                "不填是 true。大批量提交时写 false 只入库，提交完到后台「生成静态」里生成"));
        return fields;
    }

    /** 栏目自己的一个字段 */
    private Map<String, Object> describe(CategoryField field) {
        FieldType type = field.getFieldType();
        Integer maxLength = switch (type) {
            case TEXT -> field.getMaxLength();
            case URL -> FieldType.URL_MAX_LENGTH;
            case IMAGE, FILE -> FileSource.EXTERNAL_URL_MAX_LENGTH;
            default -> null;
        };
        String note = switch (type) {
            case RICHTEXT -> "带排版的内容（HTML），里面的图片写外链网址；脚本之类的危险代码会被去掉";
            case INTEGER -> "只能是整数";
            case DECIMAL -> "数字，最多 " + field.getDecimalScale() + " 位小数";
            case DATETIME -> "写法是 2026-01-31T08:30";
            case IMAGE -> EXTERNAL_IMAGE_NOTE;
            case IMAGES -> "一行一个图片的完整网址，以 http:// 或 https:// 开头，最多 50 张";
            case SELECT -> "只能填 options 里的一个";
            case FILE -> "填文件的完整网址，以 http:// 或 https:// 开头";
            case URL -> "完整的网址，以 http:// 或 https:// 开头";
            default -> null;
        };
        Map<String, Object> item = item(ContentInput.FIELD_PREFIX + field.getCode(), field.getName(),
                typeLabel(type), field.isRequired(), maxLength, note);
        if (type == FieldType.SELECT) {
            item.put("options", field.getOptionList());
        }
        return item;
    }

    private String typeLabel(FieldType type) {
        return switch (type) {
            case TEXT -> "文字";
            case TEXTAREA -> "多行文字";
            case RICHTEXT -> "带排版的正文";
            case INTEGER -> "整数";
            case DECIMAL -> "小数";
            case DATETIME -> "日期时间";
            case IMAGE -> "图片网址";
            case IMAGES -> "多个图片网址";
            case SELECT -> "下拉";
            case FILE -> "文件网址";
            case URL -> "网址";
        };
    }

    private Map<String, Object> item(String name, String label, String type, boolean required, Integer maxLength,
            String note) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("label", label);
        item.put("type", type);
        item.put("required", required);
        if (maxLength != null) {
            item.put("maxLength", maxLength);
        }
        if (note != null) {
            item.put("note", note);
        }
        return item;
    }
}
