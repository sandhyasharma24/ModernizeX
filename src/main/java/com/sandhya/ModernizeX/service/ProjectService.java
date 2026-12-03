package com.sandhya.ModernizeX.service;

import com.sandhya.ModernizeX.dto.CreateProjectRequest;
import com.sandhya.ModernizeX.dto.ProjectResponse;
import com.sandhya.ModernizeX.entity.Project;
import com.sandhya.ModernizeX.exception.ResourceNotFoundException;
import com.sandhya.ModernizeX.repository.ProjectRepository;
import com.sandhya.ModernizeX.service.source.SourceWorkspaceManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final SourceWorkspaceManager workspaceManager;

    public ProjectService(ProjectRepository projectRepository) {
        this(projectRepository, null);
    }

    @Autowired
    public ProjectService(ProjectRepository projectRepository, SourceWorkspaceManager workspaceManager) {
        this.projectRepository = projectRepository;
        this.workspaceManager = workspaceManager;
    }

    @Transactional
    public ProjectResponse createProject(CreateProjectRequest request) {
        String branch = (request.sourceBranch() != null && !request.sourceBranch().isBlank())
                ? request.sourceBranch().trim()
                : null;
        Project project = Project.builder()
                .name(request.name())
                .description(request.description())
                .sourceType(request.sourceType())
                .sourceLocation(request.sourceLocation())
                .sourceBranch(branch)
                .build();

        Project savedProject = projectRepository.save(project);
        return ProjectResponse.fromEntity(savedProject);
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProjectById(Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
        return ProjectResponse.fromEntity(project);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAll().stream()
                .map(ProjectResponse::fromEntity)
                .toList();
    }

    @Transactional
    public ProjectResponse updateSourceLocation(Long id, String sourceLocation) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
        project.setSourceLocation(sourceLocation);
        return ProjectResponse.fromEntity(projectRepository.save(project));
    }

    @Transactional
    public void deleteProject(Long id) {
        if (!projectRepository.existsById(id)) {
            throw new ResourceNotFoundException("Project not found with id: " + id);
        }
        projectRepository.deleteById(id);
        if (workspaceManager != null) {
            workspaceManager.deleteProjectUploadQuietly(id);
        }
    }
}
