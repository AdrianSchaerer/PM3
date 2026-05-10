package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionStatus;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.UserRole;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.ITransactionRepository;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.CsvUtil;

/**
 * Service layer for transaction business logic.
 *
 * <p>Delegates data access operations to {@link ITransactionRepository}
 * and enforces domain rules such as "transactions must never be deleted,
 * only cancelled".</p>
 *
 * <p>UC-10: Provides filtering and review marking for audit checks.</p>
 *
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 2.1
 * @since 09.03.2026
 */
public class TransactionService {

    private final ITransactionRepository repository;

    /**
     * Creates a new TransactionService with dependency injection.
     *
     * @param repository the repository for data access
     */
    public TransactionService(ITransactionRepository repository) {
        this.repository = repository;
    }

    /**
     * Saves a new transaction.
     *
     * @param transaction the transaction to save (must not be {@code null})
     */
    public void save(Transaction transaction) {
        repository.save(transaction);
    }

    /**
     * Saves a new income transaction.
     *
     * @param transaction the income transaction to save
     */
    public void createIncome(Transaction transaction) {
        repository.save(transaction);
    }

    /**
     * Cancels a transaction by setting its status to {@link TransactionStatus#CANCELLED}.
     *
     * <p>Transactions must never be physically deleted to preserve the audit trail.</p>
     *
     * @param transaction the transaction to cancel
     * @throws IllegalStateException if the transaction is already cancelled
     */
    public void cancel(Transaction transaction) {
        if (transaction.getStatus() == TransactionStatus.CANCELLED) {
            throw new IllegalStateException("Transaktion ist bereits storniert.");
        }
        transaction.setStatus(TransactionStatus.CANCELLED);
        repository.update(transaction);
    }

    /**
     * UC-10: Marks a transaction as reviewed by president or admin.
     *
     * @param transaction      transaction to review
     * @param reviewerRole     role of the current user
     * @param reviewerUsername username/display name of the reviewer
     * @param comment          optional review comment
     */
    public void markAsReviewed(Transaction transaction,
                               UserRole reviewerRole,
                               String reviewerUsername,
                               String comment) {
        checkReviewPermission(reviewerRole);

        if (transaction == null) {
            throw new IllegalArgumentException("Transaktion darf nicht leer sein.");
        }

        if (reviewerUsername == null || reviewerUsername.isBlank()) {
            throw new IllegalArgumentException("Prüfer darf nicht leer sein.");
        }

        transaction.setReviewed(true);
        transaction.setReviewedBy(reviewerUsername.trim());
        transaction.setReviewedAt(LocalDateTime.now());
        transaction.setReviewComment(comment == null ? "" : comment.trim());

        repository.update(transaction);
    }

    /**
     * UC-10: Finds a transaction by ID and marks it as reviewed.
     *
     * <p>This helper is useful for controllers, because table rows usually know the ID.</p>
     *
     * @param transactionId    ID of the transaction
     * @param reviewerRole     role of the current user
     * @param reviewerUsername username/display name of the reviewer
     * @param comment          optional review comment
     */
    public void markAsReviewedById(String transactionId,
                                   UserRole reviewerRole,
                                   String reviewerUsername,
                                   String comment) {
        if (transactionId == null || transactionId.isBlank()) {
            throw new IllegalArgumentException("Transaktions-ID darf nicht leer sein.");
        }

        Transaction transaction = repository.findById(transactionId);
        if (transaction == null) {
            throw new IllegalArgumentException("Transaktion wurde nicht gefunden.");
        }

        markAsReviewed(transaction, reviewerRole, reviewerUsername, comment);
    }

    /**
     * UC-10: Filters transactions for audit review.
     *
     * @param from         optional start date, inclusive
     * @param to           optional end date, inclusive
     * @param minAmount    optional minimum amount, inclusive
     * @param maxAmount    optional maximum amount, inclusive
     * @param type         optional transaction type; null means all
     * @param reviewedOnly optional review filter:
     *                     null = all,
     *                     true = only reviewed,
     *                     false = only not reviewed
     * @return filtered list of transactions
     */
    public List<Transaction> filterForAudit(LocalDate from,
                                            LocalDate to,
                                                BigDecimal minAmount,
                                                BigDecimal maxAmount,
                                            TransactionType type,
                                            Boolean reviewedOnly) {
        return loadAll().stream()
                .filter(t -> from == null || (t.getDate() != null && !t.getDate().isBefore(from)))
                .filter(t -> to == null || (t.getDate() != null && !t.getDate().isAfter(to)))
                                .filter(t -> minAmount == null || t.getAmount().compareTo(minAmount) >= 0)
                                .filter(t -> maxAmount == null || t.getAmount().compareTo(maxAmount) <= 0)
                .filter(t -> type == null || t.getType() == type)
                .filter(t -> reviewedOnly == null || t.isReviewed() == reviewedOnly)
                .toList();
    }

