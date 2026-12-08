/*
 * HL7 Inspector
 *
 * Copyright © 2000-present Carsten Rambow (hl7inspector.dev@elomagic.de)
 */
package de.elomagic.hl7inspector.app.load;

import de.elomagic.hl7inspector.platform.ui.ListModel;
import de.elomagic.hl7inspector.platform.ui.components.HighlighterPanel;
import de.elomagic.hl7inspector.platform.utils.PlatformTool;
import de.elomagic.hl7inspector.shared.configuration.Frame;
import de.elomagic.hl7inspector.shared.configuration.ImportOptions.StreamFormat;
import de.elomagic.hl7inspector.shared.hl7.model.Message;
import de.elomagic.hl7inspector.shared.hl7.model.MessageMETA;
import de.elomagic.hl7inspector.shared.io.MessageFileIO;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import javax.swing.SwingUtilities;
import javax.swing.text.html.HTMLDocument;
import java.awt.Color;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Simulates production import UI cost after perf fixes: non-unique ListModel,
 * batched EDT adds, throttled catch_message lines into HighlighterPanel.
 */
class ImportPerfUiBenchmarkTest {

    private static final Path SAMPLE = Path.of("C:\\Users\\Flo\\Nextcloud\\HL7Inspector\\CursorAI\\ORU-CDA-ELGA.hl7");
    private static final int UI_BATCH_SIZE = 32;
    private static final int TRACE_EVERY_N = 50;

    static boolean sampleExists() {
        return Files.isRegularFile(SAMPLE);
    }

    @Test
    @EnabledIf("sampleExists")
    void measureImportWithHighlighterAndBatchedModel() throws Exception {
        Charset encoding = StandardCharsets.UTF_8;
        ListModel<Message> model = new ListModel<>(false); // matches MessageListModel unique=false
        HighlighterPanel panel = createHighlighter();
        AtomicInteger count = new AtomicInteger();
        java.util.List<Message> pending = new java.util.ArrayList<>(UI_BATCH_SIZE);

        long t0 = System.nanoTime();
        try (InputStream in = new BufferedInputStream(Files.newInputStream(SAMPLE))) {
            MessageFileInputStream parser = new MessageFileInputStream(in, encoding, StreamFormat.AUTO_DETECT, new Frame());
            Message message;
            while ((message = parser.readMessage()) != null) {
                message.getMeta().setSourceFile(SAMPLE);
                message.getMeta().setEncoding(encoding);
                message.getMeta().setInMemory(true);
                message.getMeta().setSourceType(MessageMETA.SourceType.IN_MEMORY);

                Path file = PlatformTool.getInMemoryFolder().resolve(UUID.randomUUID() + ".hl7");
                message.getMeta().setFile(file);
                MessageFileIO.writeMessage(message, file);

                int n = count.incrementAndGet();
                if (n == 1 || n % TRACE_EVERY_N == 0) {
                    panel.addLine("catch_message #" + n);
                }

                pending.add(message);
                if (pending.size() >= UI_BATCH_SIZE) {
                    java.util.List<Message> batch = new java.util.ArrayList<>(pending);
                    pending.clear();
                    SwingUtilities.invokeAndWait(() -> model.addAll(batch));
                }

                if (n == 100 || n == 400 || n == 700 || n == 1000 || n == 1172) {
                    System.out.printf("IMPORT_UI checkpoint n=%d elapsed=%.2fs model=%d%n",
                            n, (System.nanoTime() - t0) / 1e9, model.size() + pending.size());
                }
            }
        }
        if (!pending.isEmpty()) {
            java.util.List<Message> batch = new java.util.ArrayList<>(pending);
            SwingUtilities.invokeAndWait(() -> model.addAll(batch));
        }
        System.out.printf("IMPORT_UI TOTAL messages=%d total=%.2fs%n", count.get(), (System.nanoTime() - t0) / 1e9);
        Assertions.assertTrue(count.get() >= 1100);
        Assertions.assertEquals(count.get(), model.size());
    }

    private HighlighterPanel createHighlighter() throws Exception {
        HighlighterPanel panel = new HighlighterPanel();
        SwingUtilities.invokeAndWait(() -> {
            panel.setContentType("text/html");
            panel.setEditable(false);
            Color c = panel.getForeground();
            String rgb = String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
            ((HTMLDocument) panel.getDocument()).getStyleSheet().addRule("body { color: " + rgb + "; }");
        });
        return panel;
    }

}
