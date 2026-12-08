package elin.le.giftly.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Schema(description = "User login request")
public class LoginRequest {
    @Schema(description = "Email address or legacy login identifier; use either this or phone", example = "user@example.com")
    private String email;
    @Schema(description = "User phone number; preferred login identifier for phone-based accounts", example = "0901234567")
    private String phone;
    @NotBlank(message = "Password must not be blank")
    @Schema(description = "User password", example = "SecurePass123!", requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;

    public LoginRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }

    public String resolveLoginIdentifier() {
        return email == null || email.isBlank() ? phone : email;
    }
}
