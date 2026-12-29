package com.olp.common.web.security;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Cấu hình bảo mật dùng chung. {@code olp.security.internal-secret} bắt buộc, lấy từ biến môi trường. */
@Validated
@ConfigurationProperties(prefix = "olp.security")
public class OlpSecurityProperties {

    /** Secret nội bộ gateway đóng dấu vào mỗi request; service con chỉ tin header khi secret khớp. */
    @NotBlank
    private String internalSecret;

    public String getInternalSecret() {
        return internalSecret;
    }

    public void setInternalSecret(String internalSecret) {
        this.internalSecret = internalSecret;
    }
}
