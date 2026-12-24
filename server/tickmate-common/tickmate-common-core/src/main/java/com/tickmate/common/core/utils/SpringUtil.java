package com.tickmate.common.core.utils;

import com.tickmate.common.core.constant.IntConst;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.ApplicationEvent;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Component;


/**
 * Spring Application工具类
 *
 * @author hguanchao
 */
@Slf4j
@Component
public class SpringUtil implements ApplicationContextAware {
    private static ApplicationContext context;

    /**
     * 注入 Spring 上下文，仅在首次赋值，避免多容器场景相互覆盖
     *
     * @param context Spring 应用上下文
     * @throws BeansException 注入失败时抛出
     */
    @Override
    public void setApplicationContext(@NonNull ApplicationContext context) throws BeansException {
        if (SpringUtil.context == null) {
            SpringUtil.context = context;
        }
    }

    /**
     * 获取bean对象
     *
     * @param clazz class类
     * @param <T>   泛型
     * @return bean对象
     */
    public static <T> T getBean(Class<T> clazz) {
        if (clazz == null || context == null) {
            return null;
        }
        return context.getBean(clazz);
    }

    /**
     * 获取bean对象
     *
     * @param beanId bean对象id
     * @param <T>    泛型
     * @return bean对象
     */
    public static <T> T getBean(String beanId) {
        if (beanId == null || context == null) {
            return null;
        }
        return (T) context.getBean(beanId);
    }

    /**
     * 获取bean对象
     *
     * @param beanName bean对象名称
     * @param <T>      泛型
     * @return bean对象
     */
    public static <T> T getBean(String beanName, Class<T> clazz) {
        if (null == beanName || beanName.trim().isEmpty()) {
            return null;
        }
        if (clazz == null || context == null) {
            return null;
        }
        return context.getBean(beanName, clazz);
    }

    /**
     * 获取上下文
     *
     * @return ApplicationContext
     */
    public static ApplicationContext getContext() {
        if (context == null) {
            return null;
        }
        return context;
    }

    /**
     * 获取ApplicationName
     */
    public static String getApplicationName() {
        return context == null ? null : context.getEnvironment().getProperty("spring.application.name");
    }


    /**
     * 获取spring.profiles.active
     */
    public static String getActiveProfile() {
        if (context == null) {
            return null;
        }
        String[] activeProfiles = context.getEnvironment().getActiveProfiles();
        return activeProfiles.length == IntConst.ZERO ? null : activeProfiles[IntConst.ZERO];
    }

    /**
     * 事件推送
     *
     * @param event 事件
     */
    public static void publishEvent(ApplicationEvent event) {
        if (context == null) {
            return;
        }
        try {
            context.publishEvent(event);
        } catch (Exception ex) {
            log.error(ex.getMessage());
        }
    }
}
