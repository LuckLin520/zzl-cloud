package com.zzl.geo.common;

import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 多语言名称选取工具（IP 查询的 mmdb names 与行政区划的 CSC translations 共用）。
 * <p>
 * CSC 译文的 key 为精确语言标签（如 zh-CN / pt-BR），语言优先级：
 * 精确语言 → 语言主干（zh-CN → zh，zh 反向补充 zh-CN/zh-TW）→ 英文。
 */
public final class LocalizedNames {

    private LocalizedNames() {
    }

    /**
     * 语言优先级：精确语言 → 语言主干（zh-CN → zh，zh 补充 zh-CN）→ 英文。
     */
    public static List<String> langPrefs(String lang) {
        List<String> prefs = new ArrayList<>(4);
        if (StringUtils.hasText(lang)) {
            String l = lang.trim().replace('_', '-');
            prefs.add(l);
            int dash = l.indexOf('-');
            if (dash > 0) {
                String base = l.substring(0, dash);
                if (!prefs.contains(base)) {
                    prefs.add(base);
                }
                // CSC 译文 key 为 zh-CN / zh-TW，只传 zh 时补充常见完整 key
                if ("zh".equals(base)) {
                    prefs.add("zh-CN");
                    prefs.add("zh-TW");
                }
            } else if ("zh".equals(l)) {
                prefs.add("zh-CN");
                prefs.add("zh-TW");
            }
        }
        if (!prefs.contains("en")) {
            prefs.add("en");
        }
        return prefs;
    }

    /** 按语言优先级从多语言 map 中取第一个有值的名，取不到返回 null */
    public static String pickName(Map<String, String> names, List<String> prefs) {
        if (names == null || names.isEmpty()) {
            return null;
        }
        for (String p : prefs) {
            String v = names.get(p);
            if (StringUtils.hasText(v)) {
                return v;
            }
        }
        return null;
    }

    /**
     * 行政区划接口的本地化名：按语言偏好取 CSC 译文，取不到回退英文名；
     * prefs 为 null（未传 lang）时返回 null，表示调用方不返回该字段。
     */
    public static String resolve(Map<String, String> translations, List<String> prefs, String fallbackName) {
        if (prefs == null) {
            return null;
        }
        String hit = pickName(translations, prefs);
        return hit != null ? hit : fallbackName;
    }
}
