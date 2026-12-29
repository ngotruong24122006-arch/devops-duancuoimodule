package com.olp.notificationservice.client;

import com.olp.common.web.api.ApiResponse;
import com.olp.notificationservice.dto.UserContact;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service", contextId = "userClient")
public interface UserClient {

    @GetMapping("/internal/users/{id}/contact")
    ApiResponse<UserContact> contact(@PathVariable("id") Long id);
}
