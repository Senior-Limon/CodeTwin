package com.ggaek.codet.repository;

import com.ggaek.codet.model.JavaFile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface JavaFileRepository extends JpaRepository<JavaFile, Long> {
    List<JavaFile> findByMicroserviceId(Long microserviceId);
}