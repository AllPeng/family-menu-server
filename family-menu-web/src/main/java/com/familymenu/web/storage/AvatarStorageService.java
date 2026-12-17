package com.familymenu.web.storage;

import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * 头像文件存储服务：保存到本地上传目录，并返回可访问的地址。
 */
@Slf4j
@Service
public class AvatarStorageService {

    /**
     * 允许的图片扩展名
     */
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");

    /**
     * 单张头像最大尺寸：2MB
     */
    private static final long MAX_FILE_SIZE = 2L * 1024 * 1024;

    /**
     * 头像在存储目录下的子目录
     */
    private static final String AVATAR_SUB_DIR = "avatars";

    /**
     * 头像对外访问路径前缀
     */
    private static final String AVATAR_URL_PREFIX = "/uploads/avatars/";

    private final StorageProperties properties;

    public AvatarStorageService(StorageProperties properties) {
        this.properties = properties;
    }

    /**
     * 保存头像文件，返回相对于静态资源前缀的路径（如 /uploads/avatars/xxx.png）。
     *
     * @param file 上传的头像文件
     * @return 头像相对访问路径
     */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.FILE_EMPTY);
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ErrorCode.FILE_TOO_LARGE);
        }
        String extension = resolveExtension(file.getOriginalFilename());
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(ErrorCode.FILE_TYPE_NOT_ALLOWED);
        }
        String contentType = file.getContentType();
        if (StringUtils.hasText(contentType)
                && !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new BusinessException(ErrorCode.FILE_TYPE_NOT_ALLOWED);
        }
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        Path directory = resolveUploadRoot().resolve(AVATAR_SUB_DIR);
        try {
            Files.createDirectories(directory);
            Path target = directory.resolve(filename);
            file.transferTo(target.toFile());
        } catch (IOException ex) {
            log.error("保存头像文件失败: {}", ex.getClass().getSimpleName());
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED);
        }
        return AVATAR_URL_PREFIX + filename;
    }

    /**
     * 将相对存储路径转换为可访问的完整地址：优先使用配置的 publicBaseUrl，否则按当前请求域名拼接。
     *
     * @param relativePath 相对访问路径
     * @return 完整访问地址
     */
    public String toPublicUrl(String relativePath) {
        String baseUrl = properties.getPublicBaseUrl();
        if (StringUtils.hasText(baseUrl)) {
            String normalized = baseUrl.trim();
            while (normalized.endsWith("/")) {
                normalized = normalized.substring(0, normalized.length() - 1);
            }
            return normalized + relativePath;
        }
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path(relativePath)
                .toUriString();
    }

    /**
     * 解析上传根目录的绝对路径。
     */
    public Path resolveUploadRoot() {
        return Paths.get(properties.getUploadDir()).toAbsolutePath().normalize();
    }

    private String resolveExtension(String originalFilename) {
        if (!StringUtils.hasText(originalFilename)) {
            return "";
        }
        int index = originalFilename.lastIndexOf('.');
        if (index < 0 || index == originalFilename.length() - 1) {
            return "";
        }
        return originalFilename.substring(index + 1).toLowerCase(Locale.ROOT);
    }
}
