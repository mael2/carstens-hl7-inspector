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
import de.elomagic.hl7inspector.platform.utils.PlatformTool;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.TextAttribute;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

public class LinkLabel extends JLabel {

    private final List<ActionListener> listeners = new CopyOnWriteArrayList<>();
    private ActionListener urlListener;
    private boolean hovered;

    public LinkLabel() {
        this((Icon) null, null);
    }

    public LinkLabel(@Nullable String text) {
        this((Icon) null, text);
    }

    public LinkLabel(@Nullable String text, @NotNull ActionListener listener) {
        this((Icon) null, text);
        addActionListener(listener);
    }

    public LinkLabel(@Nullable Icon icon, @Nullable String text) {
        super(text, icon, LEADING);
        init();
    }

    public LinkLabel(@Nullable Icon icon, @Nullable String text, @NotNull ActionListener listener) {
        this(icon, text);
        addActionListener(listener);
    }

    public static LinkLabel forUrl(@NotNull String url) {
        return forUrl(null, url, url);
    }

    public static LinkLabel forUrl(@Nullable Icon icon, @NotNull String text, @NotNull String url) {
        LinkLabel label = new LinkLabel(icon, text);
        label.setUrl(url);
        return label;
    }

    private void init() {
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        updateLinkAppearance();

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                updateUnderline();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                updateUnderline();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 1 && isEnabled()) {
                    ActionEvent event = new ActionEvent(LinkLabel.this, ActionEvent.ACTION_PERFORMED, getText());
                    listeners.forEach(l -> l.actionPerformed(event));
                }
            }
        });
    }

    @Override
    public void updateUI() {
        super.updateUI();
        updateLinkAppearance();
    }

    private void updateLinkAppearance() {
        Color color = UIManager.getColor("Component.linkColor");
        if (color == null) {
            color = FlatLaf.isLafDark() ? new Color(0x58, 0x9D, 0xF6) : new Color(0x1A, 0x5F, 0xB4);
        }
        setForeground(color);
        updateUnderline();
    }

    private void updateUnderline() {
        Font font = getFont();
        if (font == null) {
            return;
        }
        Map<TextAttribute, Object> attrs = new HashMap<>(font.getAttributes());
        attrs.put(TextAttribute.UNDERLINE, hovered ? TextAttribute.UNDERLINE_ON : -1);
        setFont(font.deriveFont(attrs));
    }

    public void setUrl(@NotNull String url) {
        if (urlListener != null) {
            removeActionListener(urlListener);
        }
        if (getText() == null || getText().isEmpty()) {
            setText(url);
        }
        urlListener = e -> PlatformTool.browse(url);
        addActionListener(urlListener);
    }

    public void addActionListener(@NotNull ActionListener listener) {
        listeners.add(listener);
    }

    public void removeActionListener(@NotNull ActionListener listener) {
        listeners.remove(listener);
    }

}
