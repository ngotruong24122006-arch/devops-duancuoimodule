package com.olp.common.web.security;

/** Tên header gateway dùng để chuyển danh tính đã xác thực sang service con. */
public final class SecurityHeaders {

    public static final String USER_ID = "X-Auth-User-Id";
    public static final String USERNAME = "X-Auth-Username";
    public static final String ROLES = "X-Auth-Roles";
    public static final String INTERNAL_SECRET = "X-Internal-Secret";

    private SecurityHeaders() {
    }
}
