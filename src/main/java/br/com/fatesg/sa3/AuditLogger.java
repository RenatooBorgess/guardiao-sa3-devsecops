package br.com.fatesg.sa3;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

/** Auditoria append-only com encadeamento SHA-256. */
public final class AuditLogger {
    private final Path path;
    private String previousHash = "GENESIS";
    public AuditLogger(String file) throws IOException {
        path = Path.of(file);
        if (path.getParent() != null) Files.createDirectories(path.getParent());
        if (Files.exists(path) && Files.size(path) > 0) {
            String last = Files.readAllLines(path).stream().reduce((a,b) -> b).orElse("");
            int marker = last.lastIndexOf("\"hash\":\"");
            if (marker >= 0) {
                int start = marker + 8, end = last.indexOf('"', start);
                if (end > start) previousHash = last.substring(start, end);
            }
        }
        if (!Files.exists(path)) Files.createFile(path);
    }
    public synchronized void record(String user, String role, String operation, String outcome,
                                    String detail, String source) {
        String id = UUID.randomUUID().toString();
        String timestamp = Instant.now().toString();
        String safe = "{\"id\":\"" + esc(id) + "\",\"timestamp\":\"" + esc(timestamp)
                + "\",\"user\":\"" + esc(user) + "\",\"role\":\"" + esc(role)
                + "\",\"operation\":\"" + esc(operation) + "\",\"outcome\":\"" + esc(outcome)
                + "\",\"detail\":\"" + esc(detail) + "\",\"source\":\"" + esc(source)
                + "\",\"previousHash\":\"" + previousHash + "\"";
        String hash = sha256(safe);
        String line = safe + ",\"hash\":\"" + hash + "\"}";
        try {
            Files.writeString(path, line + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            previousHash = hash;
        } catch (IOException e) {
            throw new IllegalStateException("Falha crítica ao persistir auditoria", e);
        }
    }
    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }
    private static String sha256(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }
}