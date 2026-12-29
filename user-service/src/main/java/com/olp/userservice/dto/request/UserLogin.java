package com.olp.userservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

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
/** username có thể là tên đăng nhập hoặc email. */
public class UserLogin {

    @NotBlank(message = "Username không được để trống")
    @Size(max = 255, message = "Username tối đa 255 ký tự")
    private String username;

    @NotBlank(message = "Password không được để trống")
    @Size(max = 72, message = "Password tối đa 72 ký tự")
    private String password;
}
