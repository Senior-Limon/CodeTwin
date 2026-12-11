package com.ggaek.codet.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "microservices")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Microservice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String technology;

    private String language;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProjectType projectType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Builder.Default
    @OneToMany(mappedBy = "microservice", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<JavaFile> files = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "sourceService", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ServiceRelationship> outgoingRelations = new ArrayList<>();

    public enum ProjectType {
        MONOLITH, MICROSERVICE
    }
}