package com.ggaek.codet.controller;

import com.ggaek.codet.dto.GraphDTO;
import com.ggaek.codet.model.*;
import com.ggaek.codet.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.*;

@Controller
@RequiredArgsConstructor
@Slf4j
public class ProjectViewController {

    private final ProjectRepository projectRepository;
    private final MicroserviceRepository microserviceRepository;
    private final ServiceRelationshipRepository serviceRelationshipRepository;
    private final ParsedClassRepository parsedClassRepository;
    private final ClassRelationshipRepository classRelationshipRepository;

    @GetMapping("/project/{id}")
    public String projectOverview(@PathVariable Long id, Model model) {
        Project project = projectRepository.findById(id).orElseThrow();

        if (project.getProjectType() == Microservice.ProjectType.MONOLITH) {
            List<Microservice> services = microserviceRepository.findByProjectId(project.getId());
            if (services.isEmpty()) return "error";

            Microservice service = services.get(0);
            GraphDTO graph = buildClassGraph(service);

            model.addAttribute("project", project);
            model.addAttribute("service", service);
            model.addAttribute("nodes", graph.getNodes());
            model.addAttribute("edges", graph.getEdges());
            return "service-classes";
        } else {
            List<Microservice> services = microserviceRepository.findByProjectId(project.getId());
            if (services.isEmpty()) return "error";

            GraphDTO graph = buildServiceGraph(project);

            model.addAttribute("project", project);
            model.addAttribute("nodes", graph.getNodes());
            model.addAttribute("edges", graph.getEdges());
            return "project-overview";
        }
    }

    @GetMapping("/project/{projectId}/service/{serviceId}")
    public String serviceClasses(@PathVariable Long projectId, @PathVariable Long serviceId, Model model) {
        Project project = projectRepository.findById(projectId).orElseThrow();
        Microservice service = microserviceRepository.findById(serviceId).orElseThrow();
        GraphDTO graph = buildClassGraph(service);

        model.addAttribute("project", project);
        model.addAttribute("service", service);
        model.addAttribute("nodes", graph.getNodes());
        model.addAttribute("edges", graph.getEdges());
        return "service-classes";
    }

    @GetMapping("/project/{projectId}/class/{classId}")
    public String classCode(@PathVariable Long projectId, @PathVariable Long classId, Model model) {
        Project project = projectRepository.findById(projectId).orElseThrow();
        ParsedClass parsedClass = parsedClassRepository.findById(classId).orElseThrow();

        model.addAttribute("project", project);
        model.addAttribute("parsedClass", parsedClass);
        return "class-code";
    }

    private GraphDTO buildServiceGraph(Project project) {
        List<GraphDTO.NodeDTO> nodes = new ArrayList<>();
        List<GraphDTO.EdgeDTO> edges = new ArrayList<>();

        List<Microservice> services = microserviceRepository.findByProjectId(project.getId());

        for (Microservice s : services) {
            String url = "/project/" + project.getId() + "/service/" + s.getId();
            nodes.add(GraphDTO.NodeDTO.builder()
                    .id(s.getId())
                    .label(s.getName())
                    .type(s.getProjectType().name().toLowerCase())
                    .category(classifyService(s.getName()))
                    .url(url)
                    .build());
        }

        List<ServiceRelationship> rels = serviceRelationshipRepository.findBySourceServiceProjectId(project.getId());

        // Группируем связи по паре узлов — одна линия на пару
        Map<String, List<String>> grouped = new LinkedHashMap<>();
        for (ServiceRelationship r : rels) {
            String key = r.getSourceService().getId() + "->" + r.getTargetService().getId();
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(r.getRelationType());
        }

        for (Map.Entry<String, List<String>> entry : grouped.entrySet()) {
            String[] parts = entry.getKey().split("->");
            Long from = Long.parseLong(parts[0]);
            Long to = Long.parseLong(parts[1]);
            String combinedType = String.join("+", entry.getValue());

            edges.add(GraphDTO.EdgeDTO.builder()
                    .from(from)
                    .to(to)
                    .label(combinedType)
                    .type(entry.getValue().get(0).toLowerCase())
                    .build());
        }

        log.info("Service graph: {} nodes, {} unique edges (from {} raw)",
                nodes.size(), edges.size(), rels.size());

        return GraphDTO.builder().nodes(nodes).edges(edges).build();
    }

