package com.olp.userservice.dto.request;

public final class PasswordRules {

    public static final String REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$";
    public static final String MESSAGE = "Mật khẩu phải có chữ hoa, chữ thường và chữ số";

    private PasswordRules() {
    }
}
