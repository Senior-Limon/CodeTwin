package com.ggaek.codet.repository;

import com.ggaek.codet.model.ClassRelationship;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClassRelationshipRepository extends JpaRepository<ClassRelationship, Long> {
    List<ClassRelationship> findBySourceClassId(Long classId);
}