/*
 * HL7 Inspector - Platform
 *
 * Copyright © 2000-present Carsten Rambow (hl7inspector.dev@elomagic.de)
 */
package de.elomagic.hl7inspector.platform.utils;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

class PlatformToolInMemoryCleanupTest {

    @Test
    void clearsInMemoryFolderAndIgnoresMissingPath() throws Exception {
        Path folder = PlatformTool.getInMemoryFolder();
        Path file = folder.resolve("cleanup-test-" + System.nanoTime() + ".hl7");
        Files.writeString(file, "MSH|^~\\&|A|B|C|D|20200101120000||ACK|1|P|2.5\r");
        Assertions.assertTrue(Files.isRegularFile(file));

        PlatformTool.clearInMemoryFolderQuietly();

        Assertions.assertFalse(Files.exists(file), "temp message file should be deleted");
        Assertions.assertFalse(Files.isDirectory(folder), "inmemory folder should be removed when empty");

        // Second call must stay fault-tolerant when the folder is already gone
        PlatformTool.clearInMemoryFolderQuietly();
    }

}
