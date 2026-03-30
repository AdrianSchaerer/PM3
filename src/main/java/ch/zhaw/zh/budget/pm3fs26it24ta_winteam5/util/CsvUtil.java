package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util;

/**
 * Hilfsklasse für einfache CSV-Operationen.
 *
 * <p>Unterstützt RFC-4180-ähnliche Formatierung: Felder mit Komma,
 * Anführungszeichen oder Zeilenumbrüchen werden in doppelte Anführungszeichen
 * eingeschlossen. Bestehende Anführungszeichen werden verdoppelt.</p>
 *
 * <p>Diese Klasse ist nicht instanziierbar – alle Methoden sind statisch.</p>
 */
public final class CsvUtil {

    private CsvUtil() {
        // Utility-Klasse – keine Instanzierung
    }

    /**
     * Zerlegt eine CSV-Zeile in ein Array von Feldern.
     *
     * <p>Beachtet in Anführungszeichen eingeschlossene Felder, die Kommas
     * enthalten können. Verdoppelte Anführungszeichen innerhalb von Feldern
     * werden korrekt dekodiert.</p>
     *
     * @param line eine einzelne CSV-Zeile (darf nicht {@code null} sein)
     * @return Array der Feldwerte (nie {@code null})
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
                    // Nächstes Zeichen prüfen: verdoppeltes Anführungszeichen?
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++; // zweites Anführungszeichen überspringen
                    } else {
                        inQuotes = false; // schliessende Anführungszeichen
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
        fields.add(current.toString()); // letztes Feld hinzufügen

        return fields.toArray(new String[0]);
    }

    /**
     * Kodiert ein einzelnes Feld für die CSV-Ausgabe.
     *
     * <p>Enthält das Feld Kommas, Anführungszeichen oder Zeilenumbrüche,
     * wird es in doppelte Anführungszeichen eingeschlossen und vorhandene
     * Anführungszeichen werden verdoppelt.</p>
     *
     * @param value der Feldwert (darf {@code null} sein – wird als leerer String behandelt)
     * @return CSV-kodierter Feldwert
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
     * Verbindet mehrere Felder zu einer CSV-Zeile.
     *
     * @param fields Felder der Zeile
     * @return fertige CSV-Zeile (ohne Zeilenumbruch am Ende)
     */
    public static String buildLine(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(escapeField(fields[i]));
        }
        return sb.toString();
    }
}
