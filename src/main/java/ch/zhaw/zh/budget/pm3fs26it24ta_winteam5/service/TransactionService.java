package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.CsvUtil;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Service layer for CSV-based persistence of transactions.
 *
 * <p>The file {@value #CSV_FILE_NAME} is stored in the directory
 * {@code ~/budgetplan/} and is created automatically on first access.
 * The CSV header is:<br>
 * {@code id,amount,date,category,description,memberId,type}</p>
 *
 * <p>Currently implemented operations: <strong>Create</strong> and
 * <strong>Read</strong> (UC-02). Update and Delete follow in later sprints.</p>
 * 
 * @author Rajaratnam Tizian, Tüscher Joe, Chamlagai Shramdeep, Schärer Adrian, Locher Andri
 * @version 1.0
 * @since 09.03.2026
 */
public class TransactionService {

    private static final Logger LOG = Logger.getLogger(TransactionService.class.getName());

    /** File name of the CSV persistence file. */
    private static final String CSV_FILE_NAME = "transactions.csv";

    /** CSV header line. */
    private static final String CSV_HEADER = "id,amount,date,category,description,memberId,type";

    /** Date format for CSV serialization (ISO 8601). */
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    /** Absolute path to the CSV file (~/budgetplan/transactions.csv). */
    private final Path csvPath;

    /**
     * Creates a new TransactionService and initializes the CSV file
     * if it does not yet exist.
     */
    public TransactionService() {
        Path directory = Paths.get(System.getProperty("user.dir"),
                "src", "main", "resources",
                "ch", "zhaw", "zh", "budget", "pm3fs26it24ta_winteam5");
        this.csvPath = directory.resolve(CSV_FILE_NAME);
        initializeCsvFile(directory);
    }

    /**
     * Saves a new transaction at the end of the CSV file.
     *
     * @param transaction the transaction to save (must not be {@code null})
     * @throws IllegalArgumentException if the transaction is {@code null}
     */
    public void save(Transaction transaction) {
        if (transaction == null) {
            throw new IllegalArgumentException("Transaction must not be null.");
        }

        String line = CsvUtil.buildLine(
                transaction.getId(),
                String.valueOf(transaction.getAmount()),
                transaction.getDate().format(DATE_FORMAT),
                transaction.getCategory(),
                transaction.getDescription() == null ? "" : transaction.getDescription(),
                transaction.getMemberId(),
                transaction.getType().name()
        );

        try (BufferedWriter writer = Files.newBufferedWriter(
                csvPath, StandardCharsets.UTF_8,
                StandardOpenOption.APPEND, StandardOpenOption.CREATE)) {
            writer.write(line);
            writer.newLine();
            LOG.info("Transaction saved: " + transaction.getId());
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Error saving transaction", e);
            throw new UncheckedIOException("Transaction could not be saved.", e);
        }
    }

    /**
     * Loads all transactions of type {@link TransactionType#EXPENSE} from the CSV file.
     *
     * <p>Lines that cannot be parsed are skipped and logged as warnings.</p>
     *
     * @return list of all expenses (oldest first); never {@code null}
     */
    public List<Transaction> loadAllExpenses() {
        return loadByType(TransactionType.EXPENSE);
    }

    /**
     * Loads all transactions of a specific type from the CSV file.
     *
     * @param type the desired transaction type
     * @return list of filtered transactions
     */
    public List<Transaction> loadByType(TransactionType type) {
        List<Transaction> result = new ArrayList<>();

        if (!Files.exists(csvPath)) {
            return result;
        }

        try (BufferedReader reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
            String line;
            boolean firstLine = true;

            while ((line = reader.readLine()) != null) {
                if (firstLine) {
                    firstLine = false; // skip header
                    continue;
                }
                if (line.isBlank()) continue;

                try {
                    Transaction t = parseRow(line);
                    if (t.getType() == type) {
                        result.add(t);
                    }
                } catch (Exception e) {
                    LOG.warning("Row could not be parsed (skipped): " + line);
                }
            }
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Error reading CSV file", e);
        }

        return result;
    }

    /**
     * Loads all transactions (regardless of type).
     *
     * @return list of all transactions
     */
    public List<Transaction> loadAll() {
        List<Transaction> result = new ArrayList<>();

        if (!Files.exists(csvPath)) {
            return result;
        }

        try (BufferedReader reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
            String line;
            boolean firstLine = true;

            while ((line = reader.readLine()) != null) {
                if (firstLine) {
                    firstLine = false;
                    continue;
                }
                if (line.isBlank()) continue;

                try {
                    result.add(parseRow(line));
                } catch (Exception e) {
                    LOG.warning("Row could not be parsed (skipped): " + line);
                }
            }
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Error reading CSV file", e);
        }

        return result;
    }

    /**
     * Returns the path to the CSV file (for diagnostic purposes).
     *
     * @return absolute path to the CSV file
     */
    public Path getCsvPath() {
        return csvPath;
    }

    // -------------------------------------------------------------------------
    // Private helper methods
    // -------------------------------------------------------------------------

    /**
     * Creates the data directory and CSV file (with header) if they do not yet exist.
     *
     * @param directory path to the data directory
     */
    private void initializeCsvFile(Path directory) {
        try {
            Files.createDirectories(directory);
            if (!Files.exists(csvPath)) {
                try (BufferedWriter writer = Files.newBufferedWriter(
                        csvPath, StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE_NEW)) {
                    writer.write(CSV_HEADER);
                    writer.newLine();
                }
                LOG.info("CSV file created: " + csvPath);
            }
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "CSV file could not be initialized", e);
            throw new UncheckedIOException("Data store could not be initialized.", e);
        }
    }

    /**
     * Parses a single CSV row into a {@link Transaction} object.
     *
     * <p>Expected format:
     * {@code id,amount,date,category,description,memberId,type}</p>
     *
     * @param row a CSV row (not the header)
     * @return parsed transaction
     * @throws IllegalArgumentException if the row cannot be parsed
     */
    private Transaction parseRow(String row) {
        String[] fields = CsvUtil.parseLine(row);

        if (fields.length < 7) {
            throw new IllegalArgumentException(
                    "Invalid CSV row (too few fields): " + row);
        }

        String id = fields[0];
        double amount = Double.parseDouble(fields[1]);
        LocalDate date = LocalDate.parse(fields[2], DATE_FORMAT);
        String category = fields[3];
        String description = fields[4];
        String memberId = fields[5];
        TransactionType type = TransactionType.valueOf(fields[6]);

        return new Transaction(id, amount, date, category, description, memberId, type);
    }
}
