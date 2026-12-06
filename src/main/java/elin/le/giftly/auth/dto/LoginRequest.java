package elin.le.giftly.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "User login request")
public class LoginRequest {
    @NotBlank(message = "Email or phone number must not be blank")
    @Schema(description = "User email address or phone number", example = "user@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;
    @NotBlank(message = "Password must not be blank")
    @Schema(description = "User password", example = "SecurePass123!", requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;
}
