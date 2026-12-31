package com.zzl.commonbase.utils;

import org.springframework.beans.BeanUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;


/**
 * Bean 工具
 *
 * @author Administrator
 * @date 2025/03/05
 */
public class BeanTool {

    /**
     * 将 source 的属性复制到 targetClass 的实例中，并返回该实例。
     *
     * @param source      源对象
     * @param targetClass 目标类的Class对象
     * @param <T>         目标类型
     * @return targetClass 的实例
     */
    public static <T> T copy(Object source, Class<T> targetClass) {
        if (source == null || targetClass == null) {
            return null;
        }
        T target = BeanUtils.instantiateClass(targetClass);
        BeanUtils.copyProperties(source, target);
        return target;
    }

    /**
     * 将 source 的属性复制到 target 对象中。
     *
     * @param source 源对象
     * @param target 目标对象
     */
    public static void copy(Object source, Object target) {
        if (source == null || target == null) {
            return;
        }
        BeanUtils.copyProperties(source, target);
    }

    /**
     * 将 source 集合中的每个元素复制到一个新的对象中，并将这些对象放入列表中返回。
     *
     * @param source 源集合
     * @param target 目标对象的Supplier
     * @param <S>    源类型
     * @param <T>    目标类型
     * @return 目标对象列表
     */
    public static <S, T> List<T> copyList(Collection<S> source, Supplier<T> target) {
        if (source == null || target == null) {
            return new ArrayList<>();
        }
        List<T> result = new ArrayList<>(source.size());
        for (S s : source) {
            T t = target.get();
            BeanUtils.copyProperties(s, t);
            result.add(t);
        }
        return result;
    }
}

