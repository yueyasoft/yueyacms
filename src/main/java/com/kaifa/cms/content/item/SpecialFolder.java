package com.kaifa.cms.content.item;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import net.sourceforge.pinyin4j.PinyinHelper;

/**
 * 专题内容的目录名和关键词的拆法（对标 WordPress 的文章别名：发布时自动生成，重名在后面加 2、3……，可以手动改）。
 * 专题页的网址是 /专题栏目/目录名/，目录名取第一个关键词的拼音首字母：和平精英 → hpjy。
 * 关键词是用逗号隔开的一串词；专题页按这些词到调用栏目里找标签或关键词相同的内容，比的时候用这里拆出来的词。
 */
public final class SpecialFolder {

    /** 目录名最长多少个字符（和网址里一段路径的长度上限一致，见 FrontUrls） */
    public static final int MAX_LENGTH = 50;
    /** 自动取的拼音首字母最多留多少个字符，剩下的位置留给重名时加在后面的数字 */
    private static final int INITIALS_MAX_LENGTH = 40;
    /** 目录名的规则：小写字母、数字，1 到 50 个字符 */
    private static final Pattern FOLDER = Pattern.compile("[a-z0-9]{1," + MAX_LENGTH + "}");

    private SpecialFolder() {
    }

    /** 手动填的目录名合不合规则 */
    public static boolean isValid(String folder) {
        return folder != null && FOLDER.matcher(folder).matches();
    }

    /**
     * 关键词拆成一个一个的词：中文逗号、英文逗号都算分隔，词里的空格去掉，空的、重复的不要。
     * 数据库里比关键词时也是这么处理的（见 ContentMapper.KEYWORD_SET），两边要一致
     */
    public static List<String> words(String keywords) {
        List<String> words = new ArrayList<>();
        if (keywords == null) {
            return words;
        }
        for (String part : keywords.split("[,，]")) {
            String word = part.replace(" ", "").trim();
            if (!word.isEmpty() && !words.contains(word)) {
                words.add(word);
            }
        }
        return words;
    }

    /**
     * 一个词的拼音首字母：汉字取拼音的第一个字母（多音字取常用的那个读音），字母、数字照原样（字母转成小写），
     * 别的符号丢掉；太长的截到 INITIALS_MAX_LENGTH。一个字母数字都取不出来返回空字符串
     */
    public static String initials(String word) {
        StringBuilder initials = new StringBuilder();
        for (int i = 0; i < word.length() && initials.length() < INITIALS_MAX_LENGTH; i++) {
            char c = word.charAt(i);
            if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9') {
                initials.append(c);
            } else if (c >= 'A' && c <= 'Z') {
                initials.append(Character.toLowerCase(c));
            } else {
                String[] pinyin = PinyinHelper.toHanyuPinyinStringArray(c);
                if (pinyin != null && pinyin.length > 0 && !pinyin[0].isEmpty()) {
                    initials.append(pinyin[0].charAt(0));
                }
            }
        }
        return initials.toString();
    }
}
