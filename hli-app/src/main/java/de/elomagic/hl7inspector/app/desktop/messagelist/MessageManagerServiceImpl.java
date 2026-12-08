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

import de.elomagic.hl7inspector.platform.utils.PlatformTool;
import de.elomagic.hl7inspector.shared.hl7.model.Message;
import de.elomagic.hl7inspector.shared.io.MessageFileIO;
import de.elomagic.hl7inspector.shared.services.MessageManagerService;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.swing.SwingUtilities;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class MessageManagerServiceImpl implements MessageManagerService {

    private static final Logger LOGGER = LogManager.getLogger(MessageManagerServiceImpl.class);

    private final MessageListModel listModel;
    private final MessageSelectionModel selectionModel;

    public @Autowired MessageManagerServiceImpl(MessageListModel listModel, MessageSelectionModel selectionModel) {
        this.listModel = listModel;
        this.selectionModel = selectionModel;
    }

    @Override
    public @NotNull List<Message> getSelectedMessages() {
        return selectionModel.getSelectedMessages();
    }

    @Override
    public boolean add(@NotNull Message message) {
        // ReceiveSocketThread (and other callers) are not on the EDT. Mutating the Swing ListModel
        // off-EDT updates model.size() (sidebar counter) but leaves the JList visually empty —
        // same race as the multi-message import bug fixed in ReaderProgressDialog.
        persistInMemoryMessage(message);

        AtomicBoolean added = new AtomicBoolean(false);
        Runnable addOnEdt = () -> added.set(listModel.add(message));

        if (SwingUtilities.isEventDispatchThread()) {
            addOnEdt.run();
        } else {
            try {
                SwingUtilities.invokeAndWait(addOnEdt);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                LOGGER.error(ex.getMessage(), ex);
                return false;
            } catch (InvocationTargetException ex) {
                LOGGER.error(ex.getMessage(), ex);
                return false;
            }
        }

        return added.get();
    }

    /**
     * Write temp files on the caller thread (can be large CDA payloads). Doing this inside
     * {@link MessageListPanel#handleMessagesAddedEvent} while the model is mutated off the EDT
     * made the list look empty even though the counter advanced.
     */
    private void persistInMemoryMessage(@NotNull Message message) {
        try {
            if (message.getMeta().isInMemory() && !message.getMeta().isFileExists()) {
                if (message.getMeta().getEncoding() == null) {
                    message.getMeta().setEncoding(StandardCharsets.UTF_8);
                }
                Path file = PlatformTool.getInMemoryFolder().resolve(UUID.randomUUID() + ".hl7");
                message.getMeta().setFile(file);
                MessageFileIO.writeMessage(message, file);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }

}
