/*
 * HL7 Inspector
 *
 * Copyright © 2000-present Carsten Rambow (hl7inspector.dev@elomagic.de)
 */
package de.elomagic.hl7inspector.app.load;

import de.elomagic.hl7inspector.platform.ui.components.HighlighterPanel;
import de.elomagic.hl7inspector.platform.utils.PlatformTool;
import de.elomagic.hl7inspector.platform.utils.thread.ThreadStatusListener;
import de.elomagic.hl7inspector.shared.configuration.Frame;
import de.elomagic.hl7inspector.shared.configuration.ImportOptions.StreamFormat;
import de.elomagic.hl7inspector.shared.configuration.SendOptions;
import de.elomagic.hl7inspector.shared.hl7.model.Delimiters;
import de.elomagic.hl7inspector.shared.hl7.model.Message;
import de.elomagic.hl7inspector.shared.hl7.model.MessageMETA;
import de.elomagic.hl7inspector.shared.hl7.model.Segment;
import de.elomagic.hl7inspector.shared.io.MLLPMessageInputStream;
import de.elomagic.hl7inspector.shared.io.MessageFileIO;
import de.elomagic.hl7inspector.tools.sender.SendSocketThread;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import javax.swing.SwingUtilities;
import javax.swing.text.html.HTMLDocument;
import java.awt.Color;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

class SendPerfBenchmarkTest {

    private static final Path SAMPLE = Path.of("C:\\Users\\Flo\\Nextcloud\\HL7Inspector\\CursorAI\\ORU-CDA-ELGA.hl7");
    private static final int MESSAGE_COUNT = 10;

    static boolean sampleExists() {
        return Files.isRegularFile(SAMPLE);
    }

    @Test
    @EnabledIf("sampleExists")
    void measureSendThroughput() throws Exception {
        List<Message> messages = loadLargestMessages(MESSAGE_COUNT);
        Assertions.assertFalse(messages.isEmpty());
        System.out.printf("SEND loaded %d msgs, first asText len≈ metafile=%s size=%d%n",
                messages.size(),
                messages.get(0).getMeta().getFile(),
                Files.size(messages.get(0).getMeta().getFile()));

        double secPlain = sendAll(messages, false);
        double secUi = sendAll(messages, true);

        System.out.printf("SEND plain: %.2fs for %d msgs (%.3f s/msg)%n", secPlain, messages.size(), secPlain / messages.size());
        System.out.printf("SEND with highlighter: %.2fs for %d msgs (%.3f s/msg)%n", secUi, messages.size(), secUi / messages.size());

        Assertions.assertTrue(secPlain / messages.size() < 1.0,
                "plain send should be <1s/msg, was " + (secPlain / messages.size()));
        Assertions.assertTrue(secUi / messages.size() < 2.0,
                "UI send should be <2s/msg after highlighter fix, was " + (secUi / messages.size()));
    }

    /** Load messages and keep the largest ones (real CDA payloads). */
    private List<Message> loadLargestMessages(int limit) throws Exception {
        List<Message> all = new ArrayList<>();
        try (InputStream in = new BufferedInputStream(Files.newInputStream(SAMPLE))) {
            MessageFileInputStream parser = new MessageFileInputStream(in, StandardCharsets.UTF_8, StreamFormat.AUTO_DETECT, new Frame());
            Message message;
            int n = 0;
            while ((message = parser.readMessage()) != null) {
                n++;
                message.getMeta().setEncoding(StandardCharsets.UTF_8);
                message.getMeta().setInMemory(true);
                message.getMeta().setSourceType(MessageMETA.SourceType.IN_MEMORY);
                Path file = PlatformTool.getInMemoryFolder().resolve(UUID.randomUUID() + ".hl7");
                message.getMeta().setFile(file);
                MessageFileIO.writeMessage(message, file);
                all.add(message);
                if (n >= 80) {
                    // enough sample to pick large ones without loading all 1172
                    break;
                }
            }
        }
        all.sort((a, b) -> Long.compare(fileSize(b), fileSize(a)));
        return new ArrayList<>(all.subList(0, Math.min(limit, all.size())));
    }

