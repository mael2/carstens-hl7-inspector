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
package de.elomagic.hl7inspector.platform.ui;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

public class FontNameListCellRenderer extends DefaultListCellRenderer {

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
        JLabel c = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
        if (!(value instanceof Font font)) {
            return c;
        }

        JLabel labelName = new JLabel(font.getName());
        labelName.setForeground(c.getForeground());

        JLabel labelSep = new JLabel("-");
        labelSep.setForeground(c.getForeground());

        JLabel labelSample = new JLabel("HL7 Inspector, 你好");
        labelSample.setFont(font.deriveFont((float) c.getFont().getSize()));
        labelSample.setForeground(c.getForeground());

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
        panel.setBackground(c.getBackground());
        panel.setOpaque(true);
        panel.setBorder(c.getBorder());
        panel.setPreferredSize(c.getPreferredSize());
        panel.add(Box.createRigidArea(new Dimension(3, 0)));
        panel.add(labelName);
        panel.add(Box.createRigidArea(new Dimension(5, 0)));
        panel.add(labelSep);
        panel.add(Box.createRigidArea(new Dimension(5, 0)));
        panel.add(labelSample);

        return panel;
    }

}
