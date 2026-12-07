package com.kaifa.cms.content.category;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.content.type.BuiltInCategoryTypes;
import com.kaifa.cms.template.SiteTemplateStore;
import com.kaifa.cms.template.SiteTemplateStore.CategoryTemplate;
import com.kaifa.cms.template.TemplateService;

/**
 * 栏目用哪个模板。栏目记着自己的列表模板（单页栏目是单页模板）和内容模板的文件名，几个栏目可以共用一个模板，
 * 也可以"单独建一套"：照栏目英文代号起名建一个自己的。删栏目不删模板。
 * 内容模板要用栏目类型自己的字段（比如产品的价格），只能给同类型的栏目用；列表模板、单页模板不挑类型。
 * 模板管理页上的新建、复制、改名、删除也在这里：改名时用着它的栏目跟着换名字，有栏目在用的不能删。
 * 下面说的"位置"是栏目的两个模板位置：SiteTemplateStore.LIST 和 DETAIL。
 */
@Component
public class CategoryTemplates {

    private static final String NOT_USABLE_MESSAGE = "选的模板不存在，或者不是这个栏目能用的，请刷新页面重新选";

    private final SiteTemplateStore store;
    private final TemplateService templateService;
    private final CategoryMapper categoryMapper;
    private final BuiltInCategoryTypes builtInTypes;

    public CategoryTemplates(SiteTemplateStore store, TemplateService templateService, CategoryMapper categoryMapper,
            BuiltInCategoryTypes builtInTypes) {
        this.store = store;
        this.templateService = templateService;
        this.categoryMapper = categoryMapper;
        this.builtInTypes = builtInTypes;
    }

    /** 栏目的某个位置放的是哪种模板：单页栏目的列表位置放的是单页模板 */
    public String kindOf(Category category, String slot) {
        boolean singlePage = builtInTypes.isSinglePage(category.getTypeCode());
        return singlePage && SiteTemplateStore.LIST.equals(slot) ? SiteTemplateStore.PAGE : slot;
    }

    /** 栏目的内容模板按哪个类型分：以前建的栏目没记类型的，按默认类型算 */
    public String typeOf(Category category) {
        return category.getTypeCode() == null ? BuiltInCategoryTypes.DEFAULT_CODE : category.getTypeCode();
    }

    /** 这个栏目有没有这个位置：单页栏目没有内容模板 */
    public boolean hasSlot(Category category, String slot) {
        return !(builtInTypes.isSinglePage(category.getTypeCode()) && SiteTemplateStore.DETAIL.equals(slot));
    }

    /**
     * 栏目某个位置用的模板文件，带站点文件夹；单页栏目的 DETAIL 返回 null。
     * 还没记过用哪个的（以前建的栏目）先把它原来按英文代号起名的文件改成新名字再记上；文件不在了照默认模板补一份。
     */
    public String file(Category category, String prefix, String slot) {
        if (!hasSlot(category, slot)) {
            return null;
        }
        String bound = bound(category, slot);
        if (bound == null) {
            bound = adoptLegacy(category, prefix, slot);
        }
        store.ensureFile(prefix + "/" + bound, store.defaultFor(kindOf(category, slot)));
        return prefix + "/" + bound;
    }

    /**
     * 保存栏目前定下它用哪两个模板，结果写回 category。category 里放的是表单选的（见 Category 的说明），
     * existing 是修改前的栏目，新建时为 null。选"单独建一套"时文件还没有就建：修改时照它原来用的模板复制，新建时照默认模板。
     */
    public void choose(Category category, Category existing, String prefix) {
        List<String> slots = List.of(SiteTemplateStore.LIST, SiteTemplateStore.DETAIL);
        // 先把选的现成模板都查一遍，有一个不能用就停下，免得已经给别的位置建了文件
        for (String slot : slots) {
            String choice = bound(category, slot);
            if (hasSlot(category, slot) && choice != null && !choice.isEmpty()
                    && !usable(category, slot, prefix, choice)) {
                throw new BusinessException(NOT_USABLE_MESSAGE);
            }
        }
        for (String slot : slots) {
            if (!hasSlot(category, slot)) {
                setBound(category, slot, null);
                continue;
            }
            String choice = bound(category, slot);
            if (choice == null && existing != null) {
                setBound(category, slot, bound(existing, slot));
            } else if (choice == null || choice.isEmpty()) {
                setBound(category, slot, prepareOwn(category, existing, prefix, slot));
            }
        }
    }

