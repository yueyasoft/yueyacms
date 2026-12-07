package com.kaifa.cms.content.field;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.HtmlSanitizer;
import com.kaifa.cms.common.TextInput;
import com.kaifa.cms.common.TimeText;
import com.kaifa.cms.content.file.UploadStorage;
import com.kaifa.cms.content.item.ContentInput;

/**
 * 栏目字段的值在三种样子之间的转换：
 * 表单提交上来的文字 → 检查后存进数据库的值；数据库里的值 → 填回表单的文字；数据库里的值 → 前台显示用的样子。
 * 每种字段类型的检查规则都写在这里。
 */
@Component
public class FieldValueConverter {

    /** 多行文字最多多少个字 */
    private static final int TEXTAREA_MAX_LENGTH = 20000;
    /** 多张图片最多多少张 */
    private static final int IMAGES_MAX_COUNT = 50;

    private final UploadStorage uploadStorage;

    public FieldValueConverter(UploadStorage uploadStorage) {
        this.uploadStorage = uploadStorage;
    }

    /**
     * 检查提交的全部栏目字段，返回"字段英文代号 → 要存的值"。有一项不合格就报错。
     * source 说明图片、附件的地址允许从哪儿来（后台发布认本站上传的，发布接口认外链）。
     */
    public Map<String, Object> parseAll(List<CategoryField> fields, Map<String, String> rawValues,
            FileSource source) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (CategoryField field : fields) {
            values.put(field.getCode(), parse(field, rawValues.get(field.getCode()), source));
        }
        return values;
    }

    /** 检查提交的一张缩略图的地址，返回要存的值。label 是出错时提示里的名字 */
    public String checkImage(String label, String path, FileSource source) {
        if (source.isExternalOnly()) {
            return TextInput.checkUrl(label, path, FileSource.EXTERNAL_URL_MAX_LENGTH);
        }
        if (!uploadStorage.isStoredImagePath(path) && !source.keeps(path)) {
            throw new BusinessException(label + "无效，请重新上传");
        }
        return path;
    }

    /** 一条内容的栏目字段里现在存着的外链地址（图片、附件字段里以 http 开头的） */
    public Set<String> externalUrls(List<CategoryField> fields, Map<String, Object> values) {
        Set<String> urls = new HashSet<>();
        for (CategoryField field : fields) {
            Object value = values.get(field.getCode());
            boolean holdsFiles = switch (field.getFieldType()) {
                case IMAGE, IMAGES, FILE -> true;
                default -> false;
            };
            if (holdsFiles && value != null) {
                imageList(value).stream().filter(line -> line.startsWith("http")).forEach(urls::add);
            }
        }
        return urls;
    }

    /** 检查提交的一个字段，返回要存的值；没填返回 null（必填的字段没填会报错） */
    private Object parse(CategoryField field, String raw, FileSource source) {
        String text = raw == null ? "" : raw.strip();
        if (field.getFieldType() == FieldType.RICHTEXT) {
            text = HtmlSanitizer.clean(text);
        }
        if (text.isEmpty()) {
            if (field.isRequired()) {
                throw new BusinessException("请填写" + field.getName());
            }
            return null;
        }
        return switch (field.getFieldType()) {
            case TEXT -> limited(field, text, field.getMaxLength());
            case TEXTAREA -> limited(field, text, TEXTAREA_MAX_LENGTH);
            case RICHTEXT -> text;
            case INTEGER -> parseInteger(field, text);
            case DECIMAL -> parseDecimal(field, text);
            case DATETIME -> parseTime(field, text);
            case IMAGE -> checkImage(field.getName() + "的图片", text, source);
            case IMAGES -> images(field, text, source);
            case SELECT -> option(field, text);
            case FILE -> file(field, text, source);
            case URL -> url(field, text);
        };
    }

    /** 把数据库驱动读出来的值整理成固定的类型（日期时间统一成 LocalDateTime） */
    public Object fromDatabase(CategoryField field, Object stored) {
        if (stored instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        return stored;
    }

    /** 把已保存的值变成填回表单的文字，返回"字段英文代号 → 文字" */
    public Map<String, String> formTexts(List<CategoryField> fields, Map<String, Object> values) {
        Map<String, String> texts = new LinkedHashMap<>();
        for (CategoryField field : fields) {
            Object value = values.get(field.getCode());
            texts.put(field.getCode(), formText(field, value));
        }
        return texts;
    }

    /**
     * 保存出错要重新显示表单时用：把用户刚才提交的文字原样填回去，返回"字段英文代号 → 文字"。
     * 带排版的正文先过滤一遍再交给编辑器。
     */
    public Map<String, String> formTextsFromRaw(List<CategoryField> fields, Map<String, String> rawValues) {
        Map<String, String> texts = new LinkedHashMap<>();
        for (CategoryField field : fields) {
            String raw = rawValues.getOrDefault(field.getCode(), "");
            texts.put(field.getCode(), field.getFieldType() == FieldType.RICHTEXT ? HtmlSanitizer.clean(raw) : raw);
        }
        return texts;
    }

    /**
     * 前台显示前的最后一道过滤：带排版的正文再过滤一遍，保证模板里原样输出是安全的。
     * 返回过滤后的"字段英文代号 → 值"，其他类型的值原样不动。
     */
    public Map<String, Object> safeForDisplay(List<CategoryField> fields, Map<String, Object> values) {
        Map<String, Object> safe = new LinkedHashMap<>(values);
        for (CategoryField field : fields) {
            Object value = values.get(field.getCode());
            if (field.getFieldType() == FieldType.RICHTEXT && value != null) {
                safe.put(field.getCode(), HtmlSanitizer.clean(value.toString()));
            }
        }
        return safe;
    }

    /**
     * 把字段的值整理成前台好直接显示的样子，顺序和字段的排序一致。
     * 传进来的值必须是 safeForDisplay 过滤过的，这里不再过滤。
     */
    public List<FieldView> views(List<CategoryField> fields, Map<String, Object> values) {
        List<FieldView> views = new ArrayList<>();
        for (CategoryField field : fields) {
            Object value = values.get(field.getCode());
            views.add(switch (field.getFieldType()) {
                case IMAGE, IMAGES -> new FieldView(field, "", imageList(value));
                case DATETIME -> new FieldView(field,
                        value instanceof LocalDateTime time ? TimeText.format(time) : "", List.of());
                default -> new FieldView(field, formText(field, value), List.of());
            });
        }
        return views;
    }

    /** 栏目字段的值里所有可能含有上传文件地址的文字，用来登记"这条内容用了哪些上传的文件" */
    public List<String> textsWithImages(List<CategoryField> fields, Map<String, Object> values) {
        List<String> texts = new ArrayList<>();
        for (CategoryField field : fields) {
            Object value = values.get(field.getCode());
            boolean mayContainImage = switch (field.getFieldType()) {
                case IMAGE, IMAGES, RICHTEXT, FILE -> true;
                default -> false;
            };
            if (mayContainImage && value != null) {
                texts.add(value.toString());
            }
        }
        return texts;
    }

    private String formText(CategoryField field, Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof LocalDateTime time) {
            return time.format(ContentInput.INPUT_TIME_FORMAT);
        }
        if (value instanceof BigDecimal number) {
            return number.toPlainString();
        }
        return value.toString();
    }

    private List<String> imageList(Object value) {
        if (value == null) {
            return List.of();
        }
        return value.toString().lines().map(String::strip).filter(line -> !line.isEmpty()).toList();
    }

    private String limited(CategoryField field, String text, int maxLength) {
        if (text.length() > maxLength) {
            throw new BusinessException(field.getName() + "不能超过 " + maxLength + " 个字");
        }
        return text;
    }

    private Long parseInteger(CategoryField field, String text) {
        try {
            return Long.valueOf(text);
        } catch (NumberFormatException e) {
            throw new BusinessException(field.getName() + "必须是整数");
        }
    }

    private BigDecimal parseDecimal(CategoryField field, String text) {
        BigDecimal number;
        try {
            number = new BigDecimal(text).stripTrailingZeros();
        } catch (NumberFormatException e) {
            throw new BusinessException(field.getName() + "必须是数字");
        }
        int scale = field.getDecimalScale();
        if (number.scale() > scale) {
            throw new BusinessException(field.getName() + "最多 " + scale + " 位小数");
        }
        int integerDigits = number.precision() - number.scale();
        if (integerDigits > FieldType.DECIMAL_PRECISION - scale) {
            throw new BusinessException(field.getName() + "的数字太大了");
        }
        return number.setScale(scale);
    }

    private LocalDateTime parseTime(CategoryField field, String text) {
        try {
            return LocalDateTime.parse(text.trim().replace(' ', 'T'));
        } catch (DateTimeParseException e) {
            throw new BusinessException(field.getName() + "的日期时间格式不对");
        }
    }

    private String images(CategoryField field, String text, FileSource source) {
        List<String> paths = imageList(text).stream().distinct().toList();
        if (paths.size() > IMAGES_MAX_COUNT) {
            throw new BusinessException(field.getName() + "最多 " + IMAGES_MAX_COUNT + " 张图片");
        }
        for (String path : paths) {
            checkImage(field.getName() + "的图片", path, source);
        }
        return String.join("\n", paths);
    }

    private String file(CategoryField field, String path, FileSource source) {
        if (source.isExternalOnly()) {
            return TextInput.checkUrl(field.getName(), path, FileSource.EXTERNAL_URL_MAX_LENGTH);
        }
        if (!uploadStorage.isStoredPath(path) && !source.keeps(path)) {
            throw new BusinessException(field.getName() + "的文件无效，请重新上传");
        }
        return path;
    }

    private String url(CategoryField field, String text) {
        return TextInput.checkUrl(field.getName(), text, FieldType.URL_MAX_LENGTH);
    }

    private String option(CategoryField field, String text) {
        if (!field.getOptionList().contains(text)) {
            throw new BusinessException(field.getName() + "选的选项不存在，请重新选择");
        }
        return text;
    }
}
