package com.olp.userservice.dto.response;

import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JWTResponse {
    private Long id;
    private String username;
    private String email;
    private Boolean enabled;
    private Collection<? extends GrantedAuthority> authorities;
    private String accessToken;
    private String refreshToken;
    @Builder.Default
    private String type = "Bearer";
    /** Thời hạn access token (giây). */
    private Long expiresIn;
}