    private long fileSize(Message m) {
        try {
            return Files.size(m.getMeta().getFile());
        } catch (Exception e) {
            return 0;
        }
    }

    private double sendAll(List<Message> messages, boolean withHighlighter) throws Exception {
        SendOptions options = new SendOptions();
        options.setHost("127.0.0.1");
        options.setEncoding(StandardCharsets.UTF_8);
        options.setKeepSocket(true);

        HighlighterPanel panel = withHighlighter ? createHighlighter() : null;
        AtomicInteger received = new AtomicInteger();

        try (ServerSocket server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress())) {
            options.setPort(server.getLocalPort());
            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<?> serverFuture = executor.submit(() -> {
                try (Socket socket = server.accept()) {
                    MLLPMessageInputStream in = new MLLPMessageInputStream(socket.getInputStream(), options.getFrame(), options.getEncoding());
                    OutputStream rawOut = socket.getOutputStream();
                    Message message;
                    while ((message = in.readMessage()) != null) {
                        int n = received.incrementAndGet();
                        sendAck(message, rawOut, options);
                        if (n >= messages.size()) {
                            break;
                        }
                    }
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });

            long t0 = System.nanoTime();
            SendSocketThread thread = new SendSocketThread();
            thread.setOptions(options);
            thread.setMessageSource(messages.listIterator());
            if (panel != null) {
                thread.addListener(new ThreadStatusListener() {
                    @Override
                    public void bytesSend(Object source, byte[] data, Charset encoding) {
                        panel.addBytes(data, encoding);
                    }

                    @Override
                    public void bytesRead(Object source, byte[] data, Charset encoding) {
                        panel.addBytes(data, encoding);
                    }

                    @Override
                    public void status(Thread source, String status) {
                        panel.addLine(status);
                    }
                });
            }
            thread.start();
            // Wait until all ACKs are done (or timeout). Poll received to avoid racing join vs server.
            long deadline = System.currentTimeMillis() + 120_000;
            while (received.get() < messages.size() && System.currentTimeMillis() < deadline) {
                Thread.sleep(50);
            }
            thread.join(5_000);
            try {
                serverFuture.get(5, TimeUnit.SECONDS);
            } catch (Exception ex) {
                // server may still be blocked on next read after last ACK; interrupt it
            }
            thread.requestTermination();
            executor.shutdownNow();
            double sec = (System.nanoTime() - t0) / 1e9;
            System.out.printf("SEND phase highlighter=%s received=%d time=%.2fs%n",
                    withHighlighter, received.get(), sec);
            Assertions.assertEquals(messages.size(), received.get(), "received count");
            return sec;
        }
    }

    private void sendAck(Message message, OutputStream out, SendOptions options) throws Exception {
        Segment msh = message.get(0);
        out.write(options.getFrame().getStartByte());
        List<String> seg = new ArrayList<>();
        seg.add("MSH");
        seg.add("^~\\&");
        seg.add("");
        seg.add("");
        seg.add("");
        seg.add("");
        seg.add(new SimpleDateFormat("yyyyMMddHHmmss").format(new Date()));
        seg.add("");
        seg.add("ACK");
        seg.add(field(msh, 10));
        seg.add("P");
        seg.add("2.5");
        out.write(String.join("|", seg).getBytes(options.getEncoding()));
        out.write(Delimiters.DEFAULT_SEGMENT_SEPARATOR);
        out.write(("MSA|AA|" + field(msh, 10)).getBytes(options.getEncoding()));
        out.write(Delimiters.DEFAULT_SEGMENT_SEPARATOR);
        out.write(options.getFrame().getStopBytes());
        out.flush();
    }

    private String field(Segment seg, int index) {
        return seg.size() >= index ? seg.get(index).asText() : "";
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
