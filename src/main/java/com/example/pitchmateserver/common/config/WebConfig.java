package com.example.pitchmateserver.common.config;

import com.example.pitchmateserver.common.storage.LocalStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    // 업로드된 파일을 /uploads/** 로 제공 (영상 재생, 썸네일/프로필 이미지 표시용)
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Paths.get(uploadDir).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler(LocalStorageService.URL_PREFIX + "**")
                .addResourceLocations(location);
    }
}
