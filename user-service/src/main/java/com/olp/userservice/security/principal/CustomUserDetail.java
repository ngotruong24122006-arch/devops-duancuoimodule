package com.olp.userservice.security.principal;

import com.olp.userservice.constant.UserStatus;
import com.olp.userservice.entity.User;
import lombok.Builder;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Getter
@Builder
public class CustomUserDetail implements UserDetails {

    private final Long id;
    private final String username;
    private final String email;
    private final String password;
    private final UserStatus status;
    private final Collection<? extends GrantedAuthority> authorities;

    public static CustomUserDetail from(User user) {
        return CustomUserDetail.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .password(user.getPasswordHash())
                .status(user.getStatus())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())))
                .build();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /**
     * Luôn true để Spring không báo "tài khoản bị khóa" trước khi kiểm tra mật khẩu
     * (tránh lộ trạng thái tài khoản cho người không biết mật khẩu). AuthService tự kiểm tra status sau khi
     * mật khẩu đúng.
     */
    @Override
    public boolean isEnabled() {
        return true;
    }
}
