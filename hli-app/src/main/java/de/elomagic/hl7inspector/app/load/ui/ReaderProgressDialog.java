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
package de.elomagic.hl7inspector.app.load.ui;

import de.elomagic.hl7inspector.app.desktop.messagelist.MessageListModel;
import de.elomagic.hl7inspector.app.desktop.messagelist.MessageListPanel;
import de.elomagic.hl7inspector.app.load.MessageImportEvent;
import de.elomagic.hl7inspector.app.load.MessageImportListener;
import de.elomagic.hl7inspector.app.load.MessageImportThread;
import de.elomagic.hl7inspector.app.profiles.validate.ValidatorService;
import de.elomagic.hl7inspector.platform.ui.FormBuilder;
import de.elomagic.hl7inspector.platform.ui.SimpleDialog;
import de.elomagic.hl7inspector.platform.ui.components.MyBaseDialog;
import de.elomagic.hl7inspector.platform.ui.themes.IconThemeManager;
import de.elomagic.hl7inspector.platform.utils.LocaleTool;
import de.elomagic.hl7inspector.platform.utils.PlatformTool;
import de.elomagic.hl7inspector.shared.configuration.ImportOptions;
import de.elomagic.hl7inspector.shared.configuration.SharedConfiguration;
import de.elomagic.hl7inspector.shared.hl7.model.Message;
import de.elomagic.hl7inspector.shared.io.MessageFileIO;
import de.elomagic.hl7inspector.shared.ui.CharacterMonitorTabPanel;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class ReaderProgressDialog extends JDialog implements MessageImportListener {

    private static final Logger LOGGER = LogManager.getLogger(ReaderProgressDialog.class);
    private static final int UI_BATCH_SIZE = 32;
    private static final int TRACE_EVERY_N_MESSAGES = 50;

    private final JLabel lblSource = new JLabel();
    private final JLabel lblSize = new JLabel("?");
    private final JLabel lblMessages = new JLabel("0");
    private final JLabel lblBytes = new JLabel("0");
    private final JPanel buttonPanel = new JPanel(new FlowLayout());
    private final JProgressBar bar = new JProgressBar(SwingConstants.HORIZONTAL);
    private final JButton btAbort = new JButton(LocaleTool.get("abort"));

    private final transient BeanFactory beanFactory;
    private final List<Message> pendingMessages = new ArrayList<>(UI_BATCH_SIZE);
    private transient Message firstMessage;
    private transient MessageImportThread importThread;
    private int messagesAppended;
    private int messagesSeen;
    private boolean userAbort = false;


    private @Autowired MessageListPanel messageListPanel;

    private @Autowired
    MessageListModel messageListModel;
    @Autowired
    @Qualifier(CharacterMonitorTabPanel.NAME)
    private CharacterMonitorTabPanel inputTrace;

    @Autowired
    public ReaderProgressDialog(BeanFactory beanFactory) {
        super(MyBaseDialog.getFocusedWindow());

        this.beanFactory = beanFactory;
    }

    @PostConstruct
    private void init() {
        setTitle(LocaleTool.get("file_reading_progress"));
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setIconImage(IconThemeManager.getImage("hl7inspector-32.png"));
        setLayout(new BorderLayout());

        lblSource.getFont().deriveFont(Font.BOLD);
        bar.setIndeterminate(true);

        btAbort.addActionListener(e ->  userAbort = true);

        buttonPanel.add(btAbort);

        JPanel panel = FormBuilder.createBuilder()
                .addSection("source", 10)
                .addRow("name", lblSource, 9, 1)
                .addRow("size", lblSize, 9, 1)
                .addRowSpacer(10)

                .addSection("progress", 10)
                .add("message", lblMessages, 1, 0)
                .addRow("size", lblBytes)
                .addRow(bar, 10, 1)
                .addRow(buttonPanel, 10, 1)

                .addRowSpacer()
                .build();

        getContentPane().add(panel, BorderLayout.CENTER);

        pack();

        setSize(400, getPreferredSize() == null ? 230 : getPreferredSize().height);
    }

    private boolean hasToFilter(Message message, ImportOptions options) {
        boolean ignore = false;
        if(!options.getPhrase().isEmpty()) {
            String m = options.isCaseSensitive() ? message.asText() : message.asText().toUpperCase();
            String phrase = options.isCaseSensitive() ? options.getPhrase() : options.getPhrase().toUpperCase();

            if(!options.isUseRegExpr()) {
                boolean found = (m.contains(phrase));
                ignore = ((!found && !options.isNegReg())
                        || found && options.isNegReg());
            } else {
                boolean found = m.matches(phrase);

                ignore = ((!found && !options.isNegReg())
                        || found && options.isNegReg());
            }
        }

        return ignore;
    }

    public void importStarted(MessageImportEvent event) {
        messagesAppended = 0;
        messagesSeen = 0;
        firstMessage = null;
        userAbort = false;
        pendingMessages.clear();
        importThread = event.getSource();
    }

    public void importDone(MessageImportEvent event) {
        ImportOptions options = event.getSource().getOptions();
        flushPendingMessages(options, event.getBytesRead());

        // Selection and dialog close must run on the EDT; the import thread must not touch Swing models.
        SwingUtilities.invokeLater(() -> {
            setVisible(false);

            int index = firstMessage == null ? -1 : messageListModel.indexOf(firstMessage);
            if (index != -1) {
                messageListPanel.getSelectionModel().setSelectionInterval(index, index);
            }

            inputTrace.addLine(LocaleTool.get("import_done"));
            if (!event.getSource().isAlive() && userAbort) {
                SimpleDialog.info(LocaleTool.get("import_abort_by_user"));
            }
        });
    }

    @Override
    public void bytesRead(byte[] data, Charset encoding) {
        // Format-detection / framed-parser traces only; keep these, HighlighterPanel caps large payloads.
        inputTrace.addBytes(data, encoding);
    }

    @Override
    public void messageRead(MessageImportEvent event) {
        ImportOptions options = event.getSource().getOptions();

        if (userAbort) {
            event.getSource().requestTermination();
        }

        messagesSeen++;
        // Avoid flooding the character monitor (HTML rebuild) on every message — that made imports
        // progressively slower past a few hundred messages.
        if (messagesSeen == 1 || messagesSeen % TRACE_EVERY_N_MESSAGES == 0) {
            inputTrace.addLine(LocaleTool.get("catch_message") + " #" + messagesSeen);
        }
        long bytesRead = event.getBytesRead();

        if (hasToFilter(event.getMessage(), event.getSource().getOptions())) {
            inputTrace.addLine(LocaleTool.get("ignore_message_filter_active"));
            updateProgressLabels(options, bytesRead);
            return;
        }

        Message message = event.getMessage();

        // Write temp files on the import thread (can be large CDA payloads). Doing this inside
        // MessageListPanel's MessagesAddedEvent while mutating the ListModel off the EDT left the
        // JList visually empty after import even though model.size() stayed correct.
        persistInMemoryMessage(message);

        if (options.isValidate()) {
            try {
                beanFactory.getBean(ValidatorService.class).validate(message);
            } catch (Exception ee) {
                LOGGER.error(ee.getMessage(), ee);
            }
        }

        pendingMessages.add(message);
        if (pendingMessages.size() >= UI_BATCH_SIZE) {
            flushPendingMessages(options, bytesRead);
        } else {
            updateProgressLabels(options, bytesRead);
        }
    }

    private void flushPendingMessages(@NotNull ImportOptions options, long bytesRead) {
        if (pendingMessages.isEmpty()) {
            return;
        }

        List<Message> batch = new ArrayList<>(pendingMessages);
        pendingMessages.clear();
        int maxOpen = SharedConfiguration.getInstance().getOpenFilesMaximum();

        try {
            SwingUtilities.invokeAndWait(() -> {
                int room = Math.max(0, maxOpen - messageListModel.size());
                List<Message> accepted = room >= batch.size() ? batch : batch.subList(0, room);
                if (!accepted.isEmpty()) {
                    messageListModel.addAll(accepted);
                    if (firstMessage == null) {
                        firstMessage = accepted.get(0);
                    }
                    messagesAppended += accepted.size();
                }

                lblSource.setText(options.getSourceDescription());
                lblSize.setText(Long.toString(options.getFileSize()));
                lblBytes.setText(Long.toString(bytesRead));
                lblMessages.setText(Integer.toString(messagesAppended));
                bar.setValue(messagesAppended);
            });
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            LOGGER.error(ex.getMessage(), ex);
        } catch (InvocationTargetException ex) {
            LOGGER.error(ex.getMessage(), ex);
        }

        if (!options.isReadBottom() && messageListModel.size() >= maxOpen && importThread != null) {
            importThread.requestTermination();
        }
    }

    private void updateProgressLabels(@NotNull ImportOptions options, long bytesRead) {
        // Throttle label updates to reduce EDT pressure between batches.
        if (messagesSeen % UI_BATCH_SIZE != 0) {
            return;
        }
        SwingUtilities.invokeLater(() -> {
            lblSource.setText(options.getSourceDescription());
            lblSize.setText(Long.toString(options.getFileSize()));
            lblBytes.setText(Long.toString(bytesRead));
            lblMessages.setText(Integer.toString(messagesAppended));
            bar.setValue(messagesAppended);
        });
    }

    private void persistInMemoryMessage(@NotNull Message message) {
        try {
            if (message.getMeta().isInMemory() && !message.getMeta().isFileExists()) {
                Path file = PlatformTool.getInMemoryFolder().resolve(UUID.randomUUID() + ".hl7");
                message.getMeta().setFile(file);
                MessageFileIO.writeMessage(message, file);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }

    public void startImport(@NotNull InputStream in, @NotNull ImportOptions options) {
        // Can not moved into "importStarted" otherwise dialog freeze occur.
        setVisible(true);

        MessageImportThread thread = beanFactory.getBean(MessageImportThread.class);
        thread.setInputStream(new BufferedInputStream(in));
        thread.setOptions(options);
        thread.addListener(this);
        thread.addAfterThreadStartsListener(this::importStarted);
        thread.addBeforeThreadEndListener(this::importDone);
        thread.start();
    }

}
