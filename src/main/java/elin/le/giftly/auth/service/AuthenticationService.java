package elin.le.giftly.auth.service;

import elin.le.giftly.auth.dto.AuthResponse;
import elin.le.giftly.auth.dto.LoginRequest;
import elin.le.giftly.auth.dto.RegisterRequest;
import elin.le.giftly.auth.entity.Role;
import elin.le.giftly.auth.entity.UserRole;
import elin.le.giftly.auth.jwt.JwtUtil;
import elin.le.giftly.auth.repository.RoleRepository;
import elin.le.giftly.auth.repository.UserRoleRepository;
import elin.le.giftly.common.enums.UserStatus;
import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.exception.model.ConflictException;
import elin.le.giftly.user.entity.User;
import elin.le.giftly.user.repository.UserRepository;
import elin.le.giftly.user.service.UserLookup;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AuthenticationService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final CustomUserDetailsService userDetailsService;

    public AuthenticationService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil,
            CustomUserDetailsService userDetailsService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
    }

    public Map<String, Object> login(LoginRequest request) {
        String loginIdentifier = UserLookup.normalizeLoginIdentifier(request.resolveLoginIdentifier());
        if (loginIdentifier == null) {
            throw new BadRequestException("Email or phone number must not be blank");
        }
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginIdentifier, request.getPassword())
        );

        UserDetails userDetails = userDetailsService.loadUserByUsername(loginIdentifier);
        String accessToken = jwtUtil.generateAccessToken(userDetails);
        String refreshToken = jwtUtil.generateRefreshToken(userDetails);

        User user = UserLookup.findByLoginIdentifier(userRepository, loginIdentifier)
                .orElseThrow(() -> new BadRequestException("Invalid email/phone or password"));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("authResponse", new AuthResponse(accessToken, user.getEmail(), user.getFullName(), user.getPhone()));
        result.put("refreshToken", refreshToken);
        return result;
    }

    public Map<String, Object> refreshToken(String refreshTokenCookie) {
        // Validate the refresh token by extracting username and checking expiration
        String username = jwtUtil.extractUsername(refreshTokenCookie);
        Date expiration = jwtUtil.extractExpiration(refreshTokenCookie);
        if (expiration.before(new Date())) {
            throw new RuntimeException("Refresh token has expired");
        }

        // Load user details and generate new access token only (no token rotation)
        UserDetails userDetails = userDetailsService.loadUserByUsername(username);
        User user = UserLookup.findByLoginIdentifier(userRepository, username)
                .orElseThrow(() -> new BadRequestException("User not found"));

        String newAccessToken = jwtUtil.generateAccessToken(userDetails);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("authResponse", new AuthResponse(newAccessToken, user.getEmail(), user.getFullName(), user.getPhone()));
        result.put("refreshToken", refreshTokenCookie);
        return result;
    }

    @Transactional
    public Map<String, Object> register(RegisterRequest request) {
        if (request == null || request.getPassword() == null || request.getPassword().isBlank()) {
            throw new BadRequestException("Password must not be blank");
        }
        if (request.getFullName() == null || request.getFullName().isBlank()) {
            throw new BadRequestException("Full name must not be blank");
        }
        String email = request.getEmail() == null || request.getEmail().isBlank()
                ? null
                : request.getEmail().trim();
        String phone = UserLookup.normalizePhone(request.getPhone());
        if (phone == null) {
            throw new BadRequestException("Phone number must not be blank");
        }
        if (email != null && userRepository.existsByEmail(email)) {
            throw new ConflictException("Email already exists");
        }
        if (userRepository.existsByPhone(phone)) {
            throw new ConflictException("Phone number already exists");
        }

        User user = User.builder()
                .email(email)
                .username(request.getFullName())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .phone(phone)
                .status(UserStatus.ACTIVE)
                .build();

        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("Email or phone number already exists");
        }

        // Assign default USER role
        Role userRole = roleRepository.findByName("USER")
                .orElseGet(() -> {
                    Role newRole = Role.builder().name("USER").build();
                    return roleRepository.save(newRole);
                });

        UserRole ur = UserRole.builder()
                .user(user)
                .role(userRole)
                .build();
        userRoleRepository.save(ur);

        String loginIdentifier = email == null ? phone : email;
        UserDetails userDetails = userDetailsService.loadUserByUsername(loginIdentifier);
        String accessToken = jwtUtil.generateAccessToken(userDetails);
        String refreshToken = jwtUtil.generateRefreshToken(userDetails);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("authResponse", new AuthResponse(accessToken, user.getEmail(), user.getFullName(), user.getPhone()));
        result.put("refreshToken", refreshToken);
        return result;
    }
}