    /**
     * 新建下级栏目时定它用哪两个模板：模板和上级默认一样，表单里选了别的就用选的；
     * 下级栏目是单页时上级没有单页模板，照默认的单独建一套。
     * category 里放的是表单选的，空着（没选）就是用上级的
     */
    public void chooseChild(Category category, Category parent, String prefix) {
        for (String slot : List.of(SiteTemplateStore.LIST, SiteTemplateStore.DETAIL)) {
            if (!hasSlot(category, slot)) {
                setBound(category, slot, null);
                continue;
            }
            String choice = bound(category, slot);
            if (choice != null && !choice.isEmpty()) {
                if (!usable(category, slot, prefix, choice)) {
                    throw new BusinessException(NOT_USABLE_MESSAGE);
                }
                setBound(category, slot, choice);
            } else if (!kindOf(category, slot).equals(kindOf(parent, slot))) {
                // 下级栏目是单页、上级不是：上级没有单页模板可用，单独建一套
                setBound(category, slot, prepareOwn(category, null, prefix, slot));
            } else {
                // 用上级的：上级的模板文件还没落到实处的，先落实好
                String parentFile = file(parent, prefix, slot);
                setBound(category, slot, parentFile.substring(prefix.length() + 1));
            }
        }
    }

    /** "单独建一套"：文件还没有就建，修改时照栏目原来用的模板复制，新建时照默认模板。返回文件名 */
    private String prepareOwn(Category category, Category existing, String prefix, String slot) {
        String own = ownFile(category, slot);
        if (store.exists(prefix + "/" + own)) {
            return own;
        }
        String current = existing == null ? null : bound(existing, slot);
        if (existing != null && current == null) {
            // 以前建的栏目还没记过用哪个：它的模板还是按英文代号起名的老文件
            current = store.legacyCategoryFile(existing.getCode(), slot);
        }
        if (current != null && store.exists(prefix + "/" + current)) {
            store.write(prefix + "/" + own, store.read(prefix + "/" + current));
        } else {
            store.ensureFile(prefix + "/" + own, store.defaultFor(kindOf(category, slot)));
        }
        return own;
    }

    /** 这个位置能选的模板：同一种的（内容模板还要同类型），按文件名排好 */
    public List<CategoryTemplate> options(String prefix, String kind, String typeCode) {
        return store.categoryTemplates(prefix).stream()
                .filter(template -> template.kind().equals(kind))
                .filter(template -> !SiteTemplateStore.DETAIL.equals(kind) || template.typeCode().equals(typeCode))
                .toList();
    }

    /** 站点的全部栏目模板 */
    public List<CategoryTemplate> all(String prefix) {
        return store.categoryTemplates(prefix);
    }

    /** 用着这个模板文件（不带站点文件夹）的栏目 */
    public List<Category> usedBy(int siteId, String file) {
        List<Category> users = new ArrayList<>();
        for (Category category : categoryMapper.findBySite(siteId)) {
            if (file.equals(category.getListTemplate()) || file.equals(category.getDetailTemplate())) {
                users.add(category);
            }
        }
        return users;
    }

    /** 站点里这个栏目模板（文件名不带站点文件夹），不是栏目模板或者不存在返回 null */
    public CategoryTemplate find(String prefix, String file) {
        CategoryTemplate template = store.parseCategoryTemplate(file);
        return template != null && store.exists(prefix + "/" + file) ? template : null;
    }

    /** 新建一个栏目模板，照默认模板复制一份内容，返回文件名。typeCode 只有内容模板要 */
    public String create(String prefix, String kind, String typeCode, String name) {
        if (!List.of(SiteTemplateStore.LIST, SiteTemplateStore.DETAIL, SiteTemplateStore.PAGE).contains(kind)
                || SiteTemplateStore.DETAIL.equals(kind) && builtInTypes.find(typeCode) == null) {
            throw new BusinessException("请选要建哪种模板");
        }
        String file = newFile(prefix, kind, SiteTemplateStore.DETAIL.equals(kind) ? typeCode : null, name);
        store.write(prefix + "/" + file, store.readDefault(store.defaultFor(kind)));
        return file;
    }

    /** 复制一个栏目模板，新的和原来的同一种、同类型，返回新文件名 */
    public String copy(String prefix, String file, String name) {
        CategoryTemplate source = require(prefix, file);
        String copy = newFile(prefix, source.kind(), source.typeCode(), name);
        store.write(prefix + "/" + copy, store.read(prefix + "/" + file));
        return copy;
    }

