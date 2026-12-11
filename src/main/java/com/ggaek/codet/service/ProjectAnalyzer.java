package com.ggaek.codet.service;

import com.ggaek.codet.model.*;
import com.ggaek.codet.repository.*;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProjectAnalyzer {

    private final ProjectRepository projectRepository;
    private final MicroserviceRepository microserviceRepository;
    private final JavaFileRepository javaFileRepository;
    private final ParsedClassRepository parsedClassRepository;
    private final ClassRelationshipRepository classRelationshipRepository;
    private final ServiceRelationshipRepository serviceRelationshipRepository;
    private final UserRepository userRepository;

    private static final String UPLOAD_ROOT = "uploads";
    private static final int MIN_JAVA_FILES = 4;

    @Transactional
    public Project analyze(String email, String projectName, MultipartFile file) throws IOException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        validateFile(file);

        Path projectDir = prepareProjectDir(email, projectName);
        int javaFileCount = extractZip(file, projectDir);

        if (javaFileCount < MIN_JAVA_FILES) {
            deleteDirectory(projectDir);
            throw new RuntimeException("Project must contain at least " + MIN_JAVA_FILES + " Java files. Found: " + javaFileCount);
        }

        List<Path> serviceRoots = findServiceRoots(projectDir);
        Microservice.ProjectType projectType = serviceRoots.size() > 1
                ? Microservice.ProjectType.MICROSERVICE
                : Microservice.ProjectType.MONOLITH;

        log.info("=== ANALYSIS START ===");
        log.info("Found {} service roots, project type: {}", serviceRoots.size(), projectType);

        Project project = Project.builder()
                .name(projectName)
                .storagePath(projectDir.toString())
                .projectType(projectType)
                .user(user)
                .build();
        project = projectRepository.save(project);

        if (projectType == Microservice.ProjectType.MICROSERVICE) {
            analyzeMicroservices(project, serviceRoots);
        } else {
            analyzeMonolith(project, serviceRoots.get(0));
        }

        log.info("=== ANALYSIS COMPLETE ===");
        return project;
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty() || !file.getOriginalFilename().toLowerCase().endsWith(".zip")) {
            throw new RuntimeException("Only .zip files are accepted");
        }
        if (file.getSize() > 50 * 1024 * 1024) {
            throw new RuntimeException("File is too large. Maximum size is 50 MB");
        }
    }

    private Path prepareProjectDir(String email, String projectName) throws IOException {
        Path userDir = Paths.get(UPLOAD_ROOT, email);
        Files.createDirectories(userDir);
        Path projectDir = userDir.resolve(projectName);
        if (Files.exists(projectDir)) {
            throw new RuntimeException("Project with this name already exists");
        }
        return projectDir;
    }

    private int extractZip(MultipartFile file, Path targetDir) throws IOException {
        int javaCount = 0;
        Files.createDirectories(targetDir);

        try (ZipInputStream zis = new ZipInputStream(file.getInputStream())) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                Path entryPath = targetDir.resolve(entry.getName()).normalize();
                if (!entryPath.startsWith(targetDir)) {
                    throw new IOException("Invalid zip entry: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(entryPath);
                } else {
                    Files.createDirectories(entryPath.getParent());
                    Files.copy(zis, entryPath);
                    if (entry.getName().toLowerCase().endsWith(".java")) {
                        javaCount++;
                    }
                }
                zis.closeEntry();
            }
        }
        return javaCount;
    }

    private List<Path> findServiceRoots(Path projectDir) throws IOException {
        List<Path> roots = new ArrayList<>();

        Files.walk(projectDir, 4)
                .filter(Files::isDirectory)
                .filter(dir -> !dir.equals(projectDir))
                .filter(dir -> {
                    try {
                        return Files.exists(dir.resolve("pom.xml")) ||
                               Files.exists(dir.resolve("build.gradle")) ||
                               Files.exists(dir.resolve("build.gradle.kts")) ||
                               Files.exists(dir.resolve("package.json")) ||
                               (Files.exists(dir.resolve("src")) && Files.exists(dir.resolve("src/main/java")));
                    } catch (Exception e) {
                        return false;
                    }
                })
                .forEach(roots::add);

        roots.removeIf(child -> roots.stream()
                .anyMatch(parent -> !parent.equals(child) && child.startsWith(parent)));

        if (roots.isEmpty()) {
            roots.add(projectDir);
        }

        return roots;
    }

    private void analyzeMonolith(Project project, Path serviceRoot) throws IOException {
        Microservice service = Microservice.builder()
                .name(project.getName())
                .technology(detectTechnology(serviceRoot))
                .language("java")
                .projectType(Microservice.ProjectType.MONOLITH)
                .project(project)
                .build();
        service = microserviceRepository.save(service);

        List<Path> javaFiles = findJavaFiles(serviceRoot);
        log.info("Monolith: found {} Java files", javaFiles.size());

        for (Path javaFile : javaFiles) {
            processJavaFile(service, javaFile, serviceRoot);
        }

        int relationships = detectClassRelationships(service);
        log.info("Monolith: created {} class relationships", relationships);
    }

    private void analyzeMicroservices(Project project, List<Path> serviceRoots) throws IOException {
        List<Microservice> createdServices = new ArrayList<>();

        for (Path serviceRoot : serviceRoots) {
            String serviceName = serviceRoot.getFileName().toString();
            Microservice service = Microservice.builder()
                    .name(serviceName)
                    .technology(detectTechnology(serviceRoot))
                    .language("java")
                    .projectType(Microservice.ProjectType.MICROSERVICE)
                    .project(project)
                    .build();
            service = microserviceRepository.save(service);
            createdServices.add(service);

            List<Path> javaFiles = findJavaFiles(serviceRoot);
            log.info("Service '{}': found {} Java files", serviceName, javaFiles.size());

            for (Path javaFile : javaFiles) {
                processJavaFile(service, javaFile, serviceRoot);
            }
        }

        for (Microservice service : createdServices) {
            int rels = detectClassRelationships(service);
            log.info("Service '{}': created {} class relationships", service.getName(), rels);
        }

        int serviceRels = detectServiceRelationships(project, createdServices);
        log.info("Created {} service relationships", serviceRels);
    }

    private String detectTechnology(Path serviceRoot) {
        if (Files.exists(serviceRoot.resolve("pom.xml"))) return "maven";
        if (Files.exists(serviceRoot.resolve("build.gradle"))) return "gradle";
        return "java";
    }

    private List<Path> findJavaFiles(Path root) throws IOException {
        List<Path> files = new ArrayList<>();
        Files.walk(root)
                .filter(p -> p.toString().toLowerCase().endsWith(".java"))
                .forEach(files::add);
        return files;
    }

    private void processJavaFile(Microservice service, Path javaFile, Path root) throws IOException {
        String sourceCode = Files.readString(javaFile);
        String relativePath = root.relativize(javaFile).toString();

        JavaFile file = JavaFile.builder()
                .fileName(javaFile.getFileName().toString())
                .relativePath(relativePath)
                .sourceCode(sourceCode)
                .microservice(service)
                .build();
        file = javaFileRepository.save(file);

        parseJavaSource(file, sourceCode);
    }

    private void parseJavaSource(JavaFile file, String sourceCode) {
        JavaParser parser = new JavaParser();
        ParseResult<CompilationUnit> result = parser.parse(sourceCode);

        if (result.isSuccessful() && result.getResult().isPresent()) {
            CompilationUnit cu = result.getResult().get();
            String packageName = cu.getPackageDeclaration()
                    .map(pd -> pd.getNameAsString())
                    .orElse("");

            cu.findAll(TypeDeclaration.class).forEach(type -> {
                String source = type.toString();
                ParsedClass parsedClass = ParsedClass.builder()
                        .className(type.getNameAsString())
                        .packageName(packageName)
                        .type(getType(type))
                        .modifiers(type.getModifiers().toString())
                        .sourceCode(source)
                        .file(file)
                        .build();
                parsedClassRepository.save(parsedClass);
            });
        }
    }

    private String getType(TypeDeclaration<?> type) {
        if (type instanceof ClassOrInterfaceDeclaration) {
            ClassOrInterfaceDeclaration coid = (ClassOrInterfaceDeclaration) type;
            return coid.isInterface() ? "interface" : "class";
        }
        if (type instanceof EnumDeclaration) return "enum";
        if (type instanceof AnnotationDeclaration) return "annotation";
        return "unknown";
    }

    private int detectClassRelationships(Microservice service) {
        List<ParsedClass> allClasses = parsedClassRepository.findByMicroserviceId(service.getId());

        log.info("Detecting relationships for {} classes in service '{}'", allClasses.size(), service.getName());

        int count = 0;
        for (ParsedClass source : allClasses) {
            if (source.getSourceCode() == null) continue;
            String code = source.getSourceCode();

            for (ParsedClass target : allClasses) {
                if (source.getId().equals(target.getId())) continue;

                String relationType = detectRelation(code, target.getClassName(), target.getPackageName());
                if (relationType != null) {
                    ClassRelationship rel = ClassRelationship.builder()
                            .sourceClass(source)
                            .targetClass(target)
                            .relationType(relationType)
                            .build();
                    classRelationshipRepository.save(rel);
                    count++;
                }
            }
        }

        return count;
    }

    private String detectRelation(String sourceCode, String targetClassName, String targetPackage) {
        if (sourceCode.matches("(?s).*\\bextends\\s+" + Pattern.quote(targetClassName) + "\\b.*")) {
            return "EXTENDS";
        }

        if (sourceCode.matches("(?s).*\\bimplements\\s+[^{]*\\b" + Pattern.quote(targetClassName) + "\\b.*")) {
            return "IMPLEMENTS";
        }

        if (sourceCode.contains("import " + targetPackage + "." + targetClassName + ";")) {
            return "USES";
        }

        if (sourceCode.matches("(?s).*\\b(private|public|protected)\\s+" + Pattern.quote(targetClassName) + "\\s+\\w+.*")) {
            return "USES";
        }

        if (sourceCode.matches("(?s).*\\(" + Pattern.quote(targetClassName) + "\\s+\\w+.*")) {
            return "USES";
        }

        if (sourceCode.matches("(?s).*<" + Pattern.quote(targetClassName) + ">.*")) {
            return "USES";
        }

        if (sourceCode.matches("(?s).*\\b" + Pattern.quote(targetClassName) + "\\s+\\w+\\s*[=;].*")) {
            return "USES";
        }

        return null;
    }

    private int detectServiceRelationships(Project project, List<Microservice> services) {
        List<ParsedClass> allClasses = parsedClassRepository.findByProjectId(project.getId());

        log.info("Detecting service relationships for {} classes across {} services",
                allClasses.size(), services.size());

        Map<Long, Long> classToService = new HashMap<>();
        for (Microservice s : services) {
            for (ParsedClass c : parsedClassRepository.findByMicroserviceId(s.getId())) {
                classToService.put(c.getId(), s.getId());
            }
        }

        int count = 0;
        Set<String> existingRels = new HashSet<>();

        List<ServiceRelationship> oldRels = serviceRelationshipRepository.findBySourceServiceProjectId(project.getId());
        if (!oldRels.isEmpty()) {
            serviceRelationshipRepository.deleteAll(oldRels);
            log.info("Deleted {} old service relationships", oldRels.size());
        }

        for (ParsedClass cls : allClasses) {
            if (cls.getSourceCode() == null) continue;
            String code = cls.getSourceCode();
            Long sourceServiceId = classToService.get(cls.getId());
            if (sourceServiceId == null) continue;

            for (Microservice targetService : services) {
                if (targetService.getId().equals(sourceServiceId)) continue;

                String targetName = targetService.getName();
                String relationType = detectServiceRelation(code, targetName);
                if (relationType != null) {
                    String key = sourceServiceId + "->" + targetService.getId() + ":" + relationType;
                    if (existingRels.contains(key)) continue;
                    existingRels.add(key);

                    Microservice sourceService = services.stream()
                            .filter(s -> s.getId().equals(sourceServiceId))
                            .findFirst()
                            .orElseThrow();

                    ServiceRelationship rel = ServiceRelationship.builder()
                            .sourceService(sourceService)
                            .targetService(targetService)
                            .relationType(relationType)
                            .details("Detected in " + cls.getClassName())
                            .build();
                    serviceRelationshipRepository.save(rel);
                    count++;
                    log.info("Service relationship: {} -> {} ({})",
                            sourceService.getName(), targetService.getName(), relationType);
                }
            }
        }

        return count;
    }

    private String detectServiceRelation(String code, String serviceName) {
        List<String> variants = new ArrayList<>();
        variants.add(serviceName);
        variants.add(serviceName.replace("-service", ""));
        variants.add(serviceName.replace("service", ""));
        variants.add(serviceName.replace("task(", "").replace(")", ""));
        variants.add(serviceName.replace("_", "-"));
        variants.add(serviceName.replace("-", "_"));
        variants.add(serviceName.toLowerCase());
        variants.add(serviceName.toUpperCase());

        if (code.contains("@FeignClient")) {
            for (String v : variants) {
                if (v.length() > 2 && code.contains(v)) {
                    return "FEIGN";
                }
            }
        }

        if (code.contains("RestTemplate") || code.contains("WebClient")) {
            for (String v : variants) {
                if (v.length() > 2 && code.contains(v)) {
                    return "REST";
                }
            }
        }

        if (code.contains("@KafkaListener") || code.contains("KafkaTemplate") ||
            code.contains("kafkaTemplate") || code.contains("@EnableKafka")) {
            return "KAFKA";
        }

        if (code.contains("@RabbitListener") || code.contains("RabbitTemplate") ||
            code.contains("rabbitTemplate")) {
            return "RABBITMQ";
        }

        if (code.toLowerCase().contains("grpc") || code.contains("ManagedChannel") ||
            code.contains("StreamObserver")) {
            return "GRPC";
        }

        for (String v : variants) {
            if (v.length() > 2 && (code.contains("http://" + v) || code.contains("https://" + v))) {
                return "REST";
            }
        }

        return null;
    }

    private void deleteDirectory(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        Files.walk(dir)
                .sorted(Comparator.reverseOrder())
                .map(Path::toFile)
                .forEach(File::delete);
    }
}