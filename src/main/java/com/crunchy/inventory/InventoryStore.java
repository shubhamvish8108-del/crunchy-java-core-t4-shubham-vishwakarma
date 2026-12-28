package com.crunchy.inventory;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Persistence. Policy decisions (documented in TESTING.md):
 *  - Missing file on startup  -> start empty, not an error.
 *  - Corrupt line on load     -> skip that line, report a warning, and keep a backup copy of the
 *                                original file so no data is silently destroyed.
 *  - Save                     -> write temp file, then atomically move over the real file.
 */
public class InventoryStore {
    private final Path file;
    private final List<String> warnings = new ArrayList<>();

    public InventoryStore(Path file) { this.file = file; }

    public List<String> warnings() { return warnings; }

    public List<Item> load() throws IOException {
        warnings.clear();
        List<Item> items = new ArrayList<>();
        if (!Files.exists(file)) {
            return items;
        }
        boolean sawCorruption = false;
        try (BufferedReader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            int lineNo = 0;
            while ((line = in.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) continue;
                if (lineNo == 1 && line.startsWith("\uFEFF")) line = line.substring(1);
                try {
                    items.add(CsvCodec.decode(line, lineNo));
                } catch (CorruptDataException e) {
                    warnings.add(e.getMessage() + " (skipped)");
                    sawCorruption = true;
                }
            }
        } catch (CharacterCodingException e) {
            // Not valid UTF-8: treat the whole file as unreadable, but never lose it.
            backup();
            warnings.add("File is not valid text; a backup was kept and the inventory starts empty.");
            return new ArrayList<>();
        }
        if (sawCorruption) {
            backup();
            warnings.add("A backup of the original file was saved as " + backupPath().getFileName());
        }
        return items;
    }

    public void save(List<Item> items) throws IOException {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try (BufferedWriter out = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            for (Item item : items) {
                out.write(CsvCodec.encode(item));
                out.newLine();
            }
        }
        try {
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private Path backupPath() { return file.resolveSibling(file.getFileName() + ".corrupt-backup"); }

    private void backup() throws IOException {
        Files.copy(file, backupPath(), StandardCopyOption.REPLACE_EXISTING);
    }
}
