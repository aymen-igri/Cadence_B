package com.education.education.user.role.services;

import com.education.education.user.role.dto.request.AddRoleToUserRequest;
import com.education.education.user.role.dto.request.NewRoleRequest;
import com.education.education.user.role.dto.response.AddRoleToUserResponse;
import com.education.education.user.role.dto.response.NewRoleResponse;
import com.education.education.user.role.entities.Role;
import com.education.education.user.role.mappers.RoleMapper;
import com.education.education.user.role.repositories.RoleRepository;
import com.education.education.user.user.entities.User;
import com.education.education.user.user.repositories.UserRepository;
import com.education.education.user.user.enums.EGender;
import com.education.education.user.user.enums.EStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private RoleMapper roleMapper;
    @InjectMocks private RoleService roleService;

    @Test
    void createRole_withNewRole_shouldSaveAndReturnResponse() {
        NewRoleRequest request = new NewRoleRequest("ROLE_ADMIN");
        Role role = new Role();
        role.setId(UUID.randomUUID());
        role.setRole("ROLE_ADMIN");
        NewRoleResponse expectedResponse = new NewRoleResponse(role.getId(), "ROLE_ADMIN", null);

        when(roleRepository.findByRole("ROLE_ADMIN")).thenReturn(null);
        when(roleMapper.toRole(request)).thenReturn(role);
        when(roleMapper.toNewRoleResponse(role)).thenReturn(expectedResponse);

        NewRoleResponse result = roleService.createRole(request);

        assertThat(result).isEqualTo(expectedResponse);
        verify(roleRepository).save(role);
    }

    @Test
    void createRole_withDuplicateRole_shouldThrow() {
        NewRoleRequest request = new NewRoleRequest("ROLE_ADMIN");
        Role existing = new Role();
        existing.setRole("ROLE_ADMIN");

        when(roleRepository.findByRole("ROLE_ADMIN")).thenReturn(existing);

        assertThatThrownBy(() -> roleService.createRole(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Role already exists");
    }

    @Test
    void addRoleToUser_withValidUserAndRole_shouldAddRole() {
        UUID userId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        String username = "johndoe";
        String roleName = "ROLE_ADMIN";

        AddRoleToUserRequest request = new AddRoleToUserRequest(username, roleName);
        User user = new User();
        user.setId(userId);
        user.setUsername(username);
        user.setFirstName("John");
        user.setLastName("Doe");
        user.setGender(EGender.MALE);
        user.setEmail("john@example.com");
        user.setPhone("1234567890");
        user.setStatus(EStatus.ACTIVE);
        user.setRole(new ArrayList<>());
        Role role = new Role();
        role.setId(roleId);
        role.setRole(roleName);

        AddRoleToUserResponse expectedResponse = new AddRoleToUserResponse(userId, "John", "Doe", roleName);

        when(userRepository.findByUsername(username)).thenReturn(user);
        when(roleRepository.findByRole(roleName)).thenReturn(role);
        when(roleMapper.toAddRoleUserResponse(user)).thenReturn(expectedResponse);

        AddRoleToUserResponse result = roleService.addRoleToUser(request);

        assertThat(result).isEqualTo(expectedResponse);
        assertThat(user.getRole()).contains(role);
        verify(userRepository).save(user);
    }

    @Test
    void addRoleToUser_withRoleNotFound_shouldThrow() {
        AddRoleToUserRequest request = new AddRoleToUserRequest("johndoe", "ROLE_ADMIN");

        when(userRepository.findByUsername("johndoe")).thenReturn(new User());
        when(roleRepository.findByRole("ROLE_ADMIN")).thenReturn(null);

        assertThatThrownBy(() -> roleService.addRoleToUser(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Role not found");
    }

    @Test
    void addRoleToUser_withUserNotFound_shouldThrow() {
        AddRoleToUserRequest request = new AddRoleToUserRequest("johndoe", "ROLE_ADMIN");
        Role role = new Role();
        role.setRole("ROLE_ADMIN");

        when(userRepository.findByUsername("johndoe")).thenReturn(null);
        when(roleRepository.findByRole("ROLE_ADMIN")).thenReturn(role);

        assertThatThrownBy(() -> roleService.addRoleToUser(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("User not found");
    }
}