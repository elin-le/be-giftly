package elin.le.giftly.auth.service;

import elin.le.giftly.auth.repository.UserRoleRepository;
import elin.le.giftly.user.entity.User;
import elin.le.giftly.user.repository.UserRepository;
import elin.le.giftly.user.service.UserLookup;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;

    public CustomUserDetailsService(UserRepository userRepository, UserRoleRepository userRoleRepository) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        String loginIdentifier = UserLookup.normalizeLoginIdentifier(identifier);
        User user = UserLookup.findByLoginIdentifier(userRepository, loginIdentifier)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email or phone: " + identifier));

        List<String> roleNames = userRoleRepository.findRoleNamesByUserId(user.getId());
        List<SimpleGrantedAuthority> authorities = roleNames.stream()
                .map(roleName -> new SimpleGrantedAuthority("ROLE_" + roleName))
                .collect(Collectors.toList());

        String username = user.getEmail() == null || user.getEmail().isBlank()
                ? user.getPhone()
                : user.getEmail();
        if (username == null || username.isBlank()) {
            throw new UsernameNotFoundException("User has no email or phone login identifier");
        }

        return new org.springframework.security.core.userdetails.User(
                username,
                user.getPassword(),
                authorities
        );
    }
}
