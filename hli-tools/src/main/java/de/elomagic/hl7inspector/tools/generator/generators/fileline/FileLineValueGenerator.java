/*
 * HL7 Inspector - Tools
 *
 * Copyright © 2000-present Carsten Rambow (hl7inspector.dev@elomagic.de)
 *
 * This file is part of HL7 Inspector - Tools.
 *
 * HL7 Inspector - Tools is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * HL7 Inspector - Tools is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with HL7 Inspector - Tools. If not, see <https://www.gnu.org/licenses/>.
 */
package de.elomagic.hl7inspector.tools.generator.generators.fileline;

import de.elomagic.hl7inspector.tools.generator.generators.AbstractValueGenerator;
import de.elomagic.hl7inspector.tools.generator.GeneratorException;
import org.jetbrains.annotations.NotNull;

import java.io.BufferedReader;
import java.io.LineNumberReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class FileLineValueGenerator extends AbstractValueGenerator<FileLineOptions> {

    private String nextValue;
    private LineNumberReader reader;

    public FileLineValueGenerator(@NotNull FileLineOptions options) {
        super(options);
    }

    @Override
    public void next() throws GeneratorException {
        try {
            boolean preventInfinityLoops = false;

            if (reader == null) {
                preventInfinityLoops = true;
                BufferedReader br = Files.newBufferedReader(getOptions().getFile(), StandardCharsets.UTF_8);
                reader = new LineNumberReader(br);
            }

            nextValue = reader.readLine();
            if (!preventInfinityLoops && nextValue == null ) {
                close();
                next();
            }
        } catch (Exception ex) {
            throw new GeneratorException(ex.getMessage(), ex);
        }
    }

    @Override
    public void close() throws GeneratorException {
        try {
            if (reader != null) {
                reader.close();
            }
        } catch (Exception ex) {
            throw new GeneratorException(ex.getMessage(), ex);
        }
    }

    @Override
    public String toString() {
        return nextValue;
    }

}
