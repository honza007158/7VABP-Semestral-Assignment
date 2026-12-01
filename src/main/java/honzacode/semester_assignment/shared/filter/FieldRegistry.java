package honzacode.semester_assignment.shared.filter;

import java.util.Map;

public final class FieldRegistry<T> {

    private final Map<String, FilterField> fields;

    public FieldRegistry(Map<String, FilterField> fields) {
        this.fields = Map.copyOf(fields);
    }

    FilterField require(String name, int position) {
        FilterField field = fields.get(name);
        if (field == null) {
            throw new InvalidFilterException("Unknown filter field '" + name + "'", position);
        }
        return field;
    }
}
