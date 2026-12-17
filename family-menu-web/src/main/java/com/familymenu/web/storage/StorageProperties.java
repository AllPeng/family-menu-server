package com.familymenu.web.storage;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 文件存储相关配置项（application.yml 中 storage 前缀）。
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "storage")
public class StorageProperties {

    /**
     * 本地存储根目录，默认项目运行目录下的 uploads
     */
    private String uploadDir = "./uploads";

    /**
     * 对外可访问的资源根地址（如 https://api.example.com）；为空时按当前请求域名生成
     */
    private String publicBaseUrl = "";
}
