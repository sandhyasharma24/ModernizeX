package com.sandhya.ModernizeX.service;

import com.sandhya.ModernizeX.dto.CreateProjectRequest;
import com.sandhya.ModernizeX.dto.ProjectResponse;
import com.sandhya.ModernizeX.entity.Project;
import com.sandhya.ModernizeX.enums.SourceType;
import com.sandhya.ModernizeX.exception.ResourceNotFoundException;
import com.sandhya.ModernizeX.repository.ProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @InjectMocks
    private ProjectService projectService;

    private Project sampleProject;

    @BeforeEach
    void setUp() {
        sampleProject = Project.builder()
                .id(1L)
                .name("Legacy Billing System")
                .description("Monolithic Java EE 7 billing API")
                .sourceType(SourceType.JAVA_EE)
                .sourceLocation("https://github.com/example/billing-legacy")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void createProject_shouldSaveAndReturnProjectResponse() {
        CreateProjectRequest request = new CreateProjectRequest(
                "Legacy Billing System",
                "Monolithic Java EE 7 billing API",
                SourceType.JAVA_EE,
                "https://github.com/example/billing-legacy"
        );

        when(projectRepository.save(any(Project.class))).thenReturn(sampleProject);

        ProjectResponse response = projectService.createProject(request);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Legacy Billing System");
        assertThat(response.sourceType()).isEqualTo(SourceType.JAVA_EE);
        verify(projectRepository).save(any(Project.class));
    }

    @Test
    void getProjectById_whenProjectExists_shouldReturnProjectResponse() {
        when(projectRepository.findById(1L)).thenReturn(Optional.of(sampleProject));

        ProjectResponse response = projectService.getProjectById(1L);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Legacy Billing System");
        verify(projectRepository).findById(1L);
    }

    @Test
    void getProjectById_whenProjectDoesNotExist_shouldThrowResourceNotFoundException() {
        when(projectRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.getProjectById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Project not found with id: 99");
        verify(projectRepository).findById(99L);
    }

    @Test
    void getAllProjects_shouldReturnListOfProjectResponses() {
        when(projectRepository.findAll()).thenReturn(List.of(sampleProject));

        List<ProjectResponse> projects = projectService.getAllProjects();

        assertThat(projects).hasSize(1);
        assertThat(projects.get(0).id()).isEqualTo(1L);
        verify(projectRepository).findAll();
    }

    @Test
    void deleteProject_whenProjectExists_shouldDeleteSuccessfully() {
        when(projectRepository.existsById(1L)).thenReturn(true);

        projectService.deleteProject(1L);

        verify(projectRepository).existsById(1L);
        verify(projectRepository).deleteById(1L);
    }

    @Test
    void deleteProject_whenProjectDoesNotExist_shouldThrowResourceNotFoundException() {
        when(projectRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> projectService.deleteProject(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Project not found with id: 99");

        verify(projectRepository).existsById(99L);
        verify(projectRepository, never()).deleteById(99L);
    }
}
