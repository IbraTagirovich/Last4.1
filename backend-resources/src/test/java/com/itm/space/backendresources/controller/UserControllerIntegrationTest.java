package com.itm.space.backendresources.controller;

import com.itm.space.backendresources.BaseIntegrationTest;
import com.itm.space.backendresources.api.request.UserRequest;
import org.junit.jupiter.api.Test;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.GroupRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.mockito.Answers;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;

import javax.ws.rs.core.Response;
import java.net.URI;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserControllerIntegrationTest extends BaseIntegrationTest {

    @MockBean(answer = Answers.RETURNS_DEEP_STUBS)
    private Keycloak keycloak;

    @Test
    @WithMockUser(roles = "MODERATOR")
    void createUser_shouldReturn200_whenValidRequest() throws Exception {
        Response keycloakResponse = Response.created(URI.create("http://localhost/user/123")).build();
        when(keycloak.realm("ITM").users().create(any(UserRepresentation.class)))
                .thenReturn(keycloakResponse);

        UserRequest request = new UserRequest("john", "john@example.com", "secret12", "John", "Doe");
        mvc.perform(requestWithContent(post("/api/users"), request))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "MODERATOR")
    void createUser_shouldReturn400_whenValidationFails() throws Exception {
        UserRequest invalidRequest = new UserRequest("", "bad-email", "123", "", "");
        mvc.perform(requestWithContent(post("/api/users"), invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.username").exists())
                .andExpect(jsonPath("$.email").exists())
                .andExpect(jsonPath("$.password").exists())
                .andExpect(jsonPath("$.firstName").exists())
                .andExpect(jsonPath("$.lastName").exists());
    }

    @Test
    void createUser_shouldReturn401_whenMissingRole() throws Exception {
        UserRequest request = new UserRequest("john", "john@example.com", "secret12", "John", "Doe");
        mvc.perform(requestWithContent(post("/api/users"), request))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "MODERATOR")
    void getUserById_shouldReturnUserResponse() throws Exception {
        UUID userId = UUID.randomUUID();

        UserRepresentation userRep = new UserRepresentation();
        userRep.setEmail("john@example.com");
        userRep.setFirstName("John");
        userRep.setLastName("Doe");

        RoleRepresentation role = new RoleRepresentation();
        role.setName("MODERATOR");
        List<RoleRepresentation> roles = List.of(role);

        GroupRepresentation group = new GroupRepresentation();
        group.setName("admins");
        List<GroupRepresentation> groups = List.of(group);

        when(keycloak.realm("ITM").users().get(userId.toString()).toRepresentation())
                .thenReturn(userRep);
        when(keycloak.realm("ITM").users().get(userId.toString()).roles().getAll().getRealmMappings())
                .thenReturn(roles);
        when(keycloak.realm("ITM").users().get(userId.toString()).groups())
                .thenReturn(groups);

        mvc.perform(get("/api/users/{id}", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("john@example.com"))
                .andExpect(jsonPath("$.roles[0]").value("MODERATOR"))
                .andExpect(jsonPath("$.groups[0]").value("admins"));
    }

    @Test
    @WithMockUser(roles = "MODERATOR", username = "testuser")
    void hello_shouldReturnUsername() throws Exception {
        mvc.perform(get("/api/users/hello"))
                .andExpect(status().isOk())
                .andExpect(content().string("testuser"));
    }
}