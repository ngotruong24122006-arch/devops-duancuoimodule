package com.olp.courseservice.service;

import com.olp.common.web.exception.AppException;
import com.olp.common.web.security.AuthenticatedUser;
import com.olp.courseservice.domain.Course;

/** Quy tắc sở hữu: chỉ ADMIN hoặc giảng viên tạo khóa học mới được quản lý nội dung của nó. */
final class CoursePolicy {

    private CoursePolicy() {
    }

    static boolean canManage(AuthenticatedUser user, Course course) {
        return user != null && (user.isAdmin() || course.getInstructorId().equals(user.id()));
    }

    static void assertCanManage(AuthenticatedUser user, Course course) {
        if (!canManage(user, course)) {
            throw AppException.forbidden("Bạn không phải chủ sở hữu khóa học này");
        }
    }
}