    private void checkReviewPermission(UserRole role) {
        if (role != UserRole.PRAESIDENT && role != UserRole.ADMIN) {
            throw new SecurityException("Nur Präsident oder Admin dürfen Transaktionen prüfen.");
        }
    }

    /**
     * Loads all transactions of type {@link TransactionType#EXPENSE}.
     *
     * @return list of all expenses; never {@code null}
     */
    public List<Transaction> loadAllExpenses() {
        return repository.findAllExpenses();
    }

    /**
     * Loads all transactions of type {@link TransactionType#INCOME}.
     *
     * @return list of all income transactions; never {@code null}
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

    public BigDecimal getCurrentBalance() {
        BigDecimal balance = BigDecimal.ZERO;
        for (Transaction t : loadAll()) {
            if (t.getStatus() == TransactionStatus.CANCELLED) {
                continue;
            }
            balance = t.getType() == TransactionType.INCOME
                    ? balance.add(t.getAmount())
                    : balance.subtract(t.getAmount());
        }
        return balance;
    }

    public BigDecimal computeTotalIncome() {
        return loadAll().stream()
                .filter(t -> t.getStatus() != TransactionStatus.CANCELLED)
                .filter(t -> t.getType() == TransactionType.INCOME)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal computeTotalExpense() {
        return loadAll().stream()
                .filter(t -> t.getStatus() != TransactionStatus.CANCELLED)
                .filter(t -> t.getType() == TransactionType.EXPENSE)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Map<String, BigDecimal> computeExpenseByCategory() {
        return loadAll().stream()
                .filter(t -> t.getStatus() != TransactionStatus.CANCELLED)
                .filter(t -> t.getType() == TransactionType.EXPENSE)
                .collect(Collectors.groupingBy(
                        t -> t.getCategory() != null && !t.getCategory().isBlank()
                                ? t.getCategory() : "Sonstige",
                        Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)));
    }

    public int getYearlyTransactionCount() {
        int currentYear = LocalDate.now().getYear();
        return (int) loadAll().stream()
                .filter(t -> t.getDate() != null && t.getDate().getYear() == currentYear)
                .filter(t -> t.getStatus() != TransactionStatus.CANCELLED)
                .count();
    }

    /**
     * Imports transactions from a CSV file.
     *
     * <p>The CSV file must use the transaction format:</p>
     * <pre>
     * id,amount,date,category,description,memberId,type
     * </pre>
     *
     * <p>Each valid row is converted into a {@link Transaction} and persisted.
     * Invalid rows are skipped and collected in the import summary.</p>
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

    private Transaction parseTransactionCsvLine(String line) {
        String[] fields = CsvUtil.parseLine(line);

        if (fields.length < 7) {
            throw new IllegalArgumentException(
                    "Ungültige Anzahl Felder. Erwartet: id,amount,date,category,description,memberId,type");
        }

        String id = fields[0].trim();
        BigDecimal amount = parseAmount(fields[1]);
        LocalDate date = parseDate(fields[2]);
        String category = fields[3].trim();
        String description = fields[4].trim();
        String memberId = fields[5].trim();
        TransactionType type = parseTransactionType(fields[6]);

        if (id.isBlank()) {
            throw new IllegalArgumentException("ID darf nicht leer sein.");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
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

    private BigDecimal parseAmount(String value) {
        try {
            return new BigDecimal(value.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Betrag '" + value + "' ist ungültig.");
        } catch (NullPointerException e) {
            throw new IllegalArgumentException("Betrag darf nicht leer sein.");
        }
    }

    private LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Datum '" + value + "' ist ungültig. Erwartetes Format: yyyy-MM-dd.");
        }
    }

    private TransactionType parseTransactionType(String value) {
        try {
            return TransactionType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Typ '" + value + "' ist ungültig. Erlaubt sind EXPENSE oder INCOME.");
        }
    }

    private String buildImportSummary(int importedCount, List<String> errors) {
        StringBuilder summary = new StringBuilder();
        summary.append("Erfolgreich importiert: ").append(importedCount).append(System.lineSeparator());
        summary.append("Fehlerhafte Zeilen: ").append(errors.size());

        if (!errors.isEmpty()) {
            summary.append(System.lineSeparator()).append(System.lineSeparator())
                    .append("Details:").append(System.lineSeparator());
            for (String error : errors) {
                summary.append("- ").append(error).append(System.lineSeparator());
            }
        }

        return summary.toString();
    }
}