package com.ggaek.codet.repository;

import com.ggaek.codet.model.Microservice;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MicroserviceRepository extends JpaRepository<Microservice, Long> {
    List<Microservice> findByProjectId(Long projectId);
}