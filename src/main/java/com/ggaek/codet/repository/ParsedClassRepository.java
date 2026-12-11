package com.ggaek.codet.repository;

import com.ggaek.codet.model.ParsedClass;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ParsedClassRepository extends JpaRepository<ParsedClass, Long> {
    List<ParsedClass> findByFileId(Long fileId);
    List<ParsedClass> findByPackageName(String packageName);

    @Query("SELECT pc FROM ParsedClass pc WHERE pc.file.microservice.id = :serviceId")
    List<ParsedClass> findByMicroserviceId(@Param("serviceId") Long serviceId);

    @Query("SELECT pc FROM ParsedClass pc WHERE pc.file.microservice.project.id = :projectId")
    List<ParsedClass> findByProjectId(@Param("projectId") Long projectId);
}