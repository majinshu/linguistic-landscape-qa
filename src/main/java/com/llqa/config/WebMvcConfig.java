package com.llqa.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;
import org.springframework.web.servlet.i18n.SessionLocaleResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.LocaleResolver;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${lingvis.upload-dir:./uploads}")
    private String uploadDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        System.out.println("[配置] 添加静态资源处理器，上传目录: " + uploadDir);
        Path base = Paths.get(uploadDir).toAbsolutePath().normalize();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + base + "/");
        // /culture/**：先查 classpath，再查项目源码目录（导出工具会写到 src/main/resources/static/culture/）
        registry.addResourceHandler("/culture/**")
                .addResourceLocations("classpath:/static/culture/", "file:./src/main/resources/static/culture/");
        System.out.println("[配置] 静态资源处理器添加成功");
    }

    @Bean
    public LocaleResolver localeResolver() {
        System.out.println("[配置] 配置区域解析器，默认语言: 中文");
        SessionLocaleResolver resolver = new SessionLocaleResolver();
        resolver.setDefaultLocale(Locale.SIMPLIFIED_CHINESE);
        System.out.println("[配置] 区域解析器配置成功");
        return resolver;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        System.out.println("[配置] 添加区域更改拦截器");
        LocaleChangeInterceptor interceptor = new LocaleChangeInterceptor();
        interceptor.setParamName("lang");
        registry.addInterceptor(interceptor);
        System.out.println("[配置] 区域更改拦截器添加成功");
    }
}
