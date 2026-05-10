package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import java.math.BigDecimal;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository.TransactionRepository;

class TransactionServiceCsvImportTest {

    @Test
    void importFromCsvStoresValidTransactions() throws IOException {
        StubTransactionRepository repository = new StubTransactionRepository();
        TransactionService service = new TransactionService(repository);

        Path csvFile = Files.createTempFile("transactions-valid", ".csv");
        Files.writeString(csvFile,
                "id,amount,date,category,description,memberId,type\n"
                        + "tx-001,25.50,2026-04-20,Events,Apéro Zürich,guest,EXPENSE\n"
                        + "tx-002,120.00,2026-04-21,Spende,Spende Müller,guest,INCOME\n",
                StandardCharsets.UTF_8);

        String result = service.importFromCsv(csvFile);

        assertTrue(result.contains("Erfolgreich importiert: 2"));
        assertTrue(result.contains("Fehlerhafte Zeilen: 0"));

        assertEquals(2, repository.findAll().size());

        Transaction first = repository.findById("tx-001");
        assertNotNull(first);
        assertEquals(0, BigDecimal.valueOf(25.50).compareTo(first.getAmount()));
        assertEquals("Events", first.getCategory());
        assertEquals("Apéro Zürich", first.getDescription());
        assertEquals(TransactionType.EXPENSE, first.getType());

        Transaction second = repository.findById("tx-002");
        assertNotNull(second);
        assertEquals(TransactionType.INCOME, second.getType());
    }

    @Test
    void importFromCsvSkipsInvalidRowsAndStoresValidRows() throws IOException {
        StubTransactionRepository repository = new StubTransactionRepository();
        TransactionService service = new TransactionService(repository);

        Path csvFile = Files.createTempFile("transactions-invalid", ".csv");
        Files.writeString(csvFile,
                "id,amount,date,category,description,memberId,type\n"
                        + "tx-error-001,0,2026-04-20,Events,Betrag ist 0,guest,EXPENSE\n"
                        + "tx-error-002,abc,2026-04-21,Material,Betrag ist ungültig,guest,EXPENSE\n"
                        + "tx-error-003,50.00,21.04.2026,Events,Falsches Datum,guest,EXPENSE\n"
                        + "tx-valid-001,45.00,2026-04-25,Marketing,Gültige Zeile,guest,EXPENSE\n",
                StandardCharsets.UTF_8);

        String result = service.importFromCsv(csvFile);

        assertTrue(result.contains("Erfolgreich importiert: 1"));
        assertTrue(result.contains("Fehlerhafte Zeilen: 3"));

        assertEquals(1, repository.findAll().size());
        assertNotNull(repository.findById("tx-valid-001"));
    }

    @Test
    void importFromCsvRejectsDuplicateIds() throws IOException {
        StubTransactionRepository repository = new StubTransactionRepository();
        TransactionService service = new TransactionService(repository);

        repository.save(new Transaction(
                "tx-duplicate",
                BigDecimal.valueOf(10.00),
                java.time.LocalDate.parse("2026-04-20"),
                "Events",
                "Bestehende Transaktion",
                "guest",
                TransactionType.EXPENSE
        ));

        Path csvFile = Files.createTempFile("transactions-duplicate", ".csv");
        Files.writeString(csvFile,
                "id,amount,date,category,description,memberId,type\n"
                        + "tx-duplicate,25.50,2026-04-21,Events,Doppelte ID,guest,EXPENSE\n",
                StandardCharsets.UTF_8);

        String result = service.importFromCsv(csvFile);

        assertTrue(result.contains("Erfolgreich importiert: 0"));
        assertTrue(result.contains("Fehlerhafte Zeilen: 1"));
        assertTrue(result.contains("existiert bereits"));

        assertEquals(1, repository.findAll().size());
    }

    @Test
    void importFromCsvKeepsUmlautsAndSpecialCharacters() throws IOException {
        StubTransactionRepository repository = new StubTransactionRepository();
        TransactionService service = new TransactionService(repository);

        Path csvFile = Files.createTempFile("transactions-umlauts", ".csv");
        Files.writeString(csvFile,
                "id,amount,date,category,description,memberId,type\n"
                        + "tx-umlaut-001,33.30,2026-04-22,Verpflegung,Getränke für Zürich-Event,guest,EXPENSE\n",
                StandardCharsets.UTF_8);

        service.importFromCsv(csvFile);

        Transaction transaction = repository.findById("tx-umlaut-001");

        assertNotNull(transaction);
        assertEquals("Getränke für Zürich-Event", transaction.getDescription());
    }

    @Test
    void importFromCsv_nullFile_throwsIllegalArgumentException() {
        TransactionService service = new TransactionService(new StubTransactionRepository());

        assertThrows(IllegalArgumentException.class,
                () -> service.importFromCsv(null));
    }

    @Test
    void importFromCsv_missingFile_throwsIllegalArgumentException() {
        TransactionService service = new TransactionService(new StubTransactionRepository());

        assertThrows(IllegalArgumentException.class,
                () -> service.importFromCsv(Path.of("does-not-exist.csv")));
    }

