package elin.le.giftly.auth.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import elin.le.giftly.auth.dto.AuthResponse;
import elin.le.giftly.auth.dto.LoginRequest;
import elin.le.giftly.auth.dto.RegisterRequest;
import elin.le.giftly.auth.entity.Role;
import elin.le.giftly.auth.jwt.JwtUtil;
import elin.le.giftly.auth.repository.RoleRepository;
import elin.le.giftly.auth.repository.UserRoleRepository;
import elin.le.giftly.exception.model.ConflictException;
import elin.le.giftly.user.dto.UpdateUserRequest;
import elin.le.giftly.user.entity.User;
import elin.le.giftly.user.repository.UserRepository;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private UserRoleRepository userRoleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private CustomUserDetailsService userDetailsService;
    @InjectMocks
    private AuthenticationService authenticationService;

    @Test
    void registersWithoutEmailAndUsesPhoneAsLoginIdentifier() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("");
        request.setPhone("090 123 4567");
        request.setPassword("SecurePass123!");
        request.setFullName("Nguyễn Minh Anh");
        when(userRepository.existsByPhone("0901234567")).thenReturn(false);
        when(roleRepository.findByName("USER")).thenReturn(Optional.of(Role.builder().name("USER").build()));
        when(passwordEncoder.encode("SecurePass123!")).thenReturn("encoded-password");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("0901234567").password("encoded-password").authorities("ROLE_USER").build();
        when(userDetailsService.loadUserByUsername("0901234567")).thenReturn(userDetails);
        when(jwtUtil.generateAccessToken(userDetails)).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(userDetails)).thenReturn("refresh-token");

        Map<String, Object> result = authenticationService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(userCaptor.capture());
        assertNull(userCaptor.getValue().getEmail());
        assertEquals("0901234567", userCaptor.getValue().getPhone());
        assertEquals("Nguyễn Minh Anh", userCaptor.getValue().getUsername());
        AuthResponse response = (AuthResponse) result.get("authResponse");
        assertNull(response.getEmail());
        assertEquals("0901234567", response.getPhone());
        verify(userDetailsService).loadUserByUsername("0901234567");
    }

    @Test
    void turnsDatabaseUniquenessViolationIntoConflictWithoutContinuingRegistration() {
        RegisterRequest request = new RegisterRequest();
        request.setPhone("0901234567");
        request.setPassword("SecurePass123!");
        request.setFullName("Nguyễn Minh Anh");
        when(userRepository.existsByPhone("0901234567")).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate phone"));

        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> authenticationService.register(request));

        assertEquals("Email or phone number already exists", exception.getMessage());
        verifyNoInteractions(roleRepository, userRoleRepository, userDetailsService, jwtUtil);
    }

    @Test
    void logsInByNormalizedPhoneInsteadOfEmail() {
        LoginRequest request = new LoginRequest("090 123 4567", "SecurePass123!");
        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("0901234567").password("encoded-password").authorities("ROLE_USER").build();
        User user = User.builder().phone("0901234567").username("minhanh").fullName("Nguyễn Minh Anh").build();
        when(userDetailsService.loadUserByUsername("0901234567")).thenReturn(userDetails);
        when(jwtUtil.generateAccessToken(userDetails)).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(userDetails)).thenReturn("refresh-token");
        when(userRepository.findByPhone("0901234567")).thenReturn(Optional.of(user));

        Map<String, Object> result = authenticationService.login(request);

        verify(authenticationManager).authenticate(any());
        verify(userDetailsService).loadUserByUsername(eq("0901234567"));
        assertEquals("0901234567", ((AuthResponse) result.get("authResponse")).getPhone());
    }

    @Test
    void logsInWhenPhoneIsSentUsingPhoneRequestProperty() throws Exception {
        LoginRequest request = new ObjectMapper()
                .readValue("{\"phone\":\"090 123 4567\",\"password\":\"SecurePass123!\"}", LoginRequest.class);
        assertTrue(Validation.buildDefaultValidatorFactory().getValidator().validate(request).isEmpty());
        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("0901234567").password("encoded-password").authorities("ROLE_USER").build();
        User user = User.builder().phone("0901234567").username("minhanh").fullName("Nguyễn Minh Anh").build();
        when(userDetailsService.loadUserByUsername("0901234567")).thenReturn(userDetails);
        when(jwtUtil.generateAccessToken(userDetails)).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(userDetails)).thenReturn("refresh-token");
        when(userRepository.findByPhone("0901234567")).thenReturn(Optional.of(user));

        Map<String, Object> result = authenticationService.login(request);

        verify(authenticationManager).authenticate(any());
        AuthResponse response = (AuthResponse) result.get("authResponse");
        assertNull(response.getEmail());
        assertEquals("0901234567", response.getPhone());
    }

    @Test
    void registrationRequiresPhoneButAcceptsMissingEmail() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("");
        request.setPassword("SecurePass123!");
        request.setFullName("Nguyễn Minh Anh");

        var validator = Validation.buildDefaultValidatorFactory().getValidator();
        var violations = validator.validate(request);

        assertTrue(violations.stream().anyMatch(violation -> violation.getPropertyPath().toString().equals("phone")));
        assertTrue(violations.stream().noneMatch(violation -> violation.getPropertyPath().toString().equals("email")));

        UpdateUserRequest clearEmail = new UpdateUserRequest(null, "", null);
        assertTrue(validator.validate(clearEmail).stream()
                .noneMatch(violation -> violation.getPropertyPath().toString().equals("email")));
    }

    @Test
    void loadsPhoneOnlyUserWithoutPassingBlankUsernameToSpringSecurity() {
        User user = User.builder()
                .id(java.util.UUID.randomUUID())
                .email(null)
                .phone("0901234567")
                .password("encoded-password")
                .build();
        when(userRepository.findByPhone("0901234567")).thenReturn(Optional.of(user));
        when(userRoleRepository.findRoleNamesByUserId(user.getId())).thenReturn(java.util.List.of("USER"));

        UserDetails userDetails = new CustomUserDetailsService(userRepository, userRoleRepository)
                .loadUserByUsername("0901234567");

        assertEquals("0901234567", userDetails.getUsername());
    }
}