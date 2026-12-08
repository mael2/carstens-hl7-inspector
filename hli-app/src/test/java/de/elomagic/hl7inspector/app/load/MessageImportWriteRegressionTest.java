/*
 * HL7 Inspector
 *
 * Copyright © 2000-present Carsten Rambow (hl7inspector.dev@elomagic.de)
 *
 * This file is part of HL7 Inspector.
 *
 * HL7 Inspector is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * HL7 Inspector is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with HL7 Inspector. If not, see <https://www.gnu.org/licenses/>.
 */
package de.elomagic.hl7inspector.app.load;

import de.elomagic.hl7inspector.shared.configuration.Frame;
import de.elomagic.hl7inspector.shared.configuration.ImportOptions.StreamFormat;
import de.elomagic.hl7inspector.shared.hl7.model.Message;
import de.elomagic.hl7inspector.shared.hl7.model.MessageMETA;
import de.elomagic.hl7inspector.shared.io.MessageFileIO;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

class MessageImportWriteRegressionTest {

    @Test
    void multiMessageImportKeepsEncodingAndWritesTempFiles() throws Exception {
        Charset encoding = StandardCharsets.UTF_8;
        String content = "MSH|^~\\&|A|B|C|D|20200101010101||ORU^R01|1|P|2.5\rPID|1\r\r"
                + "MSH|^~\\&|A|B|C|D|20200101010102||ORU^R01|2|P|2.5\rPID|1\r\r"
                + "MSH|^~\\&|A|B|C|D|20200101010103||ORU^R01|3|P|2.5\rPID|1\r";

        Path tempDir = Files.createTempDirectory("hli-import-mini-");
        int written = 0;

        try (InputStream in = new ByteArrayInputStream(content.getBytes(encoding))) {
            MessageFileInputStream parser = new MessageFileInputStream(in, encoding, StreamFormat.AUTO_DETECT, new Frame());
            Message message;
            int count = 0;
            while ((message = parser.readMessage()) != null) {
                count++;
                // Same meta rules as MessageImportThread for multi-message files
                message.getMeta().setFile(null);
                message.getMeta().setEncoding(encoding);
                message.getMeta().setInMemory(true);
                message.getMeta().setSourceType(MessageMETA.SourceType.IN_MEMORY);

                Assertions.assertNotNull(message.getMeta().getEncoding());

                Path file = tempDir.resolve(UUID.randomUUID() + ".hl7");
                message.getMeta().setFile(file);
                MessageFileIO.writeMessage(message, file);
                Assertions.assertTrue(Files.size(file) > 0);
                written++;
            }
            Assertions.assertEquals(3, count);
            Assertions.assertEquals(3, written);
        } finally {
            try (var stream = Files.list(tempDir)) {
                stream.forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (Exception ignored) {
                        // ignore
                    }
                });
            }
            Files.deleteIfExists(tempDir);
        }
    }

    @Test
    void nullEncodingWouldNpeOnWriteString() {
        Assertions.assertThrows(NullPointerException.class, () ->
                Files.writeString(Files.createTempFile("hli-npe-", ".hl7"), "MSH|^~\\&", (Charset) null));
    }

}
