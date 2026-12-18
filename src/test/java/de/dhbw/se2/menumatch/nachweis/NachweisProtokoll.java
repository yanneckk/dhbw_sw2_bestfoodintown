package de.dhbw.se2.menumatch.nachweis;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;

/**
 * JUnit extension that writes a Markdown evidence report (Nachweis) per test class into the folder
 * {@code nachweise/}. Each test annotated with {@link Testfall} becomes one row with input, expected and
 * actual result and the verdict. The reports can be copied into the appendix of the feasibility study.
 */
public class NachweisProtokoll implements TestWatcher, AfterAllCallback {

    private static final Map<String, String> TATSAECHLICH = new ConcurrentHashMap<>();
    private static final Map<String, List<String>> DETAILS = new ConcurrentHashMap<>();

    private final List<Eintrag> eintraege = new ArrayList<>();

    /** Stores the observed result for the currently running scenario. */
    public static void tatsaechlich(String testfallId, String ergebnis) {
        TATSAECHLICH.put(testfallId, ergebnis);
    }

    /** Stores additional evidence (e.g. the JSON response) shown below the table. */
    public static void detail(String testfallId, String text) {
        DETAILS.computeIfAbsent(testfallId, k -> new ArrayList<>()).add(text);
    }

    @Override
    public void testSuccessful(ExtensionContext context) {
        erfasse(context, "BESTANDEN", null);
    }

    @Override
    public void testFailed(ExtensionContext context, Throwable ursache) {
        erfasse(context, "FEHLGESCHLAGEN", ursache.getMessage());
    }

    @Override
    public void testAborted(ExtensionContext context, Throwable ursache) {
        erfasse(context, "ABGEBROCHEN", ursache.getMessage());
    }

    private synchronized void erfasse(ExtensionContext context, String urteil, String fehler) {
        Optional<Testfall> testfall = context.getTestMethod().map(m -> m.getAnnotation(Testfall.class));
        if (testfall.isEmpty()) {
            return;
        }
        Testfall t = testfall.get();
        String ergebnis = TATSAECHLICH.getOrDefault(t.id(), "-");
        if (fehler != null) {
            ergebnis = ergebnis + " / Fehler: " + fehler.replace('\n', ' ');
        }
        eintraege.add(new Eintrag(t, context.getTestMethod().map(Method::getName).orElse("?"), ergebnis, urteil));
    }

    @Override
    public synchronized void afterAll(ExtensionContext context) throws Exception {
        if (eintraege.isEmpty()) {
            return;
        }
        Path verzeichnis = Path.of(System.getProperty("nachweise.verzeichnis", "nachweise"));
        Files.createDirectories(verzeichnis);
        String klasse = context.getRequiredTestClass().getSimpleName();
        Path datei = verzeichnis.resolve(klasse + ".md");

        eintraege.sort(Comparator.comparing(e -> e.testfall().id()));
        StringBuilder md = new StringBuilder();
        md.append("# Nachweis ").append(klasse).append("\n\n");
        md.append("Ausgefuehrt am ")
                .append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")))
                .append(" mit `").append(System.getProperty("java.vm.name")).append(' ')
                .append(System.getProperty("java.version")).append("`\n\n");
        md.append("| ID | Ablauf | Eingabe | Erwartetes Ergebnis | Tatsaechliches Ergebnis | Urteil |\n");
        md.append("|----|--------|---------|---------------------|-------------------------|--------|\n");
        for (Eintrag e : eintraege) {
            md.append("| ").append(e.testfall().id())
                    .append(" | ").append(e.testfall().ablauf())
                    .append(" | ").append(zelle(e.testfall().eingabe()))
                    .append(" | ").append(zelle(e.testfall().erwartet()))
                    .append(" | ").append(zelle(e.ergebnis()))
                    .append(" | **").append(e.urteil()).append("** |\n");
        }
        for (Eintrag e : eintraege) {
            List<String> details = DETAILS.get(e.testfall().id());
            if (details == null) {
                continue;
            }
            md.append("\n## ").append(e.testfall().id()).append(" (").append(e.methode()).append(")\n\n");
            for (String detail : details) {
                md.append("```\n").append(detail).append("\n```\n\n");
            }
        }
        Files.writeString(datei, md.toString(), StandardCharsets.UTF_8);
        System.out.println("Nachweis geschrieben: " + datei.toAbsolutePath());
    }

    private static String zelle(String text) {
        return text.replace("|", "\\|").replace("\n", " ");
    }

    private record Eintrag(Testfall testfall, String methode, String ergebnis, String urteil) {
    }

    static {
        // Reports must be writable even if the directory property points to a relative path
        try {
            Files.createDirectories(Path.of(System.getProperty("nachweise.verzeichnis", "nachweise")));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
