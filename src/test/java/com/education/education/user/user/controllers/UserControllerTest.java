package com.education.education.user.user.controllers;

import com.education.education.user.passwordResetToken.services.PasswordResetTokenService;
import com.education.education.user.user.dto.request.AddUserRequest;
import com.education.education.user.user.dto.request.UpdateUserDataReq;
import com.education.education.user.user.dto.response.AddUserResponse;
import com.education.education.user.user.dto.response.UpdateUserDataRes;
import com.education.education.user.user.dto.response.UserProfileRes;
import com.education.education.user.user.entities.User;
import com.education.education.user.user.enums.EGender;
import com.education.education.user.user.enums.EStatus;
import com.education.education.user.user.services.ImageService;
import com.education.education.user.user.services.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock private UserService userService;
    @Mock private ImageService imageService;
    @Mock private PasswordResetTokenService passwordResetTokenService;
    @InjectMocks private UserController userController;

    @Test
    void addUser_shouldReturnCreatedUser() {
        AddUserRequest request = new AddUserRequest("John", "Doe", EGender.MALE,
                "john@example.com", "1234567890", "johndoe", "password123");
        AddUserResponse expectedResponse = new AddUserResponse(
                UUID.randomUUID(), "John", "Doe", EGender.MALE,
                "john@example.com", "1234567890", "johndoe", EStatus.ACTIVE, null
        );

        when(userService.createUser(request, "ROLE_GENERAL_USER")).thenReturn(expectedResponse);

        ResponseEntity<AddUserResponse> response = userController.addUser(request, "ROLE_GENERAL_USER");

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isEqualTo(expectedResponse);
    }

    @Test
    void profile_shouldReturnUserProfile() {
        UserDetails userDetails = org.springframework.security.core.userdetails.User.withUsername("johndoe")
                .password("password").roles("USER").build();
        UserProfileRes expectedProfile = new UserProfileRes(
                UUID.randomUUID(), "John", "Doe", EGender.MALE,
                "john@example.com", "1234567890", false, EStatus.ACTIVE, null, "ROLE_GENERAL_USER"
        );

        when(userService.profile(userDetails)).thenReturn(expectedProfile);

        ResponseEntity<UserProfileRes> response = userController.profile(userDetails);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isEqualTo(expectedProfile);
    }

    @Test
    void changePFP_withEmptyFile_shouldReturnBadRequest() throws Exception {
        UserDetails userDetails = org.springframework.security.core.userdetails.User.withUsername("johndoe")
                .password("password").roles("USER").build();
        MultipartFile emptyFile = mock(MultipartFile.class);
        when(emptyFile.isEmpty()).thenReturn(true);

        ResponseEntity<?> response = userController.changePFP(userDetails, emptyFile);

        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
        assertThat(response.getBody()).isEqualTo("Please select a picture to uploade");
        verifyNoInteractions(imageService, userService);
    }

    @Test
    void changePFP_withValidFile_shouldUpdateProfilePic() throws Exception {
        UserDetails userDetails = org.springframework.security.core.userdetails.User.withUsername("johndoe")
                .password("password").roles("USER").build();
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(imageService.uploadeImage(file)).thenReturn("http://cloudinary.com/image.jpg");

        Map<String, String> expectedBody = Map.of(
                "message", "picture profile updated",
                "imageURL", "http://cloudinary.com/image.jpg"
        );

        ResponseEntity<?> response = userController.changePFP(userDetails, file);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isEqualTo(expectedBody);
        verify(userService).updatePFP(userDetails, "http://cloudinary.com/image.jpg");
    }

    @Test
    void updateUserData_shouldReturnUpdatedUser() {
        UserDetails userDetails = org.springframework.security.core.userdetails.User.withUsername("johndoe")
                .password("password").roles("USER").build();
        UpdateUserDataReq req = new UpdateUserDataReq("John", "Doe", EGender.MALE, "0987654321");
        UpdateUserDataRes expectedRes = new UpdateUserDataRes(
                UUID.randomUUID(), "John", "Doe", EGender.MALE, "0987654321"
        );

        when(userService.updateUserData(userDetails, req)).thenReturn(expectedRes);

        ResponseEntity<UpdateUserDataRes> response = userController.updateUserData(userDetails, req);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isEqualTo(expectedRes);
    }

    @Test
    void updatePassword_shouldReturnSuccessMessage() {
        UserDetails userDetails = org.springframework.security.core.userdetails.User.withUsername("johndoe")
                .password("password").roles("USER").build();
        com.education.education.user.passwordResetToken.dto.request.PasswordUpdateReq req =
                new com.education.education.user.passwordResetToken.dto.request.PasswordUpdateReq(
                        "oldPass", "newPass", null, null
                );

        ResponseEntity<String> response = userController.updatePassword(req, userDetails);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isEqualTo("Password updated successfully");
        verify(passwordResetTokenService).updatePassword(userDetails, req);
    }
}