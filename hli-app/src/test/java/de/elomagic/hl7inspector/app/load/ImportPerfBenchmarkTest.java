/*
 * HL7 Inspector
 *
 * Copyright © 2000-present Carsten Rambow (hl7inspector.dev@elomagic.de)
 */
package de.elomagic.hl7inspector.app.load;

import de.elomagic.hl7inspector.platform.ui.ListModel;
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
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Benchmarks import throughput for ORU-CDA-ELGA.hl7. Prints timings to stdout for before/after comparison.
 */
class ImportPerfBenchmarkTest {

    private static final Path SAMPLE = Path.of("C:\\Users\\Flo\\Nextcloud\\HL7Inspector\\CursorAI\\ORU-CDA-ELGA.hl7");

    static boolean sampleExists() {
        return Files.isRegularFile(SAMPLE);
    }

    @Test
    @EnabledIf("sampleExists")
    void measureImportPhases() throws Exception {
        Charset encoding = StandardCharsets.UTF_8;
        ListModel<Message> model = new ListModel<>(false);

        long tParse = 0;
        long tWrite = 0;
        long tEdtAdd = 0;
        AtomicInteger count = new AtomicInteger();
        List<Long> addAt = new ArrayList<>();

        long t0 = System.nanoTime();
        try (InputStream in = new BufferedInputStream(Files.newInputStream(SAMPLE))) {
            MessageFileInputStream parser = new MessageFileInputStream(in, encoding, StreamFormat.AUTO_DETECT, new Frame());
            Message message;
            while ((message = parser.readMessage()) != null) {
                long p0 = System.nanoTime();
                // parsing already done in readMessage; measure write+edt
                long p1 = System.nanoTime();
                tParse += (p1 - p0);

                message.getMeta().setSourceFile(SAMPLE);
                message.getMeta().setEncoding(encoding);
                message.getMeta().setInMemory(true);
                message.getMeta().setSourceType(MessageMETA.SourceType.IN_MEMORY);

                long w0 = System.nanoTime();
                Path file = PlatformTool.getInMemoryFolder().resolve(UUID.randomUUID() + ".hl7");
                message.getMeta().setFile(file);
                MessageFileIO.writeMessage(message, file);
                tWrite += System.nanoTime() - w0;

                Message captured = message;
                long e0 = System.nanoTime();
                SwingUtilities.invokeAndWait(() -> model.add(captured));
                tEdtAdd += System.nanoTime() - e0;

                int n = count.incrementAndGet();
                if (n == 100 || n == 400 || n == 700 || n == 1000 || n == 1172) {
                    addAt.add(System.nanoTime() - t0);
                    System.out.printf("IMPORT checkpoint n=%d elapsed=%.2fs model=%d%n",
                            n, (System.nanoTime() - t0) / 1e9, model.size());
                }
            }
        }
        long total = System.nanoTime() - t0;
        System.out.printf("IMPORT TOTAL messages=%d total=%.2fs parse=%.2fs write=%.2fs edtAdd=%.2fs%n",
                count.get(), total / 1e9, tParse / 1e9, tWrite / 1e9, tEdtAdd / 1e9);
        for (int i = 0; i < addAt.size(); i++) {
            System.out.printf("IMPORT checkpoint[%d]=%.2fs%n", i, addAt.get(i) / 1e9);
        }

        Assertions.assertTrue(count.get() >= 1100);
        Assertions.assertEquals(count.get(), model.size());
    }

}
