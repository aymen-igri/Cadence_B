package com.education.education.user.user.services;

import com.education.education.groups.DTO.response.ChartGroupsForUserRes;
import com.education.education.groups.repositories.GroupRepository;
import com.education.education.session.weeklySessionPlan.dto.response.ChartWeeklySessionPlanForUserRes;
import com.education.education.session.weeklySessionPlan.enums.ESessionStatus;
import com.education.education.session.weeklySessionPlan.mappers.WeeklySessionPlanMapper;
import com.education.education.session.weeklySessionPlan.repositories.WeeklySessionPlanRepository;
import com.education.education.user.role.dto.request.AddRoleToUserRequest;
import com.education.education.user.role.services.RoleService;
import com.education.education.user.user.dto.request.AddUserRequest;
import com.education.education.user.user.dto.request.UpdateUserDataReq;
import com.education.education.user.user.dto.request.UserSearchRequest;
import com.education.education.user.user.dto.response.AddUserResponse;
import com.education.education.user.user.dto.response.UpdateUserDataRes;
import com.education.education.user.user.dto.response.UserProfileRes;
import com.education.education.user.user.dto.response.UserSearchResponse;
import com.education.education.user.user.entities.User;
import com.education.education.user.user.enums.EGender;
import com.education.education.user.user.enums.EStatus;
import com.education.education.user.user.mappers.UserMapper;
import com.education.education.user.user.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserMapper userMapper;
    @Mock private UserRepository userRepository;
    @Mock private RoleService roleService;
    @Mock private WeeklySessionPlanRepository weeklySessionPlanRepository;
    @Mock private GroupRepository groupRepository;
    @Mock private WeeklySessionPlanMapper weeklySessionPlanMapper;
    @InjectMocks private UserService userService;

    // short change for testing sonarcube
    @Test
    void addUser_withNewUser_shouldSaveAndReturnResponse() {
        AddUserRequest request = new AddUserRequest("John", "Doe", EGender.MALE,
                "john@example.com", "1234567890", "johndoe", "password123");
        User user = new User();
        user.setUsername("johndoe");
        user.setEmail("john@example.com");
        AddUserResponse expectedResponse = new AddUserResponse(
                UUID.randomUUID(), "John", "Doe", EGender.MALE,
                "john@example.com", "1234567890", "johndoe", EStatus.ACTIVE, null
        );

        when(userRepository.findByUsername("johndoe")).thenReturn(null);
        when(userRepository.findByEmail("john@example.com")).thenReturn(null);
        when(userMapper.toUser(request)).thenReturn(user);
        when(userMapper.toAddUserResponseDTO(user)).thenReturn(expectedResponse);

        AddUserResponse result = userService.addUser(request);

        assertThat(result).isEqualTo(expectedResponse);
        verify(userRepository).save(user);
    }

    @Test
    void addUser_withDuplicateUsername_shouldThrow() {
        AddUserRequest request = new AddUserRequest("John", "Doe", EGender.MALE,
                "john@example.com", "1234567890", "johndoe", "password123");
        User existing = new User();
        existing.setUsername("johndoe");

        when(userMapper.toUser(request)).thenReturn(existing);
        when(userRepository.findByUsername("johndoe")).thenReturn(existing);

        assertThatThrownBy(() -> userService.addUser(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("user already exists, change the username");
    }

    @Test
    void addUser_withDuplicateEmail_shouldThrow() {
        AddUserRequest request = new AddUserRequest("John", "Doe", EGender.MALE,
                "john@example.com", "1234567890", "johndoe", "password123");
        User user = new User();
        user.setUsername("johndoe");
        user.setEmail(request.email());
        User existingEmail = new User();
        existingEmail.setEmail("john@example.com");

        when(userMapper.toUser(request)).thenReturn(user);
        when(userRepository.findByUsername("johndoe")).thenReturn(null);
        when(userRepository.findByEmail(request.email())).thenReturn(existingEmail);

        assertThatThrownBy(() -> userService.addUser(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("user already exists, change the email");
    }

    @Test
    void createUser_shouldCallAddUserAndAddRole() {
        AddUserRequest request = new AddUserRequest("John", "Doe", EGender.MALE,
                "john@example.com", "1234567890", "johndoe", "password123");
        User user = new User();
        user.setUsername("johndoe");
        user.setEmail("john@example.com");
        AddUserResponse addUserResponse = new AddUserResponse(
                UUID.randomUUID(), "John", "Doe", EGender.MALE,
                "john@example.com", "1234567890", "johndoe", EStatus.ACTIVE, null
        );
        AddRoleToUserRequest roleRequest = new AddRoleToUserRequest("johndoe", "ROLE_GENERAL_USER");

        when(userRepository.findByUsername("johndoe")).thenReturn(null);
        when(userRepository.findByEmail("john@example.com")).thenReturn(null);
        when(userMapper.toUser(request)).thenReturn(user);
        when(userMapper.toAddUserResponseDTO(user)).thenReturn(addUserResponse);

        userService.createUser(request, "ROLE_GENERAL_USER");

        verify(roleService).addRoleToUser(roleRequest);
    }

    @Test
    void updateUserData_shouldUpdateAndReturnResponse() {
        UserDetails userDetails = org.springframework.security.core.userdetails.User.withUsername("johndoe")
                .password("password").roles("USER").build();
        UpdateUserDataReq req = new UpdateUserDataReq("John", "Doe", EGender.MALE, "0987654321");
        User user = new User();
        user.setUsername("johndoe");
        UpdateUserDataRes expectedRes = new UpdateUserDataRes(
                UUID.randomUUID(), "John", "Doe", EGender.MALE, "0987654321"
        );

        when(userMapper.toUser(userDetails, req)).thenReturn(user);
        when(userMapper.toUpdateUserDataRes(user)).thenReturn(expectedRes);

        UpdateUserDataRes result = userService.updateUserData(userDetails, req);

        assertThat(result).isEqualTo(expectedRes);
        verify(userRepository).save(user);
    }

    @Test
    void profile_shouldReturnUserProfile() {
        UserDetails userDetails = org.springframework.security.core.userdetails.User.withUsername("johndoe")
                .password("password").roles("USER").build();
        User user = new User();
        user.setUsername("johndoe");
        UserProfileRes expectedProfile = new UserProfileRes(
                UUID.randomUUID(), "John", "Doe", EGender.MALE,
                "john@example.com", "1234567890", false, EStatus.ACTIVE, null, "ROLE_GENERAL_USER"
        );

        when(userRepository.findByUsername("johndoe")).thenReturn(user);
        when(userMapper.toUserProfile(user)).thenReturn(expectedProfile);

        UserProfileRes result = userService.profile(userDetails);

        assertThat(result).isEqualTo(expectedProfile);
    }

    @Test
    void updatePFP_withUserNotFound_shouldThrow() {
        UserDetails userDetails = org.springframework.security.core.userdetails.User.withUsername("johndoe")
                .password("password").roles("USER").build();

        when(userRepository.findByUsername("johndoe")).thenReturn(null);

        assertThatThrownBy(() -> userService.updatePFP(userDetails, "http://image.url"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("User not found");
    }

    @Test
    void updatePFP_withExistingUser_shouldUpdateProfilePic() {
        UserDetails userDetails = org.springframework.security.core.userdetails.User.withUsername("johndoe")
                .password("password").roles("USER").build();
        User user = new User();
        user.setUsername("johndoe");

        when(userRepository.findByUsername("johndoe")).thenReturn(user);

        userService.updatePFP(userDetails, "http://image.url");

        assertThat(user.getProfilePic()).isEqualTo("http://image.url");
        verify(userRepository).save(user);
    }

    @Test
    void banUser_shouldCallRepositoryBanUser() {
        UUID userId = UUID.randomUUID();
        userService.banUser(userId);
        verify(userRepository).banUser(userId);
    }

    @Test
    void unbanUser_shouldCallRepositoryUnbanUser() {
        UUID userId = UUID.randomUUID();
        userService.unbanUser(userId);
        verify(userRepository).unbanUser(userId);
    }

    @Test
    void getSearchedGeneralUsers_shouldReturnMappedPage() {
        UserSearchRequest request = new UserSearchRequest("John", null, null, null, null, null);
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setFirstName("John");
        user.setLastName("Doe");
        user.setGender(EGender.MALE);
        user.setEmail("john@example.com");
        user.setPhone("1234567890");
        user.setStatus(EStatus.ACTIVE);
        Page<User> userPage = new PageImpl<>(List.of(user));
        UserSearchResponse expectedResponse = new UserSearchResponse(
                user.getId(), "John", "Doe", EGender.MALE,
                "john@example.com", "1234567890", EStatus.ACTIVE
        );

        when(userRepository.searchGeneralUser(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(userPage);
        when(userMapper.toUserSearchResponse(
                eq(user.getId()), eq("John"), eq("Doe"), eq(EGender.MALE),
                eq("john@example.com"), eq("1234567890"), eq(EStatus.ACTIVE)
        )).thenReturn(expectedResponse);

        Page<UserSearchResponse> result = userService.getSearchedGeneralUsers(request, 0, 10);

        assertThat(result).hasSize(1);
        assertThat(result.getContent().get(0)).isEqualTo(expectedResponse);
    }
}
