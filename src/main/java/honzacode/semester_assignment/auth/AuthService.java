package honzacode.semester_assignment.auth;

import honzacode.semester_assignment.auth.dto.LoginRequest;
import honzacode.semester_assignment.auth.dto.RegisterRequest;
import honzacode.semester_assignment.auth.dto.TokenResponse;
import honzacode.semester_assignment.auth.dto.UserResponse;

public interface AuthService {

    UserResponse register(RegisterRequest request);

    TokenResponse login(LoginRequest request);

    UserResponse findByEmail(String email);
}
