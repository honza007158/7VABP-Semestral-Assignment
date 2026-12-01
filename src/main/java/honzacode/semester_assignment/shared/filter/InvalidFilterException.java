package honzacode.semester_assignment.shared.filter;

import honzacode.semester_assignment.shared.exception.BadRequestException;

public class InvalidFilterException extends BadRequestException {

    private final int position;

    public InvalidFilterException(String message, int position) {
        super(message + " at position " + (position + 1) + ".");
        this.position = position;
    }

    public int getPosition() {
        return position;
    }
}
