package com.olp.courseservice.repository;

import com.olp.courseservice.domain.Course;
import com.olp.courseservice.domain.CourseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {

    Page<Course> findByInstructorId(Long instructorId, Pageable pageable);

    boolean existsByCategoryId(Long categoryId);

    long countByInstructorIdAndStatus(Long instructorId, CourseStatus status);
}
