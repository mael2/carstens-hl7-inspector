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
package de.elomagic.hl7inspector.platform.utils.formatter;

import com.formdev.flatlaf.FlatClientProperties;
import de.elomagic.hl7inspector.platform.ui.themes.IconThemeManager;
import de.elomagic.hl7inspector.platform.utils.LocaleTool;

import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.text.DefaultFormatter;

public class AbstractOverlayFormatter extends DefaultFormatter {

    public static final String ID_FORMATTER = "^([a-z])([a-z]|[0-9])*$";

    private final JLabel overlayLabel = new JLabel(IconThemeManager.getImageIcon("error-12.png"));
    private JFormattedTextField textField;

    public AbstractOverlayFormatter() {
        super();

        setOverwriteMode(false);

        overlayLabel.setToolTipText(LocaleTool.get("invalid_input_please_correct_them"));
        overlayLabel.setVisible(false);
    }

    @Override
    public void install(JFormattedTextField ftf) {
        super.install(ftf);

        this.textField = ftf;
        if (ftf != null) {
            ftf.putClientProperty(FlatClientProperties.TEXT_FIELD_TRAILING_COMPONENT, overlayLabel);
        }
    }

    protected void showOverlay() {
        SwingUtilities.invokeLater(() -> {
            overlayLabel.setVisible(true);
            if (textField != null) {
                textField.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
                textField.revalidate();
                textField.repaint();
            }
        });
    }

    protected void removeOverlay() {
        SwingUtilities.invokeLater(() -> {
            overlayLabel.setVisible(false);
            if (textField != null) {
                textField.putClientProperty(FlatClientProperties.OUTLINE, null);
                textField.revalidate();
                textField.repaint();
            }
        });
    }

}
