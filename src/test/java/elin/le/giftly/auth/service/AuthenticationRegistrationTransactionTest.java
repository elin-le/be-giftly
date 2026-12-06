package elin.le.giftly.auth.service;

import elin.le.giftly.auth.dto.RegisterRequest;
import elin.le.giftly.auth.repository.RoleRepository;
import elin.le.giftly.auth.repository.UserRoleRepository;
import elin.le.giftly.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class AuthenticationRegistrationTransactionTest {

    @Autowired
    private AuthenticationService authenticationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @MockitoBean
    private CustomUserDetailsService userDetailsService;

    @Test
    void rollsBackUserAndRoleAssignmentWhenRegistrationFailsAfterSaving() {
        String phone = "09" + System.nanoTime();
        long roleCountBefore = roleRepository.count();
        long userRoleCountBefore = userRoleRepository.count();
        RegisterRequest request = new RegisterRequest();
        request.setPhone(phone);
        request.setPassword("SecurePass123!");
        request.setFullName("Rollback Test");
        when(userDetailsService.loadUserByUsername(phone))
                .thenThrow(new IllegalStateException("Simulated post-save registration failure"));

        assertThrows(IllegalStateException.class, () -> authenticationService.register(request));

        assertTrue(userRepository.findByPhone(phone).isEmpty());
        assertEquals(userRoleCountBefore, userRoleRepository.count());
        assertEquals(roleCountBefore, roleRepository.count());
    }
}