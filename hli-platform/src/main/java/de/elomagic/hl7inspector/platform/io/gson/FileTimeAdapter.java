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

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

public class FileTimeAdapter extends TypeAdapter<FileTime> {

    @Override
    public void write(JsonWriter out, FileTime value) throws IOException {
        if (value == null) {
            out.nullValue();
        } else {
            out.value(value.toInstant().toString());
        }
    }

    @Override
    public FileTime read(JsonReader in) throws IOException {
        JsonToken token = in.peek();
        if (token == JsonToken.NULL) {
            in.nextNull();
            return null;
        }
        if (token == JsonToken.STRING) {
            return FileTime.from(Instant.parse(in.nextString()));
        }
        if (token == JsonToken.NUMBER) {
            return FileTime.fromMillis(in.nextLong());
        }
        if (token == JsonToken.BEGIN_OBJECT) {
            // Support legacy reflection-serialized FileTime JSON created on older Java versions
            in.beginObject();
            Long value = null;
            TimeUnit unit = TimeUnit.MILLISECONDS;
            String valueAsString = null;
            while (in.hasNext()) {
                String name = in.nextName();
                if (in.peek() == JsonToken.NULL) {
                    in.nextNull();
                    continue;
                }
                switch (name) {
                    case "value":
                        value = in.nextLong();
                        break;
                    case "unit":
                        unit = TimeUnit.valueOf(in.nextString());
                        break;
                    case "valueAsString":
                        valueAsString = in.nextString();
                        break;
                    default:
                        in.skipValue();
                        break;
                }
            }
            in.endObject();
            if (value != null) {
                return FileTime.from(value, unit);
            }
            return valueAsString == null ? null : FileTime.from(Instant.parse(valueAsString));
        }

        in.skipValue();
        return null;
    }

}
