package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.repository;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.BaseModel;

/**
 * Abstract base repository for CSV-based persistence.
 *
 * <p>Handles all common file I/O operations. Subclasses only need to implement
 * serialization/deserialization logic specific to their entity type.</p>
 * 
 * @param <T> the entity type extending BaseModel
 * 
 * @author Team 5
 * @version 1.0
 * @since 13.04.2026
 */
public abstract class AbstractRepository<T extends BaseModel> {

    private static final Logger LOG = Logger.getLogger(AbstractRepository.class.getName());

    protected final String entityName;
    protected final Path csvPath;

    /**
     * Returns the CSV header line for this entity type.
     * 
     * @return CSV header (e.g., "id,name,email")
     */
    protected abstract String getCsvHeader();

    /**
     * Serializes an entity to a CSV line.
     * 
     * @param entity the entity to serialize
     * @return CSV line representation
     */
    protected abstract String serializeToCsv(T entity);

    /**
     * Deserializes a CSV line to an entity.
     * 
     * @param line the CSV line to parse
     * @return the deserialized entity
     * @throws IllegalArgumentException if the line cannot be parsed
     */
    protected abstract T deserializeFromCsv(String line);

    /**
     * Creates a new repository and initializes the CSV file if needed.
     */
    public AbstractRepository() {
        this.entityName = getClass().getSimpleName().replace("Repository", "");

        Path directory = Paths.get(System.getProperty("user.dir"),
                "src", "main", "resources",
                "ch", "zhaw", "zh", "budget", "pm3fs26it24ta_winteam5", "data");
        this.csvPath = directory.resolve(entityName.toLowerCase() + ".csv");

        initializeCsvFile(directory);
    }

    /**
     * Constructor for unit tests that bypasses CSV file initialization.
     * Subclasses used as test stubs should call {@code super(true)}.
     *
     * @param skipFileInit if true, skips CSV file creation
     */
    protected AbstractRepository(boolean skipFileInit) {
        this.entityName = getClass().getSimpleName().replace("Repository", "");
        this.csvPath = null;
    }
    
    /**
     * Saves an entity to the CSV file. If an entity with the same ID already exists,
     * it is replaced (updated). Otherwise, it is appended.
     *
     * @param entity the entity to save or update
     */
    public void save(T entity) {
        if (entity == null) {
            throw new IllegalArgumentException(entityName + " must not be null.");
        }

        List<T> all = findAll();
        boolean found = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId().equals(entity.getId())) {
                all.set(i, entity);
                found = true;
                break;
            }
        }

        if (found) {
            rewriteAll(all);
            logOperation("updated", entity);
        } else {
            // Append new entry
            String line = serializeToCsv(entity);
            try (BufferedWriter writer = Files.newBufferedWriter(
                    csvPath, StandardCharsets.UTF_8,
                    StandardOpenOption.APPEND, StandardOpenOption.CREATE)) {
                writer.write(line);
                writer.newLine();
                logOperation("saved", entity);
            } catch (IOException e) {
                throw new UncheckedIOException(entityName + " could not be saved.", e);
            }
        }
    }

    /**
     * Finds an entity by its ID (String version).
     *
     * @param id the entity ID
     * @return the entity, or {@code null} if not found
     */
    public T findById(String id) {
        return findAll().stream()
                .filter(e -> e.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    /**
     * Updates an existing entity in the CSV file by replacing the row with matching ID.
     *
     * @param entity the entity with updated values (must already exist)
     * @throws IllegalArgumentException if no entity with this ID exists
     */
    public void update(T entity) {
        List<T> all = findAll();
        boolean found = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId().equals(entity.getId())) {
                all.set(i, entity);
                found = true;
                break;
            }
        }
        if (!found) {
            throw new IllegalArgumentException(entityName + " with id " + entity.getId() + " not found.");
        }
        rewriteAll(all);
        logOperation("updated", entity);
    }

    /**
     * Deletes an entity from the CSV file.
     *
     * <p>This rewrites the entire file without the deleted entity.</p>
     *
     * @param entity the entity to delete
     */
    public void delete(T entity) {
        if (entity == null) {
            return;
        }

        List<T> allEntities = findAll();
        allEntities.removeIf(e -> e.getId().equals(entity.getId()));
        rewriteAll(allEntities);
        logOperation("deleted", entity);
    }

    private void rewriteAll(List<T> entities) {
        try (BufferedWriter writer = Files.newBufferedWriter(
                csvPath, StandardCharsets.UTF_8,
                StandardOpenOption.TRUNCATE_EXISTING)) {
            writer.write(getCsvHeader());
            writer.newLine();
            for (T e : entities) {
                writer.write(serializeToCsv(e));
                writer.newLine();
            }
        } catch (IOException e) {
            throw new UncheckedIOException(entityName + " could not be rewritten.", e);
        }
    }

    /**
     * Loads all entities from the CSV file.
     *
     * <p>Lines that cannot be parsed are skipped and logged as warnings.</p>
     *
     * @return list of all entities; never {@code null}
     */
    public List<T> findAll() {
        List<T> result = new ArrayList<>();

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
                if (line.isBlank()) {
                    continue;
                }

                try {
                    result.add(deserializeFromCsv(line));
                } catch (Exception e) {
                    LOG.log(Level.WARNING, "Row could not be parsed (skipped): {0}", line);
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
    public Path getCsvFilePath() {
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
                    writer.write(getCsvHeader());
                    writer.newLine();
                }
                LOG.log(Level.INFO, "CSV file created: {0}", csvPath);
            }
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "CSV file could not be initialized", e);
            throw new UncheckedIOException("Data store could not be initialized.", e);
        }
    }

    /**
     * Logs a repository operation.
     *
     * @param operation the operation name (e.g., "saved", "deleted")
     * @param entity the entity involved
     */
    protected void logOperation(String operation, T entity) {
        LOG.log(Level.INFO, "{0}: {1} {2}", new Object[]{entityName, operation, entity});
    }
}
