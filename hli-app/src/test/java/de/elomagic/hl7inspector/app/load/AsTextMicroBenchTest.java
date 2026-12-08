/*
 * HL7 Inspector
 *
 * Copyright © 2000-present Carsten Rambow (hl7inspector.dev@elomagic.de)
 */
package de.elomagic.hl7inspector.app.load;

import de.elomagic.hl7inspector.platform.utils.PlatformTool;
import de.elomagic.hl7inspector.shared.configuration.Frame;
import de.elomagic.hl7inspector.shared.configuration.ImportOptions.StreamFormat;
import de.elomagic.hl7inspector.shared.hl7.model.Message;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

class AsTextMicroBenchTest {

    private static final Path SAMPLE = Path.of("C:\\Users\\Flo\\Nextcloud\\HL7Inspector\\CursorAI\\ORU-CDA-ELGA.hl7");

    static boolean sampleExists() {
        return Files.isRegularFile(SAMPLE);
    }

    @Test
    @EnabledIf("sampleExists")
    void measureAsTextWriteReadParse() throws Exception {
        try (InputStream in = new BufferedInputStream(Files.newInputStream(SAMPLE))) {
            MessageFileInputStream parser = new MessageFileInputStream(in, StandardCharsets.UTF_8, StreamFormat.AUTO_DETECT, new Frame());
            Message m = parser.readMessage();

            long t0 = System.nanoTime();
            String text = m.asText();
            long t1 = System.nanoTime();
            Path f = PlatformTool.getInMemoryFolder().resolve(UUID.randomUUID() + ".hl7");
            Files.writeString(f, text, StandardCharsets.UTF_8);
            long t2 = System.nanoTime();
            byte[] bytes = Files.readAllBytes(f);
            long t3 = System.nanoTime();
            Message m2 = new Message();
            m2.parse(text);
            long t4 = System.nanoTime();

            System.out.printf("MICRO size=%d asText=%.3fs write=%.3fs readFile=%.3fs parse=%.3fs%n",
                    text.length(), (t1 - t0) / 1e9, (t2 - t1) / 1e9, (t3 - t2) / 1e9, (t4 - t3) / 1e9);
            System.out.printf("MICRO bytes=%d%n", bytes.length);
        }
    }

}
