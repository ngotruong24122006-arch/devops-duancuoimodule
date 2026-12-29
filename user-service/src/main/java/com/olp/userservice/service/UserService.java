package com.olp.userservice.service;

import com.olp.common.web.api.PageResponse;
import com.olp.userservice.constant.Role;
import com.olp.userservice.constant.UserStatus;
import com.olp.userservice.dto.request.ChangePasswordRequest;
import com.olp.userservice.dto.request.CreateUserRequest;
import com.olp.userservice.dto.request.UpdateProfileRequest;
import com.olp.userservice.dto.response.UserContactResponse;
import com.olp.userservice.dto.response.UserResponse;

public interface UserService {

    UserResponse getById(Long id);

    UserResponse updateProfile(Long id, UpdateProfileRequest request);

    void changePassword(Long id, ChangePasswordRequest request);

    PageResponse<UserResponse> search(String q, Role role, UserStatus status, int page, int size);

    UserResponse create(CreateUserRequest request);

    UserResponse updateRole(Long actorId, Long id, Role role);

    UserResponse updateStatus(Long actorId, Long id, UserStatus status);

    /** Thông tin tối thiểu cho service nội bộ (notification). */
    UserContactResponse contact(Long id);
}
