package com.example.pitchmateserver.common.storage;

import com.example.pitchmateserver.common.exception.BusinessException;
import com.example.pitchmateserver.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * 업로드 파일(영상, 썸네일, 프로필 이미지)을 서버 로컬 디스크에 저장한다.
 * 저장된 파일은 {@code /uploads/{파일명}} 경로로 제공된다 (WebConfig 참고).
 */
@Slf4j
@Service
public class LocalStorageService {

    public static final String URL_PREFIX = "/uploads/";

    private final Path uploadDir;

    public LocalStorageService(@Value("${file.upload-dir:uploads}") String uploadDir) {
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadDir);
        } catch (IOException e) {
            throw new IllegalStateException("업로드 디렉터리를 만들 수 없습니다: " + this.uploadDir, e);
        }
    }

    public String uploadFile(MultipartFile file) {
        String filename = UUID.randomUUID() + getExtension(file.getOriginalFilename());
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, uploadDir.resolve(filename));
        } catch (IOException e) {
            log.error("파일 저장 실패: {}", e.getMessage());
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED);
        }
        return toPublicUrl(filename);
    }

    public String uploadBytes(byte[] bytes, String extension) {
        String filename = UUID.randomUUID() + extension;
        try {
            Files.write(uploadDir.resolve(filename), bytes);
        } catch (IOException e) {
            log.error("파일 저장 실패: {}", e.getMessage());
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED);
        }
        return toPublicUrl(filename);
    }

    public void deleteFile(String publicUrl) {
        if (publicUrl == null) return;
        String filename = publicUrl.substring(publicUrl.lastIndexOf('/') + 1);
        Path target = uploadDir.resolve(filename).normalize();
        if (!target.getParent().equals(uploadDir)) {
            log.warn("업로드 디렉터리 밖의 파일 삭제 시도 무시: {}", publicUrl);
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("파일 삭제 실패 (무시): {}", e.getMessage());
        }
    }

    private String toPublicUrl(String filename) {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path(URL_PREFIX)
                .path(filename)
                .toUriString();
    }

    private String getExtension(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) return "";
        String ext = originalFilename.substring(originalFilename.lastIndexOf('.'));
        return ext.matches("\\.[A-Za-z0-9]{1,10}") ? ext.toLowerCase() : "";
    }
}
