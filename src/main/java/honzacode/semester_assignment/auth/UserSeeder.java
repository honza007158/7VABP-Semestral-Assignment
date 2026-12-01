package honzacode.semester_assignment.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
class UserSeeder implements ApplicationRunner {

    private final boolean enabled;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;
    private final String managerEmail;
    private final String managerPassword;
    private final String cashierEmail;
    private final String cashierPassword;

    UserSeeder(
            @Value("${app.security.seed-users.enabled:false}") boolean enabled,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.security.seed-users.admin.email:admin@example.com}") String adminEmail,
            @Value("${app.security.seed-users.admin.password:}") String adminPassword,
            @Value("${app.security.seed-users.manager.email:manager@example.com}") String managerEmail,
            @Value("${app.security.seed-users.manager.password:}") String managerPassword,
            @Value("${app.security.seed-users.cashier.email:cashier@example.com}") String cashierEmail,
            @Value("${app.security.seed-users.cashier.password:}") String cashierPassword) {
        this.enabled = enabled;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.managerEmail = managerEmail;
        this.managerPassword = managerPassword;
        this.cashierEmail = cashierEmail;
        this.cashierPassword = cashierPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        seed(adminEmail, adminPassword, UserRole.ADMIN);
        seed(managerEmail, managerPassword, UserRole.MANAGER);
        seed(cashierEmail, cashierPassword, UserRole.CASHIER);
    }

    private void seed(String email, String password, UserRole role) {
        if (password == null || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException(
                    "The " + role + " seed password must contain at least 12 characters and no more than 72 UTF-8 bytes.");
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (!userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            userRepository.save(new User(normalizedEmail, passwordEncoder.encode(password), role));
        }
    }
}