    /** 栏目模板改名，用着它的栏目都换成新名字，返回新文件名 */
    public String rename(int siteId, String prefix, String file, String name) {
        CategoryTemplate source = require(prefix, file);
        String renamed = newFile(prefix, source.kind(), source.typeCode(), name);
        templateService.rename(prefix + "/" + file, prefix + "/" + renamed);
        categoryMapper.renameTemplate(siteId, file, renamed);
        return renamed;
    }

    /** 删除栏目模板。还有栏目在用时不能删 */
    public void delete(int siteId, String prefix, String file) {
        require(prefix, file);
        List<Category> users = usedBy(siteId, file);
        if (!users.isEmpty()) {
            throw new BusinessException("还有栏目在用这个模板（" + names(users) + "），请先在这些栏目里换成别的模板再删");
        }
        templateService.delete(prefix + "/" + file);
    }

    /** 栏目名字用顿号连起来 */
    public String names(List<Category> categories) {
        return String.join("、", categories.stream().map(Category::getName).toList());
    }

    /** 导入整站包时用：栏目记成包里说的模板（文件已经放好），没说的就用以前那种按英文代号起名的文件 */
    public void bindImported(Category category, String prefix, String listTemplate, String detailTemplate) {
        for (String slot : List.of(SiteTemplateStore.LIST, SiteTemplateStore.DETAIL)) {
            if (!hasSlot(category, slot)) {
                continue;
            }
            String chosen = SiteTemplateStore.LIST.equals(slot) ? listTemplate : detailTemplate;
            if (chosen != null && usable(category, slot, prefix, chosen)) {
                setBound(category, slot, chosen);
            } else if (store.exists(prefix + "/" + store.legacyCategoryFile(category.getCode(), slot))) {
                moveLegacy(category, prefix, slot);
            }
        }
        categoryMapper.updateTemplates(category);
    }

    private String adoptLegacy(Category category, String prefix, String slot) {
        String own = moveLegacy(category, prefix, slot);
        categoryMapper.updateTemplates(category);
        return own;
    }

    /** 以前按英文代号起名的模板文件改成"单独一套"的新名字（新名字已经有文件的照样盖掉），记在 category 上 */
    private String moveLegacy(Category category, String prefix, String slot) {
        String own = ownFile(category, slot);
        String legacy = prefix + "/" + store.legacyCategoryFile(category.getCode(), slot);
        if (store.exists(legacy)) {
            store.write(prefix + "/" + own, store.read(legacy));
            templateService.delete(legacy);
        }
        setBound(category, slot, own);
        return own;
    }

    private boolean usable(Category category, String slot, String prefix, String file) {
        CategoryTemplate template = find(prefix, file);
        if (template == null || !template.kind().equals(kindOf(category, slot))) {
            return false;
        }
        return !SiteTemplateStore.DETAIL.equals(slot) || template.typeCode().equals(typeOf(category));
    }

    /** "单独建一套"的文件名：名字就是栏目英文代号 */
    private String ownFile(Category category, String slot) {
        return store.categoryTemplateFile(kindOf(category, slot), typeOf(category), category.getCode());
    }

    private String newFile(String prefix, String kind, String typeCode, String input) {
        String name = input == null ? "" : input.trim();
        if (!SiteTemplateStore.isValidName(name)) {
            throw new BusinessException("模板名字只能用小写字母、数字和短横线，以字母或数字开头，最长 50 个字符，例如 news");
        }
        String file = store.categoryTemplateFile(kind, typeCode, name);
        if (store.exists(prefix + "/" + file)) {
            throw new BusinessException("已经有叫 " + name + " 的同种模板了，请换一个名字");
        }
        return file;
    }

    private CategoryTemplate require(String prefix, String file) {
        CategoryTemplate template = find(prefix, file);
        if (template == null) {
            throw new BusinessException("这个模板不存在，可能已被删除");
        }
        return template;
    }

    private String bound(Category category, String slot) {
        return SiteTemplateStore.LIST.equals(slot) ? category.getListTemplate() : category.getDetailTemplate();
    }

    private void setBound(Category category, String slot, String file) {
        if (SiteTemplateStore.LIST.equals(slot)) {
            category.setListTemplate(file);
        } else {
            category.setDetailTemplate(file);
        }
    }
}
