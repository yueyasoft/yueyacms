package com.kaifa.cms.api;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kaifa.cms.content.category.Category;
import com.kaifa.cms.content.item.Content;
import com.kaifa.cms.content.item.ContentInput;
import com.kaifa.cms.content.item.ContentService;
import com.kaifa.cms.front.FrontUrls;
import com.kaifa.cms.generate.ContentChange;
import com.kaifa.cms.generate.GenerateReport;
import com.kaifa.cms.generate.StaticGenerator;
import com.kaifa.cms.system.site.Site;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 发布接口：采集器之类的程序把一条内容提交到 /api/publish，程序用和后台内容表单相同的那段保存，
 * 所以检查必填项、过滤正文里的危险代码、建标签这些事都照做，对方只管提交。什么类型的栏目都是这一个地址。
 * 提交的参数和后台内容表单的一样（title、cover、tags、publishAt、field_字段代号……），另外多三样：
 * category 栏目的英文代号（必填）；status 写 draft 就只存成草稿，不写就是直接发布；
 * generate 写 false 就只入库、不马上生成页面（大批量提交时用，提交完到后台点一次生成）。
 * 图片、附件只收外链（完整网址），不往本站存文件。能提交哪些项目用 /api/fields 查（见 ApiInfoController）。
 * 成功返回 {"ok": true, "id": 内容编号, "url": 内容页的地址}。
 */
@RestController
public class PublishApiController {

    private static final String STATUS_DRAFT = "draft";

    private final ApiSite apiSite;
    private final ContentService contentService;
    private final StaticGenerator generator;
    private final FrontUrls urls;

    public PublishApiController(ApiSite apiSite, ContentService contentService, StaticGenerator generator,
            FrontUrls urls) {
        this.apiSite = apiSite;
        this.contentService = contentService;
        this.generator = generator;
        this.urls = urls;
    }

    @PostMapping("/api/publish")
    public Map<String, Object> publish(@RequestParam(defaultValue = "") String category,
            @RequestParam(defaultValue = "") String title,
            @RequestParam(defaultValue = "") String cover,
            @RequestParam(defaultValue = "") String author,
            @RequestParam(defaultValue = "") String subtitle,
            @RequestParam(defaultValue = "") String keywords,
            @RequestParam(defaultValue = "") String description,
            @RequestParam(defaultValue = "") String source,
            @RequestParam(defaultValue = "") String sourceUrl,
            @RequestParam(defaultValue = "") String publishAt,
            @RequestParam(defaultValue = "false") boolean recommend,
            @RequestParam(defaultValue = "false") boolean headline,
            @RequestParam(defaultValue = "false") boolean top,
            @RequestParam(defaultValue = "0") int sort,
            @RequestParam(defaultValue = "") String tags,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "true") boolean generate,
            @RequestParam Map<String, String> parameters, HttpServletRequest request) {
        Site site = apiSite.require(request);
        Category target = apiSite.requireCategory(site, category);
        Content content = new Content();
        content.setTitle(title);
        content.setCover(cover);
        content.setAuthor(author);
        content.setSubtitle(subtitle);
        content.setKeywords(keywords);
        content.setDescription(description);
        content.setSource(source);
        content.setSourceUrl(sourceUrl);
        content.setRecommend(recommend);
        content.setHeadline(headline);
        content.setTop(top);
        content.setSort(sort);
        content.setPublishAt(ContentInput.parseTime(publishAt));
        boolean publish = !STATUS_DRAFT.equals(status.trim());
        contentService.saveFromApi(target, content, ContentInput.rawFields(parameters), tags, publish);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", true);
        result.put("id", content.getId());
        result.put("url", urls.contentOf(target.getContentFolder(), content.getId()));
        if (publish && generate) {
            ContentChange change = generator.watch(target);
            generator.track(change, content.getId());
            GenerateReport report = generator.contentChanged(change);
            if (report.hasErrors()) {
                // 内容已经存好了，只是页面没生成出来，照样算成功，把原因带回去
                result.put("generateError", report.errorSummary());
            }
        }
        return result;
    }
}
