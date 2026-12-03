package com.sandhya.ModernizeX.controller;

import com.sandhya.ModernizeX.dto.CreateProjectRequest;
import com.sandhya.ModernizeX.dto.ProjectResponse;
import com.sandhya.ModernizeX.service.ProjectService;
import com.sandhya.ModernizeX.service.source.ZipArchiveProvider;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;
    private final ObjectProvider<ZipArchiveProvider> zipArchiveProvider;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
        this.zipArchiveProvider = null;
    }

    @Autowired
    public ProjectController(ProjectService projectService, ObjectProvider<ZipArchiveProvider> zipArchiveProvider) {
        this.projectService = projectService;
        this.zipArchiveProvider = zipArchiveProvider;
    }

    @PostMapping
    public ResponseEntity<ProjectResponse> createProject(@Valid @RequestBody CreateProjectRequest request) {
        ProjectResponse response = projectService.createProject(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponse>> getAllProjects() {
        List<ProjectResponse> responseList = projectService.getAllProjects();
        return ResponseEntity.ok(responseList);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponse> getProjectById(@PathVariable Long id) {
        ProjectResponse response = projectService.getProjectById(id);
        return ResponseEntity.ok(response);
    }

    @PostMapping(value = "/{id}/source/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProjectResponse> uploadSourceArchive(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        projectService.getProjectById(id);
        ZipArchiveProvider provider = (zipArchiveProvider != null) ? zipArchiveProvider.getIfAvailable() : null;
        if (provider == null) {
            throw new IllegalStateException("ZIP archive provider is not configured.");
        }
        String zipLocation = provider.validateAndStoreUpload(id, file);
        ProjectResponse updated = projectService.updateSourceLocation(id, zipLocation);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProject(@PathVariable Long id) {
        projectService.deleteProject(id);
        return ResponseEntity.noContent().build();
    }
}
