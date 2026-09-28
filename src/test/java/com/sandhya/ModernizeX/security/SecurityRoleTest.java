package com.sandhya.ModernizeX.security;

import com.sandhya.ModernizeX.config.SecurityConfig;
import com.sandhya.ModernizeX.controller.ProjectController;
import com.sandhya.ModernizeX.exception.GlobalExceptionHandler;
import com.sandhya.ModernizeX.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProjectController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class SecurityRoleTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    @Test
    @WithMockUser(roles = "VIEWER")
    void viewerRole_canGetProjects_butCannotDeleteProject() throws Exception {
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/projects/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminRole_canDeleteProject() throws Exception {
        mockMvc.perform(delete("/api/v1/projects/1"))
                .andExpect(status().isNoContent());
    }
}
