package com.ggaek.codet.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "parsed_classes")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParsedClass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String className;

    @Column(nullable = false)
    private String packageName;

    @Column(nullable = false)
    private String type;

    private String modifiers;

    @Column(columnDefinition = "TEXT")
    private String sourceCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_id", nullable = false)
    private JavaFile file;

    @Builder.Default
    @OneToMany(mappedBy = "sourceClass", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ClassRelationship> outgoingRelations = new ArrayList<>();
}