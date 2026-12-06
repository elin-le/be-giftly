package elin.le.giftly.user.service;

import elin.le.giftly.common.enums.UserStatus;
import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.user.dto.RequestPasswordChangeRequest;
import elin.le.giftly.user.entity.User;
import elin.le.giftly.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PasswordChangeService Unit Tests")
class PasswordChangeServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JavaMailSender mailSender;

    private PasswordChangeService passwordChangeService;
    private User user;

    @BeforeEach
    void setUp() {
        passwordChangeService = new PasswordChangeService(
                userRepository, passwordEncoder, mailSender,
                "no-reply@giftly.local", "smtp-user", "smtp-password", true);
        user = User.builder()
                .id(UUID.randomUUID())
                .email("test@example.com")
                .password("old-encoded-password")
                .fullName("Test User")
                .status(UserStatus.ACTIVE)
                .build();

        Authentication authentication = mock(Authentication.class);
        SecurityContext context = mock(SecurityContext.class);
        when(authentication.getName()).thenReturn(user.getEmail());
        when(context.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(context);
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Should update the password only after the emailed code is confirmed")
    void shouldRequireEmailCodeBeforeUpdatingPassword() {
        when(passwordEncoder.matches("old-password", "old-encoded-password")).thenReturn(true);
        when(passwordEncoder.matches("new-password", "old-encoded-password")).thenReturn(false);
        when(passwordEncoder.encode("new-password")).thenReturn("new-encoded-password");
        when(userRepository.save(user)).thenReturn(user);

        passwordChangeService.requestPasswordChange(new RequestPasswordChangeRequest("old-password", "new-password"));

        assertEquals("old-encoded-password", user.getPassword());
        ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mailCaptor.capture());
        SimpleMailMessage message = mailCaptor.getValue();
        assertArrayEquals(new String[]{user.getEmail()}, message.getTo());
        Matcher codeMatcher = Pattern.compile("(?m)^(\\d{6})$").matcher(message.getText());
        assertTrue(codeMatcher.find());

        passwordChangeService.confirmPasswordChange(codeMatcher.group(1));

        assertEquals("new-encoded-password", user.getPassword());
        verify(userRepository).save(user);
        assertThrows(BadRequestException.class,
                () -> passwordChangeService.confirmPasswordChange(codeMatcher.group(1)));
    }

    @Test
    @DisplayName("Should not send a code when the current password is incorrect")
    void shouldRejectIncorrectCurrentPassword() {
        when(passwordEncoder.matches("wrong-password", "old-encoded-password")).thenReturn(false);

        assertThrows(BadRequestException.class, () -> passwordChangeService.requestPasswordChange(
                new RequestPasswordChangeRequest("wrong-password", "new-password")));

        verifyNoInteractions(mailSender);
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should not change password when the verification code is incorrect")
    void shouldRejectIncorrectVerificationCode() {
        when(passwordEncoder.matches("old-password", "old-encoded-password")).thenReturn(true);
        when(passwordEncoder.matches("new-password", "old-encoded-password")).thenReturn(false);
        when(passwordEncoder.encode("new-password")).thenReturn("new-encoded-password");

        passwordChangeService.requestPasswordChange(new RequestPasswordChangeRequest("old-password", "new-password"));

        ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mailCaptor.capture());
        Matcher codeMatcher = Pattern.compile("(?m)^(\\d{6})$").matcher(mailCaptor.getValue().getText());
        assertTrue(codeMatcher.find());
        String incorrectCode = codeMatcher.group(1).equals("000000") ? "000001" : "000000";

        assertThrows(BadRequestException.class, () -> passwordChangeService.confirmPasswordChange(incorrectCode));
        assertEquals("old-encoded-password", user.getPassword());
        verify(userRepository, never()).save(any());
    }
}