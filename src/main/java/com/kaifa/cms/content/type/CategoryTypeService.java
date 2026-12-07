package com.kaifa.cms.content.type;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.category.CategoryService;
import com.kaifa.cms.content.field.CategoryFieldService;

/**
 * 栏目类型的业务规则。栏目类型是程序里写死的（BuiltInCategoryTypes）：文章、产品、软件下载……
 * 新建栏目时必须选一个，栏目的字段就照这个类型建好，发内容的页面也就定下来了。
 * 用户不能自己增减字段，栏目建好后也不能换类型。
 */
@Service
public class CategoryTypeService {

    private final BuiltInCategoryTypes builtInTypes;
    private final CategoryService categoryService;
    private final CategoryFieldService fieldService;

    public CategoryTypeService(BuiltInCategoryTypes builtInTypes, CategoryService categoryService,
            CategoryFieldService fieldService) {
        this.builtInTypes = builtInTypes;
        this.categoryService = categoryService;
        this.fieldService = fieldService;
    }

    /** 全部栏目类型，按程序里写的顺序 */
    public List<CategoryTypeDefinition> types() {
        return new ArrayList<>(builtInTypes.all().values());
    }

    /** 新建栏目时默认选中的类型的代号 */
    public String defaultCode() {
        return BuiltInCategoryTypes.DEFAULT_CODE;
    }

    /** 类型的名字。栏目没有记类型（老栏目）或者类型已经不在程序里了，返回 null */
    public String typeName(String code) {
        CategoryTypeDefinition definition = code == null ? null : builtInTypes.find(code);
        return definition == null ? null : definition.getName();
    }

    /**
     * 新建栏目：建好栏目，再照 typeCode 这个类型给它加上字段；单页栏目在栏目服务里已经把单页模板准备好了。
     * 下级栏目和上级共用一张数据表、一套字段，类型要和上级一样（或者是单页），不再另加字段。
     * 加字段时出了错，刚建的栏目整个撤掉，不留下一个字段不全的栏目。
     */
    public void createCategory(Category category, String typeCode) {
        CategoryTypeDefinition definition = builtInTypes.find(typeCode == null ? "" : typeCode.trim());
        if (definition == null) {
            throw new BusinessException("请选择栏目类型");
        }
        category.setTypeCode(definition.getCode());
        categoryService.save(category);
        if (category.isChild()) {
            // 下级栏目用上级的表和字段（单页栏目本来就没有字段）
            return;
        }
        try {
            for (TypeField field : definition.getFields()) {
                fieldService.add(category, field.toCategoryField(category.getId()));
            }
        } catch (RuntimeException e) {
            categoryService.delete(category.getSiteId(), category.getId());
            if (e instanceof BusinessException) {
                throw new BusinessException("栏目没有建成：" + e.getMessage());
            }
            throw e;
        }
    }
}
