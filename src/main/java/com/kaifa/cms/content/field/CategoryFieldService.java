package com.kaifa.cms.content.field;

import java.util.List;
import java.util.regex.Pattern;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.TextInput;
import com.kaifa.cms.content.category.Category;

/**
 * 栏目字段的业务规则：查一个栏目有哪些字段；新建栏目时照栏目类型给它加字段（同时在栏目的数据表里加字段）。
 * 字段只在新建栏目时由程序加，后台没有让用户增减、修改字段的地方。
 */
@Service
public class CategoryFieldService {

    /** 英文代号：小写字母开头，只能含小写字母、数字、下划线，2 到 30 个字符 */
    private static final Pattern CODE_PATTERN = Pattern.compile("[a-z][a-z0-9_]{1,29}");
    private static final int NAME_MAX_LENGTH = 50;
    private static final int TEXT_DEFAULT_LENGTH = 200;
    private static final int DECIMAL_DEFAULT_SCALE = 2;
    private static final int HINT_MAX_LENGTH = 200;
    private static final int OPTIONS_MAX_LENGTH = 2000;
    private static final String CODE_USED_MESSAGE = "英文代号已被这个栏目的其他字段使用";

    private final CategoryFieldMapper fieldMapper;
    private final TableSchema schema;

    public CategoryFieldService(CategoryFieldMapper fieldMapper, TableSchema schema) {
        this.fieldMapper = fieldMapper;
        this.schema = schema;
    }

    /** 一个栏目的全部字段，按排序数字从小到大 */
    public List<CategoryField> list(int categoryId) {
        return fieldMapper.findByCategory(categoryId);
    }

    /** 给栏目加一个字段：在栏目的数据表里加上这个字段，再记下字段的定义 */
    public void add(Category category, CategoryField field) {
        normalize(field);
        if (fieldMapper.countByCode(category.getId(), field.getCode()) > 0) {
            throw new BusinessException(CODE_USED_MESSAGE);
        }
        schema.addColumn(category.getTableName(), field);
        if (field.isIndexed()) {
            schema.addIndex(category.getTableName(), field.getCode());
        }
        try {
            fieldMapper.insert(field);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(CODE_USED_MESSAGE);
        }
    }

    /**
     * 检查一个字段的定义，并按类型补上默认值（单行文字默认最多 200 个字、小数默认 2 位，用不上的设置清掉）。
     * 新建栏目加字段、数据库升级给已有的栏目补字段都先过这里，补出来的字段和新建的一模一样
     */
    public static void normalize(CategoryField field) {
        field.setName(TextInput.trimToNull(field.getName()));
        field.setHint(TextInput.trimToNull(field.getHint()));
        if (field.getName() == null) {
            throw new BusinessException("字段没有名称");
        }
        TextInput.checkLength("字段名称", field.getName(), NAME_MAX_LENGTH);
        TextInput.checkLength("填写说明", field.getHint(), HINT_MAX_LENGTH);
        String code = field.getCode() == null ? "" : field.getCode().trim();
        field.setCode(code);
        if (!CODE_PATTERN.matcher(code).matches()) {
            throw new BusinessException("字段「" + field.getName() + "」的英文代号只能用小写字母、数字和下划线，"
                    + "以字母开头，2 到 30 个字符");
        }
        if (TableSql.FIXED_COLUMNS.contains(code)) {
            throw new BusinessException("英文代号 " + code + " 是每个栏目都有的固定字段，不能再用");
        }
        FieldType type = field.getFieldType();
        if (type == null) {
            throw new BusinessException("字段「" + field.getName() + "」没有类型");
        }
        field.setMaxLength(type == FieldType.TEXT ? checkedTextLength(field.getMaxLength()) : null);
        field.setDecimalScale(type == FieldType.DECIMAL ? checkedScale(field.getDecimalScale()) : null);
        field.setOptions(type == FieldType.SELECT ? checkedOptions(field) : null);
        field.setIndexed(field.isIndexed() && type.isIndexable());
    }

    private static int checkedTextLength(Integer maxLength) {
        int length = maxLength == null ? TEXT_DEFAULT_LENGTH : maxLength;
        if (length < 1 || length > FieldType.TEXT_MAX_LENGTH_LIMIT) {
            throw new BusinessException("最多字数要在 1 到 " + FieldType.TEXT_MAX_LENGTH_LIMIT + " 之间");
        }
        return length;
    }

    private static int checkedScale(Integer decimalScale) {
        int scale = decimalScale == null ? DECIMAL_DEFAULT_SCALE : decimalScale;
        if (scale < 0 || scale > FieldType.DECIMAL_SCALE_LIMIT) {
            throw new BusinessException("小数位数要在 0 到 " + FieldType.DECIMAL_SCALE_LIMIT + " 之间");
        }
        return scale;
    }

    /** 整理下拉选择的选项：去掉空行和重复的，一行一个 */
    private static String checkedOptions(CategoryField field) {
        List<String> options = field.getOptionList();
        if (options.isEmpty()) {
            throw new BusinessException("字段「" + field.getName() + "」没有选项");
        }
        for (String option : options) {
            if (option.length() > FieldType.SELECT_OPTION_MAX_LENGTH) {
                throw new BusinessException("每个选项不能超过 " + FieldType.SELECT_OPTION_MAX_LENGTH + " 个字");
            }
        }
        String joined = String.join("\n", options);
        TextInput.checkLength("全部选项加起来", joined, OPTIONS_MAX_LENGTH);
        return joined;
    }
}
