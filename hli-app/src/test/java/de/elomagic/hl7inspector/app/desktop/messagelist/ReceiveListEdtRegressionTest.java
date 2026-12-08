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
package de.elomagic.hl7inspector.app.desktop.messagelist;

import de.elomagic.hl7inspector.platform.events.EventMessengerProcessor;
import de.elomagic.hl7inspector.shared.hl7.model.Message;
import de.elomagic.hl7inspector.shared.hl7.model.MessageMETA;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * ReceiveSocketThread calls MessageManagerService.add off the EDT. The model size (sidebar
 * counter) advances, but the JList stays empty unless adds are marshalled onto the EDT.
 */
class ReceiveListEdtRegressionTest {

    @Test
    void receivedMessagesVisibleOnListAfterBackgroundAdd() throws Exception {
        EventMessengerProcessor events = new EventMessengerProcessor(e -> { /* no-op */ });
        MessageListModel model = new MessageListModel(events);
        MessageSelectionModel selection = new MessageSelectionModel(model);
        MessageManagerServiceImpl service = new MessageManagerServiceImpl(model, selection);

        AtomicReference<JList<Message>> listRef = new AtomicReference<>();
        AtomicInteger counterReads = new AtomicInteger();
        CountDownLatch uiReady = new CountDownLatch(1);

        SwingUtilities.invokeAndWait(() -> {
            JList<Message> list = new JList<>(model);
            list.setCellRenderer(new MessageSummaryCellRenderer());
            listRef.set(list);

            JFrame frame = new JFrame("Receive list regression");
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.setLayout(new BorderLayout());
            frame.add(new JScrollPane(list), BorderLayout.CENTER);
            frame.setSize(420, 480);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            frame.validate();
            uiReady.countDown();
        });

        Assertions.assertTrue(uiReady.await(5, TimeUnit.SECONDS));

        // Simulate ReceiveSocketThread: add from a non-EDT worker
        int messageCount = 8;
        CountDownLatch added = new CountDownLatch(1);
        Thread receiver = new Thread(() -> {
            try {
                for (int i = 0; i < messageCount; i++) {
                    Message message = new Message();
                    message.parse("MSH|^~\\&|SEND|FAC|RECV|FAC|2020010112000" + i
                            + "||ORU^R01|ID" + i + "|P|2.5\rPID|||PAT" + i + "||Test^Patient\r");
                    message.getMeta().setEncoding(StandardCharsets.UTF_8);
                    message.getMeta().setInMemory(true);
                    message.getMeta().setSourceType(MessageMETA.SourceType.IP_SOCKET);
                    Assertions.assertTrue(service.add(message));
                }
            } finally {
                added.countDown();
            }
        }, "simulated-receive-socket");
        receiver.setDaemon(true);
        receiver.start();
        Assertions.assertTrue(added.await(30, TimeUnit.SECONDS), "receive adds timed out");
        receiver.join(5_000);

        SwingUtilities.invokeAndWait(() -> {
            JList<Message> list = listRef.get();
            counterReads.set(model.size());
            list.validate();

            Assertions.assertEquals(messageCount, model.size(), "model size (counter source)");
            Assertions.assertEquals(messageCount, list.getModel().getSize(), "JList model size");
            Assertions.assertNotNull(list.getCellBounds(0, 0), "first cell bounds");
            Assertions.assertTrue(list.getCellBounds(0, 0).height > 0, "first cell visible");
            Assertions.assertTrue(list.getFirstVisibleIndex() >= 0);

            // Selection must work so send can pick messages
            list.setSelectedIndex(0);
            selection.setSelectionInterval(0, 0);
            List<Message> selected = new ArrayList<>(selection.getSelectedMessages());
            Assertions.assertEquals(1, selected.size());

            ((JFrame) SwingUtilities.getWindowAncestor(list)).dispose();
        });

        Assertions.assertEquals(messageCount, counterReads.get());
    }

}
