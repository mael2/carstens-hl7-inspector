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
package de.elomagic.hl7inspector.platform.ui.components;

import com.formdev.flatlaf.FlatLaf;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;

public class GradientPanel extends JPanel {

    private static final Color LIGHT_TOP = Color.WHITE;
    private static final Color LIGHT_BOTTOM = new Color(223, 223, 223);
    private static final Color DARK_TOP = new Color(111, 115, 117);
    private static final Color DARK_BOTTOM = new Color(77, 81, 83);

    public GradientPanel() {
        super();
        setOpaque(false);
    }

    public GradientPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            boolean dark = FlatLaf.isLafDark();
            Color top = dark ? DARK_TOP : LIGHT_TOP;
            Color bottom = dark ? DARK_BOTTOM : LIGHT_BOTTOM;
            g2.setPaint(new GradientPaint(0, 0, top, 0, Math.max(1, getHeight()), bottom));
            g2.fillRect(0, 0, getWidth(), getHeight());
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }

}
