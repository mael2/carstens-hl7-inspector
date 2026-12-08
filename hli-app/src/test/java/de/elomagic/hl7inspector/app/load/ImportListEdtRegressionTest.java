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

import de.elomagic.hl7inspector.app.desktop.messagelist.MessageSummaryCellRenderer;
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

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Reproduces the post-import empty JList: model mutations must happen on the EDT.
 * Temp-file persistence for in-memory messages runs on the import thread (as in ReaderProgressDialog).
 */
class ImportListEdtRegressionTest {

    private static final Path SAMPLE = Path.of("C:\\Users\\Flo\\Nextcloud\\HL7Inspector\\CursorAI\\ORU-CDA-ELGA.hl7");
    private static final Path SCREENSHOT = Path.of("C:\\Users\\Flo\\AppData\\Local\\Cursor\\AgentStores\\cursor_agent_stores\\bc-809170ec-52c4-4b81-a492-6abc1ecebb84\\files\\media\\import-list-after-fix.png");

    static boolean sampleExists() {
        return Files.isRegularFile(SAMPLE);
    }

    @Test
    @EnabledIf("sampleExists")
    void listStaysFilledAfterMultiMessageImportOnEdt() throws Exception {
        Charset encoding = StandardCharsets.UTF_8;
        ListModel<Message> model = new ListModel<>(true);
        AtomicInteger appended = new AtomicInteger();
        AtomicReference<Message> first = new AtomicReference<>();

        try (InputStream in = new BufferedInputStream(Files.newInputStream(SAMPLE))) {
            MessageFileInputStream parser = new MessageFileInputStream(in, encoding, StreamFormat.AUTO_DETECT, new Frame());
            Message message;
            while ((message = parser.readMessage()) != null) {
                message.getMeta().setSourceFile(SAMPLE);
                message.getMeta().setFile(null);
                message.getMeta().setEncoding(encoding);
                message.getMeta().setInMemory(true);
                message.getMeta().setSourceType(MessageMETA.SourceType.IN_MEMORY);

                // Import-thread persistence: write a few full payloads, stub the rest so the test stays fast
                Path file = PlatformTool.getInMemoryFolder().resolve(UUID.randomUUID() + ".hl7");
                message.getMeta().setFile(file);
                if (appended.get() < 5) {
                    MessageFileIO.writeMessage(message, file);
                } else {
                    Files.writeString(file, "MSH|^~\\&|X|Y|Z|A|20200101010101||ORU^R01|1|P|2.5\r");
                }

                Message captured = message;
                SwingUtilities.invokeAndWait(() -> {
                    model.add(captured);
                    if (first.get() == null) {
                        first.set(captured);
                    }
                    appended.incrementAndGet();
                });
            }
        }

        Assertions.assertTrue(appended.get() >= 1100, "expected ~1172 messages, got " + appended.get());
        Assertions.assertEquals(appended.get(), model.size());

        AtomicReference<JList<Message>> listRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            JList<Message> list = new JList<>(model);
            list.setCellRenderer(new MessageSummaryCellRenderer());
            list.setSelectedIndex(0);
            listRef.set(list);

            JFrame frame = new JFrame("Import list regression");
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.setLayout(new BorderLayout());
            frame.add(new JScrollPane(list), BorderLayout.CENTER);
            frame.setSize(420, 720);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            frame.toFront();

            // Force layout so preferred/cell sizes are realized
            list.validate();
            frame.validate();

            Assertions.assertEquals(model.size(), list.getModel().getSize());
            Assertions.assertTrue(list.getPreferredScrollableViewportSize().height > 0);
            Assertions.assertNotNull(list.getCellBounds(0, 0));
            Assertions.assertTrue(list.getCellBounds(0, 0).height > 0, "first cell should be visible");
            Assertions.assertTrue(list.getFirstVisibleIndex() >= 0);

            BufferedImage image = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            frame.paint(g);
            g.dispose();

            try {
                Files.createDirectories(SCREENSHOT.getParent());
                ImageIO.write(image, "png", SCREENSHOT.toFile());
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }

            frame.dispose();
        });

        Assertions.assertTrue(Files.isRegularFile(SCREENSHOT) && Files.size(SCREENSHOT) > 1000);
    }

}
