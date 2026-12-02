package com.buguagaoshu.food.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * SPA 前端路由兜底。
 *
 * <p>背景：前端使用 Vue Router 的 history 模式，{@code /admin}、{@code /store/1} 这类路径
 * 在服务端并没有对应的静态文件。原实现依赖 {@link WebConfig} 里的
 * {@code ErrorPage(404 -> /index.html)} 转发，浏览器虽然能渲染，但 HTTP 状态码仍是 404，
 * 会让微信内置浏览器等 WebView、CDN 以及可用性监控把正常页面误判为坏链。
 *
 * <p>这里改为在静态资源解析阶段兜底：请求的文件不存在时，除 {@code /api}、{@code /h2-console}
 * 之外的路径统一返回 {@code index.html}（状态码 200），交给前端路由接管；
 * 后端接口与 H2 控制台保持原有行为，不受影响。
 */
@Configuration
public class SpaFallbackConfig implements WebMvcConfigurer {

    private static final Resource INDEX = new ClassPathResource("/static/index.html");

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        // 根路径直接给首页，避免把目录当成资源返回
                        if (resourcePath.isEmpty() || "/".equals(resourcePath)) {
                            return INDEX;
                        }
                        Resource requested = location.createRelative(resourcePath);
                        if (requested.exists() && requested.isReadable()) {
                            return requested;
                        }
                        // 接口与控制台不做前端路由兜底，保持 404 语义
                        if (resourcePath.startsWith("api/") || resourcePath.startsWith("h2-console")) {
                            return null;
                        }
                        return INDEX;
                    }
                });
    }
}
