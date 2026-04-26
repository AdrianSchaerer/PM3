package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util;

/**
 * Utility class for simple CSV operations.
 *
 * <p>Supports RFC-4180-like formatting: fields containing commas,
 * quotation marks, or line breaks are enclosed in double quotes.
 * Existing quotation marks are escaped by doubling them.</p>
 *
 * <p>This class cannot be instantiated because all methods are static.</p>
 *
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 1.0
 * @since 09.03.2026
 */
public final class CsvUtil {

    private CsvUtil() {
        // Utility class – prevent instantiation
    }

    /**
     * Splits a CSV line into an array of fields.
     *
     * <p>Handles quoted fields that may contain commas.
     * Escaped quotation marks inside fields are decoded correctly.</p>
     *
     * @param line a single CSV line (must not be {@code null})
     * @return an array of field values (never {@code null})
     */
    public static String[] parseLine(String line) {
        if (line == null || line.isEmpty()) {
            return new String[0];
        }

        java.util.List<String> fields = new java.util.ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (inQuotes) {
                if (c == '"') {
                    // Check next character: escaped quotation mark?
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++; // Skip second quotation mark
                    } else {
                        inQuotes = false; // Closing quotation mark
                    }
                } else {
                    current.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    fields.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(c);
                }
            }
        }

        fields.add(current.toString()); // Add last field
        return fields.toArray(new String[0]);
    }

    /**
     * Escapes a single field for CSV output.
     *
     * <p>If the field contains commas, quotation marks, or line breaks,
     * it is enclosed in double quotes and existing quotation marks
     * are escaped by doubling them.</p>
     *
     * @param value the field value (may be {@code null}, treated as an empty string)
     * @return the CSV-escaped field value
     */
    public static String escapeField(String value) {
        if (value == null) {
            return "";
        }

        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }

        return value;
    }

    /**
     * Joins multiple fields into a single CSV line.
     *
     * @param fields the fields of the line
     * @return the completed CSV line (without a trailing line break)
     */
    public static String buildLine(String... fields) {
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeField(fields[i]));
        }

        return sb.toString();
    }
}