package honzacode.semester_assignment.auth;

import honzacode.semester_assignment.auth.dto.LoginRequest;
import honzacode.semester_assignment.auth.dto.RegisterRequest;
import honzacode.semester_assignment.auth.dto.TokenResponse;
import honzacode.semester_assignment.auth.dto.UserResponse;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;

@RestController
@RequestMapping("/api/v1/auth")
@SecurityRequirements
@Tag(name = "Authentication", description = "Registration and JWT login.")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a cashier account.", security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Account created."),
            @ApiResponse(responseCode = "400", description = "The registration request is invalid."),
            @ApiResponse(responseCode = "409", description = "The email is already registered.")
    })
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(201).body(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate and receive a JWT.", security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authentication succeeded."),
            @ApiResponse(responseCode = "400", description = "The login request is invalid."),
            @ApiResponse(responseCode = "401", description = "The email or password is incorrect.")
    })
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
