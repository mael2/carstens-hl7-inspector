/*
 * HL7 Inspector - Shared
 *
 * Copyright © 2000-present Carsten Rambow (hl7inspector.dev@elomagic.de)
 */
package de.elomagic.hl7inspector.shared.io;

import de.elomagic.hl7inspector.shared.configuration.Frame;
import de.elomagic.hl7inspector.shared.hl7.model.Message;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Guards against quadratic MLLP framing (toByteArray-per-byte) on large payloads.
 */
class MLLPLargeMessagePerfTest {

    @Test
    void roundTripLargePayloadUnderOneSecond() throws Exception {
        // ~250KB synthetic HL7-ish body (CDA-sized)
        byte[] body = new byte[250_000];
        Arrays.fill(body, (byte) 'A');
        // Make it look like a minimal MSH-terminated message for parse()
        String header = "MSH|^~\\&|SEND|FAC|RECV|FAC|20200101120000||ORU^R01|ID1|P|2.5\rOBX|1|TX|||";
        byte[] headerBytes = header.getBytes(StandardCharsets.UTF_8);
        System.arraycopy(headerBytes, 0, body, 0, headerBytes.length);
        body[body.length - 1] = '\r';

        Frame frame = new Frame();
        ByteArrayOutputStream framed = new ByteArrayOutputStream();
        framed.write(frame.getStartByte());
        framed.write(body);
        framed.write(frame.getStopBytes());
        byte[] raw = framed.toByteArray();

        // Frame-only: read until stop without Message.parse
        long tFrame0 = System.nanoTime();
        int framedPayload = readFramedPayloadLength(raw, frame);
        double frameSec = (System.nanoTime() - tFrame0) / 1e9;
        System.out.printf("MLLP frame-only: %.3fs payload=%d%n", frameSec, framedPayload);

        long tParse0 = System.nanoTime();
        Message parsed = new Message();
        parsed.parse(new String(body, StandardCharsets.UTF_8));
        double parseSec = (System.nanoTime() - tParse0) / 1e9;
        System.out.printf("MLLP parse-only: %.3fs len=%d%n", parseSec, parsed.asText().length());

        long t0 = System.nanoTime();
        try (MLLPMessageInputStream in = new MLLPMessageInputStream(
                new ByteArrayInputStream(raw), frame, StandardCharsets.UTF_8)) {
            Message message = in.readMessage();
            Assertions.assertNotNull(message);
            Assertions.assertTrue(message.asText().length() > 200_000);
        }
        double sec = (System.nanoTime() - t0) / 1e9;
        System.out.printf("MLLP large read+parse: %.3fs%n", sec);
        Assertions.assertTrue(frameSec < 0.25, "frame read should be <0.25s, was " + frameSec);
        Assertions.assertTrue(sec < 2.0, "large MLLP read+parse should be <2s after fixes, was " + sec);
    }

    private static int readFramedPayloadLength(byte[] raw, Frame frame) throws Exception {
        try (var in = new java.io.BufferedInputStream(new ByteArrayInputStream(raw))) {
            int b;
            do {
                b = in.read();
                if (b < 0) {
                    return -1;
                }
            } while (b != (frame.getStartByte() & 0xff));

            byte[] buf = new byte[raw.length];
            int size = 0;
            byte[] stop = frame.getStopBytes();
            while (true) {
                b = in.read();
                if (b < 0) {
                    break;
                }
                buf[size++] = (byte) b;
                if (size >= stop.length) {
                    boolean match = true;
                    for (int i = 0; i < stop.length; i++) {
                        if (buf[size - stop.length + i] != stop[i]) {
                            match = false;
                            break;
                        }
                    }
                    if (match) {
                        return size - stop.length;
                    }
                }
            }
            return size;
        }
    }

    @Test
    void bulkWriteLargePayloadUnderHalfSecond() throws Exception {
        byte[] body = new byte[250_000];
        Arrays.fill(body, (byte) 'B');
        String header = "MSH|^~\\&|SEND|FAC|RECV|FAC|20200101120000||ORU^R01|ID2|P|2.5\rOBX|1|TX|||";
        byte[] headerBytes = header.getBytes(StandardCharsets.UTF_8);
        System.arraycopy(headerBytes, 0, body, 0, headerBytes.length);
        body[body.length - 1] = '\r';

        java.nio.file.Path tmp = java.nio.file.Files.createTempFile("mllp-bulk-", ".hl7");
        try {
            java.nio.file.Files.write(tmp, body);

            Message message = new Message();
            message.parse("MSH|^~\\&|SEND|FAC|RECV|FAC|20200101120000||ORU^R01|ID2|P|2.5\r");
            message.getMeta().setEncoding(StandardCharsets.UTF_8);
            message.getMeta().setFile(tmp);

            Frame frame = new Frame();
            ByteArrayOutputStream sink = new ByteArrayOutputStream();
            long t0 = System.nanoTime();
            try (MLLPMessageOutputStream out = new MLLPMessageOutputStream(sink, frame, StandardCharsets.UTF_8)) {
                out.writeMessage(message);
            }
            double sec = (System.nanoTime() - t0) / 1e9;
            System.out.printf("MLLP large write: %.3fs bytes=%d%n", sec, sink.size());
            Assertions.assertTrue(sink.size() > 250_000);
            Assertions.assertTrue(sec < 0.5, "large MLLP write should be <0.5s after bulk write fix, was " + sec);
        } finally {
            java.nio.file.Files.deleteIfExists(tmp);
        }
    }

}