    private GraphDTO buildClassGraph(Microservice service) {
        List<GraphDTO.NodeDTO> nodes = new ArrayList<>();
        List<GraphDTO.EdgeDTO> edges = new ArrayList<>();

        List<ParsedClass> classes = parsedClassRepository.findByMicroserviceId(service.getId());

        for (ParsedClass c : classes) {
            String category = classifyClass(c.getClassName(), c.getSourceCode());
            nodes.add(GraphDTO.NodeDTO.builder()
                    .id(c.getId())
                    .label(c.getClassName())
                    .type(c.getType())
                    .category(category)
                    .parent(service.getId())
                    .url("/project/" + service.getProject().getId() + "/class/" + c.getId())
                    .build());
        }

        // Собираем все связи и группируем по паре
        List<ClassRelationship> allRels = new ArrayList<>();
        for (ParsedClass source : classes) {
            allRels.addAll(classRelationshipRepository.findBySourceClassId(source.getId()));
        }

        Map<String, List<String>> grouped = new LinkedHashMap<>();
        for (ClassRelationship r : allRels) {
            String key = r.getSourceClass().getId() + "->" + r.getTargetClass().getId();
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(r.getRelationType());
        }

        for (Map.Entry<String, List<String>> entry : grouped.entrySet()) {
            String[] parts = entry.getKey().split("->");
            Long from = Long.parseLong(parts[0]);
            Long to = Long.parseLong(parts[1]);
            String combinedType = String.join("+", entry.getValue());

            edges.add(GraphDTO.EdgeDTO.builder()
                    .from(from)
                    .to(to)
                    .label(combinedType)
                    .type(entry.getValue().get(0).toLowerCase())
                    .build());
        }

        log.info("Class graph: {} nodes, {} unique edges (from {} raw)",
                nodes.size(), edges.size(), allRels.size());

        return GraphDTO.builder().nodes(nodes).edges(edges).build();
    }

    private String classifyService(String name) {
        if (name == null) return "core";
        String lower = name.toLowerCase();
        if (lower.contains("gateway")) return "gateway";
        if (lower.contains("payment") || lower.contains("notification") || lower.contains("mail")) return "support";
        return "core";
    }

    private String classifyClass(String className, String sourceCode) {
        if (className == null) return "default";

        if (className.endsWith("Controller") || className.endsWith("Resource")) return "controller";
        if (className.endsWith("Service") || className.endsWith("ServiceImpl")) return "service";
        if (className.endsWith("Repository") || className.endsWith("Dao")) return "repository";
        if (className.endsWith("Dto") || className.endsWith("DTO") ||
            className.endsWith("Request") || className.endsWith("Response") ||
            className.endsWith("Vo") || className.endsWith("Record")) return "dto";
        if (className.endsWith("Exception") || className.endsWith("Error")) return "exception";
        if (className.endsWith("Config") || className.endsWith("Configuration")) return "config";
        if (className.endsWith("Entity") || className.endsWith("Model")) return "entity";
        if (className.endsWith("Mapper") || className.endsWith("Converter")) return "mapper";
        if (className.endsWith("Filter") || className.endsWith("Interceptor")) return "filter";
        if (className.endsWith("Event") || className.endsWith("Listener") || className.endsWith("Consumer") || className.endsWith("Producer")) return "event";
        if (className.endsWith("Test") || className.endsWith("Tests")) return "test";

        if (sourceCode != null) {
            if (sourceCode.contains("@RestController") || sourceCode.contains("@Controller")) return "controller";
            if (sourceCode.contains("@Service")) return "service";
            if (sourceCode.contains("@Repository")) return "repository";
            if (sourceCode.contains("@Configuration") || sourceCode.contains("@Bean")) return "config";
            if (sourceCode.contains("@Entity") || sourceCode.contains("@Table")) return "entity";
        }

        return "default";
    }
}