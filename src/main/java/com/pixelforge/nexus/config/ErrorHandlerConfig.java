package com.pixelforge.nexus.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Configuration
public class ErrorHandlerConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new FaviconInterceptor()).order(Ordered.HIGHEST_PRECEDENCE);
    }

    static class FaviconInterceptor implements HandlerInterceptor {
        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
            if ("/favicon.ico".equals(request.getRequestURI())) {
                response.setStatus(HttpStatus.NO_CONTENT.value());
                response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
                return false;
            }
            return true;
        }
    }
}
