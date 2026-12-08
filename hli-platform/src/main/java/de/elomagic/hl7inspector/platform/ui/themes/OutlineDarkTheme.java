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
package de.elomagic.hl7inspector.platform.ui.themes;

import com.formdev.flatlaf.FlatDarkLaf;
import org.jetbrains.annotations.NotNull;

import javax.swing.LookAndFeel;
import java.io.InputStream;

public class OutlineDarkTheme extends AbstractIconTheme {

    @Override
    @NotNull
    public String getId() {
        return "outline-theme-dark";
    }

    @Override
    @NotNull
    public String getDisplayKey() {
        return "theme_outline_dark_text";
    }

    @Override
    @NotNull
    public String getResourcePath() {
        return "de/elomagic/hl7inspector/themes/outline-dark";
    }

    @Override
    public @NotNull InputStream getRSyntaxTextAreaTheme() {
        return getClass().getResourceAsStream("/de/elomagic/hl7inspector/platform/ui/themes/editor-dark-skin.xml");
    }

    @Override
    public @NotNull Class<? extends LookAndFeel> getLookAndFeelClass() {
        return FlatDarkLaf.class;
    }

    @Override
    public boolean isDark() {
        return true;
    }

}
