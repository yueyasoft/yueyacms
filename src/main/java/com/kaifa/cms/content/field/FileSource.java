package com.kaifa.cms.content.field;

import java.util.Set;

/**
 * 保存内容时，图片和附件的地址允许从哪儿来。两种：
 * 后台手动发布——图片（缩略图、图片字段、多张图片）本站上传的和外链都认；
 * 附件只认本站上传的，这条内容原来就存着的附件外链（发布接口发进来的）可以原样留着。
 * 发布接口——只认外链，也就是以 http:// 或 https:// 开头的完整网址，不往本站存文件。
 */
public final class FileSource {

    /** 外链地址最多多少个字符（数据库里存图片、附件地址的字段就这么长） */
    public static final int EXTERNAL_URL_MAX_LENGTH = 300;

    private static final FileSource EXTERNAL = new FileSource(true, Set.of());

    private final boolean externalOnly;
    private final Set<String> keptExternalUrls;

    private FileSource(boolean externalOnly, Set<String> keptExternalUrls) {
        this.externalOnly = externalOnly;
        this.keptExternalUrls = keptExternalUrls;
    }

    /** 后台手动发布。keptExternalUrls 是这条内容附件字段里原来就存着的外链地址，新内容传空的 */
    public static FileSource uploaded(Set<String> keptExternalUrls) {
        return new FileSource(false, Set.copyOf(keptExternalUrls));
    }

    /** 发布接口 */
    public static FileSource external() {
        return EXTERNAL;
    }

    /** 是不是只认外链 */
    public boolean isExternalOnly() {
        return externalOnly;
    }

    /** 这个外链地址是不是这条内容原来就存着的 */
    public boolean keeps(String url) {
        return keptExternalUrls.contains(url);
    }
}
