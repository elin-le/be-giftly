package elin.le.giftly.user.service;

import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.exception.model.InternalServerErrorException;
import elin.le.giftly.exception.model.ResourceNotFoundException;
import elin.le.giftly.user.dto.RequestPasswordChangeRequest;
import elin.le.giftly.user.entity.User;
import elin.le.giftly.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class PasswordChangeService {

    private static final Duration CODE_LIFETIME = Duration.ofMinutes(10);
    private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);
    private static final int MAX_CODE_ATTEMPTS = 5;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final String from;
    private final String smtpUsername;
    private final String smtpPassword;
    private final boolean smtpAuth;
    private final ConcurrentMap<UUID, PasswordChangeChallenge> challenges = new ConcurrentHashMap<>();

    public PasswordChangeService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JavaMailSender mailSender,
            @Value("${giftly.order-email.from}") String from,
            @Value("${spring.mail.username:}") String smtpUsername,
            @Value("${spring.mail.password:}") String smtpPassword,
            @Value("${spring.mail.properties.mail.smtp.auth:true}") boolean smtpAuth) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.from = from;
        this.smtpUsername = smtpUsername;
        this.smtpPassword = smtpPassword;
        this.smtpAuth = smtpAuth;
    }

    @Transactional(readOnly = true)
    public synchronized void requestPasswordChange(RequestPasswordChangeRequest request) {
        User user = getCurrentUser();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw new BadRequestException("New password must be different from the current password");
        }
        if (smtpAuth && (smtpUsername.isBlank() || smtpPassword.isBlank())) {
            throw new InternalServerErrorException("Password verification email is unavailable because SMTP is not configured");
        }

        Instant now = Instant.now();
        PasswordChangeChallenge existing = challenges.get(user.getId());
        if (existing != null && existing.expiresAt().isAfter(now)) {
            if (Duration.between(existing.createdAt(), now).compareTo(RESEND_COOLDOWN) < 0) {
                throw new BadRequestException("A verification code was recently sent; please wait before requesting another");
            }
        }

        String code = String.format(Locale.ROOT, "%06d", SECURE_RANDOM.nextInt(1_000_000));
        PasswordChangeChallenge challenge = new PasswordChangeChallenge(
                hashCode(code),
                passwordEncoder.encode(request.newPassword()),
                now,
                now.plus(CODE_LIFETIME),
                new AtomicInteger()
        );
        challenges.put(user.getId(), challenge);

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(user.getEmail());
            message.setSubject("Giftly - Xác nhận đổi mật khẩu");
            message.setText("Mã xác nhận đổi mật khẩu của bạn là:\n" + code
                    + "\nMã có hiệu lực trong 10 phút. Nếu bạn không yêu cầu đổi mật khẩu, hãy bỏ qua email này.");
            mailSender.send(message);
        } catch (RuntimeException exception) {
            challenges.remove(user.getId(), challenge);
            throw new InternalServerErrorException("Could not send password verification email");
        }
    }

    @Transactional
    public void confirmPasswordChange(String code) {
        User user = getCurrentUser();
        PasswordChangeChallenge challenge = challenges.get(user.getId());
        if (challenge == null || !challenge.expiresAt().isAfter(Instant.now())) {
            if (challenge != null) {
                challenges.remove(user.getId(), challenge);
            }
            throw new BadRequestException("No valid password change verification code; request a new code");
        }

        if (!MessageDigest.isEqual(hashCode(code).getBytes(StandardCharsets.US_ASCII),
                challenge.codeHash().getBytes(StandardCharsets.US_ASCII))) {
            if (challenge.attempts().incrementAndGet() >= MAX_CODE_ATTEMPTS) {
                challenges.remove(user.getId(), challenge);
                throw new BadRequestException("Too many incorrect verification codes; request a new code");
            }
            throw new BadRequestException("Verification code is incorrect");
        }

        if (!challenges.remove(user.getId(), challenge)) {
            throw new BadRequestException("Verification code has already been used; request a new code");
        }
        user.setPassword(challenge.encodedNewPassword());
        userRepository.save(user);
    }

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = UserLookup.findByLoginIdentifier(userRepository, email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new BadRequestException("Add an email address to your account before changing your password");
        }
        return user;
    }

    private String hashCode(String code) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(code.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private record PasswordChangeChallenge(
            String codeHash,
            String encodedNewPassword,
            Instant createdAt,
            Instant expiresAt,
            AtomicInteger attempts
    ) {
    }
}