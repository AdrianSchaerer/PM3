package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.TransactionRepository;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.CsvUtil;

/**
 * Service layer for transaction business logic.
 *
 * <p>Delegates data access operations to {@link TransactionRepository}
 * and provides business-specific methods for transaction management.</p>
 *
 * <p>Currently implemented operations: <strong>Create</strong> and
 * <strong>Read</strong> (UC-02). Update and Delete follow in later sprints.</p>
 * 
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 1.0
 * @since 09.03.2026
 */
public class TransactionService {

    private final TransactionRepository repository;

    /**
     * Creates a new TransactionService with dependency injection.
     *
     * @param repository the repository for data access
     */
    public TransactionService(TransactionRepository repository) {
        this.repository = repository;
    }

    /**
     * Saves a new transaction.
     *
     * @param transaction the transaction to save (must not be {@code null})
     * @throws IllegalArgumentException if the transaction is {@code null}
     */
    public void save(Transaction transaction) {
        repository.save(transaction);
    }

    /**
     * Saves a new income transaction.
     *
     * @param transaction the income transaction to save (must not be {@code null})
     */
    public void createIncome(Transaction transaction) {
        repository.save(transaction);
    }

    /**
     * Loads all transactions of type {@link TransactionType#EXPENSE}.
     *
     * @return list of all expenses (oldest first); never {@code null}
     */
    public List<Transaction> loadAllExpenses() {
        return repository.findAllExpenses();
    }

    /**
     * Loads all transactions of type {@link TransactionType#INCOME}.
     *
     * @return list of all income transactions (oldest first); never {@code null}
     */
    public List<Transaction> loadAllIncomes() {
        return repository.findByType(TransactionType.INCOME);
    }

    /**
     * Loads all transactions of a specific type.
     *
     * @param type the desired transaction type
     * @return list of filtered transactions; never {@code null}
     */
    public List<Transaction> loadByType(TransactionType type) {
        return repository.findByType(type);
    }

    /**
     * Loads all transactions (regardless of type).
     *
     * @return list of all transactions; never {@code null}
     */
    public List<Transaction> loadAll() {
        return repository.findAll();
    }

    /**
     * Finds a transaction by its ID.
     *
     * @param id the transaction ID
     * @return the transaction, or {@code null} if not found
     */
    public Transaction findById(String id) {
        return repository.findById(id);
    }

    /**
     * Deletes a transaction.
     *
     * @param transaction the transaction to delete
     */
    public void delete(Transaction transaction) {
        repository.delete(transaction);
    }

    /**
     * Imports transactions from a CSV file.
     *
     * <p>The CSV file must use the existing transaction format:</p>
     * <pre>
     * id,amount,date,category,description,memberId,type
     * </pre>
     *
     * <p>Each valid CSV row is converted into a {@link Transaction}
     * and persisted through the repository. Invalid rows are skipped
     * and collected in the import summary.</p>
     *
     * @param csvFile the selected CSV file
     * @return summary text containing successful and failed imports
     * @throws IllegalArgumentException if the selected file is invalid
     * @throws UncheckedIOException if the file cannot be read
     */
    public String importFromCsv(Path csvFile) {
        if (csvFile == null) {
            throw new IllegalArgumentException("Es wurde keine CSV-Datei ausgewählt.");
        }

        if (!Files.exists(csvFile) || !Files.isRegularFile(csvFile)) {
            throw new IllegalArgumentException("Die ausgewählte Datei ist ungültig.");
        }

        int importedCount = 0;
        int lineNumber = 0;
        List<String> errors = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(csvFile, StandardCharsets.UTF_8)) {
            String line;

            while ((line = reader.readLine()) != null) {
                lineNumber++;

                if (line.isBlank()) {
                    continue;
                }

                // Header row of the existing transaction CSV format.
                if (lineNumber == 1 && line.toLowerCase().startsWith("id,")) {
                    continue;
                }

                try {
                    Transaction transaction = parseTransactionCsvLine(line);

                    if (repository.findById(transaction.getId()) != null) {
                        throw new IllegalArgumentException(
                                "Transaktion mit ID '" + transaction.getId() + "' existiert bereits.");
                    }

                    repository.save(transaction);
                    importedCount++;
                } catch (IllegalArgumentException e) {
                    errors.add("Zeile " + lineNumber + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("CSV-Datei konnte nicht gelesen werden.", e);
        }

        return buildImportSummary(importedCount, errors);
    }

    /**
     * Converts one CSV row into a transaction object.
     *
     * @param line the CSV row to parse
     * @return parsed transaction
     * @throws IllegalArgumentException if the row is invalid
     */
    private Transaction parseTransactionCsvLine(String line) {
        String[] fields = CsvUtil.parseLine(line);

        if (fields.length < 7) {
            throw new IllegalArgumentException(
                    "Ungültige Anzahl Felder. Erwartet: id,amount,date,category,description,memberId,type");
        }

        String id = fields[0].trim();
        double amount = parseAmount(fields[1]);
        LocalDate date = parseDate(fields[2]);
        String category = fields[3].trim();
        String description = fields[4].trim();
        String memberId = fields[5].trim();
        TransactionType type = parseTransactionType(fields[6]);

        if (id.isBlank()) {
            throw new IllegalArgumentException("ID darf nicht leer sein.");
        }

        if (amount <= 0) {
            throw new IllegalArgumentException("Betrag muss grösser als 0 sein.");
        }

        if (category.isBlank()) {
            throw new IllegalArgumentException("Kategorie darf nicht leer sein.");
        }

        if (memberId.isBlank()) {
            throw new IllegalArgumentException("MemberId darf nicht leer sein.");
        }

        return new Transaction(id, amount, date, category, description, memberId, type);
    }

    /**
     * Parses the amount field from the CSV row.
     *
     * @param value amount value as text
     * @return parsed amount
     * @throws IllegalArgumentException if the amount is invalid
     */
    private double parseAmount(String value) {
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Betrag '" + value + "' ist ungültig.");
        }
    }

    /**
     * Parses the transaction date from the CSV row.
     *
     * @param value date value as text
     * @return parsed date
     * @throws IllegalArgumentException if the date is invalid
     */
    private LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Datum '" + value + "' ist ungültig. Erwartetes Format: yyyy-MM-dd.");
        }
    }

    /**
     * Parses the transaction type from the CSV row.
     *
     * @param value transaction type as text
     * @return parsed transaction type
     * @throws IllegalArgumentException if the type is invalid
     */
    private TransactionType parseTransactionType(String value) {
        try {
            return TransactionType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Typ '" + value + "' ist ungültig. Erlaubt sind EXPENSE oder INCOME.");
        }
    }

    /**
     * Builds a user-friendly summary for the import result.
     *
     * @param importedCount number of successfully imported transactions
     * @param errors import errors collected per row
     * @return summary text for the UI
     */
    private String buildImportSummary(int importedCount, List<String> errors) {
        StringBuilder summary = new StringBuilder();

        summary.append("Erfolgreich importiert: ")
                .append(importedCount)
                .append(System.lineSeparator());

        summary.append("Fehlerhafte Zeilen: ")
                .append(errors.size());

        if (!errors.isEmpty()) {
            summary.append(System.lineSeparator())
                    .append(System.lineSeparator())
                    .append("Details:")
                    .append(System.lineSeparator());

            for (String error : errors) {
                summary.append("- ")
                        .append(error)
                        .append(System.lineSeparator());
            }
        }

        return summary.toString();
    }
}