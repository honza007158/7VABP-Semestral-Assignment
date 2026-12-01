package honzacode.semester_assignment.shared.exception;

public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException() {
        super("Invalid email or password.");
    }
}
