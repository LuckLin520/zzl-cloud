package com.zzl.commonbase.utils;

import java.util.List;

public class PathUtils {
    /**
     * 判断是否为排除的路径
     */
    public static boolean isExcludePath(List<String> urlList, String path, boolean isRemoveFirst) {
        if (isRemoveFirst){
            path = removeFirstLevel(path);
        }
        String finalPath = path;
        return urlList.stream().anyMatch(pattern -> {
            if (pattern.endsWith("/**")) {
                String prefix = pattern.substring(0, pattern.length() - 3);
                return finalPath.startsWith(prefix);
            }
            return pattern.equals(finalPath);
        });
    }

    /**
     * 截取字符串路径，去除第一级目录
     */
    private static String removeFirstLevel(String path) {
        if (path == null || path.isEmpty()) {
            return path; // 如果路径为空或为空字符串，直接返回
        }
        path = path.startsWith("/") ? path.substring(1) : path;
        int index = path.indexOf('/');
        if (index == -1) {
            return "/";
        }
        return path.substring(index);
    }
}
