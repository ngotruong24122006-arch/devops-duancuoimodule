package com.olp.courseservice.repository;

import com.olp.courseservice.domain.Material;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaterialRepository extends JpaRepository<Material, Long> {

    List<Material> findByLessonIdOrderByIdAsc(Long lessonId);
}