    @Test
    void importFromCsv_invalidType_isReportedAsError() throws IOException {
        StubTransactionRepository repository = new StubTransactionRepository();
        TransactionService service = new TransactionService(repository);

        Path csvFile = Files.createTempFile("transactions-invalid-type", ".csv");
        Files.writeString(csvFile,
                "id,amount,date,category,description,memberId,type\n"
                        + "tx-001,25.50,2026-04-20,Events,Test,guest,WRONG\n",
                StandardCharsets.UTF_8);

        String result = service.importFromCsv(csvFile);

        assertTrue(result.contains("Erfolgreich importiert: 0"));
        assertTrue(result.contains("Fehlerhafte Zeilen: 1"));
        assertTrue(result.contains("Typ 'WRONG' ist ungültig"));
        assertEquals(0, repository.findAll().size());
    }

    @Test
    void importFromCsv_emptyId_isReportedAsError() throws IOException {
        StubTransactionRepository repository = new StubTransactionRepository();
        TransactionService service = new TransactionService(repository);

        Path csvFile = Files.createTempFile("transactions-empty-id", ".csv");
        Files.writeString(csvFile,
                "id,amount,date,category,description,memberId,type\n"
                        + ",25.50,2026-04-20,Events,Leere ID,guest,EXPENSE\n",
                StandardCharsets.UTF_8);

        String result = service.importFromCsv(csvFile);

        assertTrue(result.contains("Fehlerhafte Zeilen: 1"));
        assertTrue(result.contains("ID darf nicht leer sein"));
        assertEquals(0, repository.findAll().size());
    }

    @Test
    void importFromCsv_emptyCategory_isReportedAsError() throws IOException {
        StubTransactionRepository repository = new StubTransactionRepository();
        TransactionService service = new TransactionService(repository);

        Path csvFile = Files.createTempFile("transactions-empty-category", ".csv");
        Files.writeString(csvFile,
                "id,amount,date,category,description,memberId,type\n"
                        + "tx-001,25.50,2026-04-20,,Leere Kategorie,guest,EXPENSE\n",
                StandardCharsets.UTF_8);

        String result = service.importFromCsv(csvFile);

        assertTrue(result.contains("Fehlerhafte Zeilen: 1"));
        assertTrue(result.contains("Kategorie darf nicht leer sein"));
        assertEquals(0, repository.findAll().size());
    }

    @Test
    void importFromCsv_emptyMemberId_isReportedAsError() throws IOException {
        StubTransactionRepository repository = new StubTransactionRepository();
        TransactionService service = new TransactionService(repository);

        Path csvFile = Files.createTempFile("transactions-empty-member", ".csv");
        Files.writeString(csvFile,
                "id,amount,date,category,description,memberId,type\n"
                        + "tx-001,25.50,2026-04-20,Events,Leere MemberId,,EXPENSE\n",
                StandardCharsets.UTF_8);

        String result = service.importFromCsv(csvFile);

        assertTrue(result.contains("Fehlerhafte Zeilen: 1"));
        assertTrue(result.contains("MemberId darf nicht leer sein"));
        assertEquals(0, repository.findAll().size());
    }

    @Test
    void importFromCsv_tooFewFields_isReportedAsError() throws IOException {
        StubTransactionRepository repository = new StubTransactionRepository();
        TransactionService service = new TransactionService(repository);

        Path csvFile = Files.createTempFile("transactions-too-few-fields", ".csv");
        Files.writeString(csvFile,
                "id,amount,date,category,description,memberId,type\n"
                        + "tx-001,25.50,2026-04-20\n",
                StandardCharsets.UTF_8);

        String result = service.importFromCsv(csvFile);

        assertTrue(result.contains("Fehlerhafte Zeilen: 1"));
        assertTrue(result.contains("Ungültige Anzahl Felder"));
        assertEquals(0, repository.findAll().size());
    }

    @Test
    void importFromCsv_quotedDescriptionWithComma_isImportedCorrectly() throws IOException {
        StubTransactionRepository repository = new StubTransactionRepository();
        TransactionService service = new TransactionService(repository);

        Path csvFile = Files.createTempFile("transactions-quoted", ".csv");
        Files.writeString(csvFile,
                "id,amount,date,category,description,memberId,type\n"
                        + "tx-quote,25.50,2026-04-20,Events,\"Apéro, Zürich\",guest,EXPENSE\n",
                StandardCharsets.UTF_8);

        String result = service.importFromCsv(csvFile);

        assertTrue(result.contains("Erfolgreich importiert: 1"));

        Transaction transaction = repository.findById("tx-quote");
        assertNotNull(transaction);
        assertEquals("Apéro, Zürich", transaction.getDescription());
    }

    private static class StubTransactionRepository extends TransactionRepository {

        private final List<Transaction> transactions = new ArrayList<>();

        StubTransactionRepository() {
            //super(true);
        }

        @Override
        public void save(Transaction transaction) {
            transactions.add(transaction);
        }

        @Override
        public Transaction findById(String id) {
            return transactions.stream()
                    .filter(t -> t.getId().equals(id))
                    .findFirst()
                    .orElse(null);
        }

        @Override
        public List<Transaction> findAll() {
            return transactions;
        }

        @Override
        public List<Transaction> findAllExpenses() {
            return findByType(TransactionType.EXPENSE);
        }

        @Override
        public List<Transaction> findByType(TransactionType type) {
            return transactions.stream()
                    .filter(t -> t.getType() == type)
                    .toList();
        }
    }
}