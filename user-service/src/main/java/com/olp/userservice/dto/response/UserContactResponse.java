package com.olp.userservice.dto.response;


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
/** Thông tin tối thiểu notification-service cần để gửi email. */
public class UserContactResponse {
    private Long id;
    private String username;
    private String email;
    private String fullName;
}
