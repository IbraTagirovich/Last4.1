package com.itm.space.backendresources.service;

import com.itm.space.backendresources.api.request.UserRequest;
import com.itm.space.backendresources.api.response.UserResponse;
import com.itm.space.backendresources.exception.BackendResourcesException;
import org.junit.jupiter.api.Test;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.GroupRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.mockito.Answers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;

import javax.ws.rs.core.Response;
import java.net.URI;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
class UserServiceIntegrationTest {

    @MockBean(answer = Answers.RETURNS_DEEP_STUBS)
    private Keycloak keycloak;

    @Autowired
    private UserService userService;

    @Test
    void createUser_shouldSucceed() {
        Response keycloakResponse = Response.created(URI.create("http://localhost/user/123")).build();
        when(keycloak.realm("ITM").users().create(any(UserRepresentation.class)))
                .thenReturn(keycloakResponse);

        UserRequest request = new UserRequest("john", "john@example.com", "secret12", "John", "Doe");
        assertDoesNotThrow(() -> userService.createUser(request));
    }

    @Test
    void createUser_shouldThrowExceptionWhenKeycloakFails() {
        Response conflictResponse = Response.status(Response.Status.CONFLICT).build();
        when(keycloak.realm("ITM").users().create(any(UserRepresentation.class)))
                .thenReturn(conflictResponse);

        UserRequest request = new UserRequest("john", "john@example.com", "secret12", "John", "Doe");
        BackendResourcesException ex = assertThrows(BackendResourcesException.class,
                () -> userService.createUser(request));
        assertEquals(HttpStatus.CONFLICT, ex.getHttpStatus());
    }

    @Test
    void getUserById_shouldReturnMappedUserResponse() {
        UUID userId = UUID.randomUUID();

        UserRepresentation userRep = new UserRepresentation();
        userRep.setEmail("jane@example.com");
        userRep.setFirstName("Jane");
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

        UserResponse response = userService.getUserById(userId);

        assertEquals("jane@example.com", response.getEmail());
        assertEquals(List.of("MODERATOR"), response.getRoles());
        assertEquals(List.of("admins"), response.getGroups());
    }

    @Test
    void getUserById_shouldThrowBackendExceptionOnRuntimeError() {
        UUID userId = UUID.randomUUID();
        when(keycloak.realm("ITM").users().get(userId.toString()))
                .thenThrow(new RuntimeException("Connection refused"));

        BackendResourcesException ex = assertThrows(BackendResourcesException.class,
                () -> userService.getUserById(userId));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getHttpStatus());
    }
}