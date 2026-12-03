package com.sandhya.ModernizeX.controller;

import com.sandhya.ModernizeX.config.SecurityConfig;
import com.sandhya.ModernizeX.dto.CreateProjectRequest;
import com.sandhya.ModernizeX.dto.ProjectResponse;
import com.sandhya.ModernizeX.enums.SourceType;
import com.sandhya.ModernizeX.exception.GlobalExceptionHandler;
import com.sandhya.ModernizeX.exception.ResourceNotFoundException;
import com.sandhya.ModernizeX.service.ProjectService;
import com.sandhya.ModernizeX.service.source.ZipArchiveProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProjectController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@WithMockUser(roles = "ADMIN")
class ProjectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private ZipArchiveProvider zipArchiveProvider;

    @Test
    void createProject_withValidRequest_shouldReturn201Created() throws Exception {
        CreateProjectRequest request = new CreateProjectRequest(
                "Legacy Modernizer",
                "App modernization tool",
                SourceType.JAVA_SPRING,
                "https://github.com/example/legacy-app"
        );

        ProjectResponse response = new ProjectResponse(
                1L,
                "Legacy Modernizer",
                "App modernization tool",
                SourceType.JAVA_SPRING,
                "https://github.com/example/legacy-app",
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(projectService.createProject(any(CreateProjectRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.name").value("Legacy Modernizer"))
                .andExpect(jsonPath("$.sourceType").value("JAVA_SPRING"))
                .andExpect(jsonPath("$.sourceLocation").value("https://github.com/example/legacy-app"));
    }

    @Test
    void createProject_withInvalidRequest_shouldReturn400BadRequest() throws Exception {
        CreateProjectRequest invalidRequest = new CreateProjectRequest(
                "", // blank name
                "App description",
                null, // null source type
                "  " // blank source location
        );

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message", containsString("Name must not be blank")))
                .andExpect(jsonPath("$.message", containsString("Source type must not be null")))
                .andExpect(jsonPath("$.message", containsString("Source location must not be blank")));
    }

    @Test
    void getProjectById_whenProjectExists_shouldReturn200OK() throws Exception {
        ProjectResponse response = new ProjectResponse(
                1L,
                "Existing Project",
                "Description",
                SourceType.JAVA_SPRING,
                "/location",
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(projectService.getProjectById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/projects/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.name").value("Existing Project"));
    }

    @Test
    void getProjectById_whenProjectNotFound_shouldReturn404NotFound() throws Exception {
        when(projectService.getProjectById(99L))
                .thenThrow(new ResourceNotFoundException("Project not found with id: 99"));

        mockMvc.perform(get("/api/v1/projects/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Project not found with id: 99"));
    }

    @Test
    void getAllProjects_shouldReturnListOfProjects() throws Exception {
        ProjectResponse response = new ProjectResponse(
                1L,
                "Project 1",
                "Desc",
                SourceType.DOTNET,
                "loc",
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(projectService.getAllProjects()).thenReturn(List.of(response));

        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].name").value("Project 1"));
    }

    @Test
    void deleteProject_whenProjectExists_shouldReturn204NoContent() throws Exception {
        doNothing().when(projectService).deleteProject(1L);

        mockMvc.perform(delete("/api/v1/projects/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteProject_whenProjectNotFound_shouldReturn404NotFound() throws Exception {
        doThrow(new ResourceNotFoundException("Project not found with id: 99"))
                .when(projectService).deleteProject(99L);

        mockMvc.perform(delete("/api/v1/projects/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Project not found with id: 99"));
    }

    @Test
    void uploadSourceArchive_withValidZip_shouldUpdateSourceLocationAndReturn200() throws Exception {
        MockMultipartFile zipFile = new MockMultipartFile(
                "file", "repo.zip", "application/zip", new byte[]{1, 2, 3});
        ProjectResponse existing = new ProjectResponse(
                1L, "Zip Project", "Desc", SourceType.JAVA_SPRING, "zip://pending",
                LocalDateTime.now(), LocalDateTime.now());
        ProjectResponse updated = new ProjectResponse(
                1L, "Zip Project", "Desc", SourceType.JAVA_SPRING, "zip://project-1/source.zip",
                LocalDateTime.now(), LocalDateTime.now());

        when(projectService.getProjectById(1L)).thenReturn(existing);
        when(zipArchiveProvider.validateAndStoreUpload(eq(1L), any())).thenReturn("zip://project-1/source.zip");
        when(projectService.updateSourceLocation(1L, "zip://project-1/source.zip")).thenReturn(updated);

        mockMvc.perform(multipart("/api/v1/projects/1/source/upload").file(zipFile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceLocation").value("zip://project-1/source.zip"));
    }
}
