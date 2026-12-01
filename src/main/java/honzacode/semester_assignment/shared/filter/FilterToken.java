package honzacode.semester_assignment.shared.filter;

record FilterToken(Type type, String value, int position) {

    enum Type {
        IDENTIFIER,
        OPERATOR,
        STRING,
        NUMBER,
        BOOLEAN,
        LEFT_PAREN,
        RIGHT_PAREN,
        COMMA,
        AND,
        OR,
        END
    }
}
