package elin.le.giftly.user.service;

import elin.le.giftly.user.entity.User;
import elin.le.giftly.user.repository.UserRepository;

import java.util.Optional;

public final class UserLookup {

    private UserLookup() {
    }

    public static Optional<User> findByLoginIdentifier(UserRepository userRepository, String identifier) {
        String normalizedIdentifier = normalizeLoginIdentifier(identifier);
        if (normalizedIdentifier == null) {
            return Optional.empty();
        }
        if (normalizedIdentifier.contains("@")) {
            return userRepository.findByEmail(normalizedIdentifier);
        }
        return userRepository.findByPhone(normalizedIdentifier);
    }

    public static String normalizeLoginIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return null;
        }
        String trimmedIdentifier = identifier.trim();
        return trimmedIdentifier.contains("@") ? trimmedIdentifier : normalizePhone(trimmedIdentifier);
    }

    public static String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String normalizedPhone = phone.replaceAll("\\D", "");
        return normalizedPhone.isEmpty() ? null : normalizedPhone;
    }
}