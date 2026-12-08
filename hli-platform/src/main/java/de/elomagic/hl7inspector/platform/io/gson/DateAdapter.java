/*
 * HL7 Inspector - Platform
 *
 * Copyright © 2000-present Carsten Rambow (hl7inspector.dev@elomagic.de)
 *
 * This file is part of HL7 Inspector - Platform.
 *
 * HL7 Inspector - Platform is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * HL7 Inspector - Platform is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with HL7 Inspector - Platform. If not, see <https://www.gnu.org/licenses/>.
 */
package de.elomagic.hl7inspector.platform.io.gson;

import com.google.gson.JsonSyntaxException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.text.DateFormat;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DateAdapter extends TypeAdapter<Date> {

    private static final List<String> US_PATTERNS = List.of(
            "MMM d, yyyy, h:mm:ss a",
            "MMM d, yyyy h:mm:ss a",
            "MMM d, yyyy, HH:mm:ss",
            "MMM d, yyyy",
            "yyyy-MM-dd'T'HH:mm:ss.SSSX",
            "yyyy-MM-dd'T'HH:mm:ssX",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd"
    );

    @Override
    public void write(JsonWriter out, Date value) throws IOException {
        if (value == null) {
            out.nullValue();
        } else {
            out.value(Instant.ofEpochMilli(value.getTime()).toString());
        }
    }

    @Override
    public Date read(JsonReader in) throws IOException {
        JsonToken token = in.peek();
        if (token == JsonToken.NULL) {
            in.nextNull();
            return null;
        }
        if (token == JsonToken.NUMBER) {
            return new Date(in.nextLong());
        }

        String raw = in.nextString();
        if (raw == null || raw.isBlank()) {
            return null;
        }

        try {
            return Date.from(Instant.parse(raw));
        } catch (DateTimeParseException ignored) {
            // Try offset ISO-8601 and locale/legacy formats below
        }

        try {
            return Date.from(OffsetDateTime.parse(raw).toInstant());
        } catch (DateTimeParseException ignored) {
            // Try locale/legacy formats below
        }

        // Java 20+ CLDR uses narrow/non-breaking spaces (\u202f, \u00a0) before AM/PM
        String normalized = raw.replace('\u202f', ' ').replace('\u00a0', ' ');

        for (String pattern : US_PATTERNS) {
            Date parsed = parseStrictly(normalized, new SimpleDateFormat(pattern, Locale.US));
            if (parsed != null) {
                return parsed;
            }
        }

        Date usDefault = parseStrictly(raw, DateFormat.getDateTimeInstance(DateFormat.DEFAULT, DateFormat.DEFAULT, Locale.US));
        if (usDefault != null) {
            return usDefault;
        }

        Date localDefault = parseStrictly(raw, DateFormat.getDateTimeInstance(DateFormat.DEFAULT, DateFormat.DEFAULT, Locale.getDefault()));
        if (localDefault != null) {
            return localDefault;
        }

        throw new JsonSyntaxException("Failed parsing '" + raw + "' as Date");
    }

    private static Date parseStrictly(String text, DateFormat format) {
        ParsePosition pos = new ParsePosition(0);
        Date parsed = format.parse(text, pos);
        if (parsed != null && pos.getIndex() == text.length()) {
            return parsed;
        }
        return null;
    }

}
