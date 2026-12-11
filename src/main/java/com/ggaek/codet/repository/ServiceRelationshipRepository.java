package com.ggaek.codet.repository;

import com.ggaek.codet.model.ServiceRelationship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ServiceRelationshipRepository extends JpaRepository<ServiceRelationship, Long> {
    List<ServiceRelationship> findBySourceServiceId(Long serviceId);

    @Query("SELECT sr FROM ServiceRelationship sr WHERE sr.sourceService.project.id = :projectId")
    List<ServiceRelationship> findBySourceServiceProjectId(@Param("projectId") Long projectId);
}