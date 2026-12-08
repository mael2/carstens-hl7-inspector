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

import com.formdev.flatlaf.FlatClientProperties;
import de.elomagic.hl7inspector.platform.configuration.Configuration;
import de.elomagic.hl7inspector.platform.configuration.ConfigurationKey;
import de.elomagic.hl7inspector.platform.ui.themes.IconThemeManager;
import org.jetbrains.annotations.NotNull;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DockablePane extends JPanel {

    private final List<DockableFrame> frames = new ArrayList<>();
    private final Map<DockableFrame, JToggleButton> sidebarButtons = new HashMap<>();
    private final Map<DockableFrame, JLabel> headerLabels = new HashMap<>();

    private final JPanel westSidebar = createSidebarPanel();
    private final JPanel eastSidebar = createSidebarPanel();
    private final JPanel centerHolder = new JPanel(new BorderLayout());

    private JComponent contentComponent;
    private String settingsKey;
    private boolean applyingLayout;

    public DockablePane() {
        super(new BorderLayout());
        add(westSidebar, BorderLayout.WEST);
        add(centerHolder, BorderLayout.CENTER);
        add(eastSidebar, BorderLayout.EAST);
        westSidebar.setVisible(false);
        eastSidebar.setVisible(false);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (!applyingLayout && getWidth() > 0) {
                    applyInitialDividerLocations();
                }
            }
        });
    }

    private static JPanel createSidebarPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(2, 1, 2, 1));
        return panel;
    }

    public void addFrame(@NotNull DockableFrame frame) {
        if (frames.contains(frame)) {
            return;
        }
        int prefW = frame.getPreferredSize() != null && frame.getPreferredSize().width > 0
                ? frame.getPreferredSize().width
                : 220;
        frame.setPreferredDockWidth(prefW);
        frame.setOwnerPane(this);
        frames.add(frame);

        if (settingsKey != null) {
            restoreFrameState(frame);
        }

        relayout();
    }

    public void setContent(@NotNull JComponent content) {
        this.contentComponent = content;
        relayout();
    }

    public void registerSettings(@NotNull String settingsKey) {
        this.settingsKey = settingsKey;
        for (DockableFrame frame : frames) {
            restoreFrameState(frame);
        }
        relayout();
    }

    void refreshFrameTitle(@NotNull DockableFrame frame) {
        JToggleButton btn = sidebarButtons.get(frame);
        if (btn != null) {
            btn.setIcon(new VerticalTextIcon(btn, frame.getTitle(), frame.getPosition() == DockableFrame.Position.WEST));
            btn.setToolTipText(frame.getTitle());
        }
        JLabel headerLabel = headerLabels.get(frame);
        if (headerLabel != null) {
            headerLabel.setText(frame.getTitle());
        }
    }

    void onFrameStateChanged(@NotNull DockableFrame frame) {
        saveFrameState(frame);
        relayout();
    }

    void relayout() {
        applyingLayout = true;
        try {
            rebuildSidebars();
            rebuildCenter();
            revalidate();
            repaint();
        } finally {
            applyingLayout = false;
        }
        SwingUtilities.invokeLater(this::applyInitialDividerLocations);
    }

    private void rebuildSidebars() {
        westSidebar.removeAll();
        eastSidebar.removeAll();
        sidebarButtons.clear();

        int westCount = 0;
        int eastCount = 0;

        for (DockableFrame frame : frames) {
            boolean isWest = frame.getPosition() == DockableFrame.Position.WEST;
            JToggleButton toggle = createSidebarToggleButton(frame, isWest);
            sidebarButtons.put(frame, toggle);

            if (isWest) {
                if (westCount++ > 0) {
                    westSidebar.add(Box.createVerticalStrut(2));
                }
                westSidebar.add(toggle);
            } else {
                if (eastCount++ > 0) {
                    eastSidebar.add(Box.createVerticalStrut(2));
                }
                eastSidebar.add(toggle);
            }
        }

        westSidebar.setVisible(westCount > 0);
        eastSidebar.setVisible(eastCount > 0);
    }

    private JToggleButton createSidebarToggleButton(@NotNull DockableFrame frame, boolean isWest) {
        JToggleButton btn = new JToggleButton();
        btn.setSelected(!frame.isClosed());
        btn.setFocusable(false);
        btn.setMargin(new Insets(4, 2, 4, 2));
        btn.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
        btn.setIcon(new VerticalTextIcon(btn, frame.getTitle(), isWest));
        btn.setToolTipText(frame.getTitle());
        btn.addActionListener(e -> {
            if (frame.isClosed()) {
                frame.dock();
            } else {
                frame.close();
            }
        });
        return btn;
    }

    private void rebuildCenter() {
        centerHolder.removeAll();
        headerLabels.clear();

        if (contentComponent == null) {
            return;
        }

        List<DockableFrame> westOpen = new ArrayList<>();
        List<DockableFrame> eastOpen = new ArrayList<>();
        for (DockableFrame frame : frames) {
            frame.setVisible(!frame.isClosed());
            if (!frame.isClosed()) {
                if (frame.getPosition() == DockableFrame.Position.WEST) {
                    westOpen.add(frame);
                } else {
                    eastOpen.add(frame);
                }
            }
        }

        JComponent root = contentComponent;

        if (!eastOpen.isEmpty()) {
            JComponent eastComp = wrapChain(eastOpen, false);
            JSplitPane split = createSplitPane(root, eastComp, 1.0, eastOpen.get(eastOpen.size() - 1), false);
            split.putClientProperty("dock.east.frames", eastOpen);
            root = split;
        }

        if (!westOpen.isEmpty()) {
            JComponent westComp = wrapChain(westOpen, true);
            JSplitPane split = createSplitPane(westComp, root, 0.0, westOpen.get(westOpen.size() - 1), true);
            split.putClientProperty("dock.west.frames", westOpen);
            root = split;
        }

        centerHolder.add(root, BorderLayout.CENTER);
    }

    private JComponent wrapChain(@NotNull List<DockableFrame> list, boolean westSide) {
        if (list.size() == 1) {
            return wrapWithHeader(list.get(0));
        }

        JComponent acc = wrapWithHeader(list.get(0));
        for (int i = 1; i < list.size(); i++) {
            DockableFrame f = list.get(i);
            JComponent wrapped = wrapWithHeader(f);
            JSplitPane split = createSplitPane(acc, wrapped, 0.5, f, westSide);
            split.putClientProperty("dock.inner.frame", f);
            acc = split;
        }
        return acc;
    }

    private JComponent wrapWithHeader(@NotNull DockableFrame frame) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 1, getDividerLineColor()));

        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, getDividerLineColor()),
                BorderFactory.createEmptyBorder(2, 6, 2, 2)));

        JLabel title = new JLabel(frame.getTitle());
        title.setFont(title.getFont().deriveFont(Font.PLAIN, Math.max(11f, title.getFont().getSize2D() - 1f)));
        headerLabels.put(frame, title);

        JButton closeBtn = new JButton();
        ImageIcon closeIcon = IconThemeManager.getImageIcon("close-8.png");
        if (closeIcon != null) {
            closeBtn.setIcon(closeIcon);
        } else {
            closeBtn.setText("x");
        }
        closeBtn.setFocusable(false);
        closeBtn.setMargin(new Insets(1, 3, 1, 3));
        closeBtn.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
        closeBtn.addActionListener(e -> frame.close());

        header.add(title, BorderLayout.CENTER);
        header.add(closeBtn, BorderLayout.EAST);

        wrapper.add(header, BorderLayout.NORTH);
        wrapper.add(frame, BorderLayout.CENTER);
        return wrapper;
    }

    private static Color getDividerLineColor() {
        Color c = UIManager.getColor("Component.borderColor");
        return c != null ? c : Color.LIGHT_GRAY;
    }

    private JSplitPane createSplitPane(@NotNull JComponent left, @NotNull JComponent right, double resizeWeight, @NotNull DockableFrame trackedFrame, boolean isWestSplit) {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, true, left, right);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setDividerSize(4);
        split.setResizeWeight(resizeWeight);

        split.addPropertyChangeListener(JSplitPane.DIVIDER_LOCATION_PROPERTY, evt -> {
            if (applyingLayout || split.getWidth() <= 0) {
                return;
            }
            int loc = split.getDividerLocation();
            int width = isWestSplit ? loc : Math.max(0, split.getWidth() - loc - split.getDividerSize());
            if (width >= 100 && width <= Math.max(100, split.getWidth() - 100)) {
                trackedFrame.setPreferredDockWidth(width);
                saveFrameState(trackedFrame);
            }
        });
        return split;
    }

    @SuppressWarnings("unchecked")
    private void applyInitialDividerLocations() {
        if (centerHolder.getComponentCount() == 0 || centerHolder.getWidth() <= 0) {
            return;
        }
        applyingLayout = true;
        try {
            applySplitTree(centerHolder.getComponent(0));
        } finally {
            applyingLayout = false;
        }
    }

    @SuppressWarnings("unchecked")
    private void applySplitTree(@NotNull Component comp) {
        if (!(comp instanceof JSplitPane split)) {
            return;
        }
        int totalW = split.getWidth();
        if (totalW <= 0) {
            return;
        }

        List<DockableFrame> westFrames = (List<DockableFrame>) split.getClientProperty("dock.west.frames");
        List<DockableFrame> eastFrames = (List<DockableFrame>) split.getClientProperty("dock.east.frames");
        DockableFrame innerFrame = (DockableFrame) split.getClientProperty("dock.inner.frame");

        if (westFrames != null) {
            int desiredWest = westFrames.stream().mapToInt(DockableFrame::getPreferredDockWidth).sum();
            int maxAllowed = Math.max(120, (int) (totalW * 0.45));
            split.setDividerLocation(Math.min(desiredWest, maxAllowed));
        } else if (eastFrames != null) {
            int desiredEast = eastFrames.stream().mapToInt(DockableFrame::getPreferredDockWidth).sum();
            int maxAllowed = Math.max(160, (int) (totalW * 0.65));
            int eastW = Math.min(desiredEast, maxAllowed);
            split.setDividerLocation(Math.max(160, totalW - eastW - split.getDividerSize()));
        } else if (innerFrame != null) {
            int desiredRight = innerFrame.getPreferredDockWidth();
            int loc = Math.max(120, totalW - desiredRight - split.getDividerSize());
            split.setDividerLocation(Math.min(loc, totalW - 120));
        }

        split.validate();
        applySplitTree(split.getLeftComponent());
        applySplitTree(split.getRightComponent());
    }

    private void restoreFrameState(@NotNull DockableFrame frame) {
        if (settingsKey == null) {
            return;
        }
        Configuration cfg = Configuration.getInstance();
        Boolean closed = cfg.getProperty(key(frame, "closed"), Boolean.class, null);
        if (closed != null) {
            frame.setClosedState(closed, false);
        }
        Integer width = cfg.getProperty(key(frame, "width"), Integer.class, null);
        if (width != null && width > 80) {
            frame.setPreferredDockWidth(width);
        }
    }

    private void saveFrameState(@NotNull DockableFrame frame) {
        if (settingsKey == null) {
            return;
        }
        Configuration cfg = Configuration.getInstance();
        cfg.setProperty(key(frame, "closed"), frame.isClosed());
        cfg.setProperty(key(frame, "width"), frame.getPreferredDockWidth());
    }

    private ConfigurationKey key(@NotNull DockableFrame frame, @NotNull String suffix) {
        String keyName = "application.ui.dock." + settingsKey + "." + frame.getId() + "." + suffix;
        return new ConfigurationKey() {
            @Override
            public @NotNull String getKeyName() {
                return keyName;
            }

            @Override
            public boolean isSet() {
                return false;
            }

            @Override
            public Class<?> getClassType() {
                return "closed".equals(suffix) ? Boolean.class : Integer.class;
            }
        };
    }

    private static class VerticalTextIcon implements Icon {

        private final Component component;
        private final String text;
        private final boolean westSide;
        private final int width;
        private final int height;

        VerticalTextIcon(@NotNull Component component, @NotNull String text, boolean westSide) {
            this.component = component;
            this.text = text;
            this.westSide = westSide;
            Font font = component.getFont();
            FontMetrics fm = component.getFontMetrics(font);
            this.width = fm.getHeight() + 2;
            this.height = Math.max(24, fm.stringWidth(text) + 8);
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setFont(component.getFont());
                g2.setColor(component.getForeground());
                FontMetrics fm = g2.getFontMetrics();
                if (westSide) {
                    g2.translate(x + 1, y + height - 4);
                    g2.rotate(-Math.PI / 2.0);
                    g2.drawString(text, 0, fm.getAscent());
                } else {
                    g2.translate(x + width - 1, y + 4);
                    g2.rotate(Math.PI / 2.0);
                    g2.drawString(text, 0, fm.getAscent());
                }
            } finally {
                g2.dispose();
            }
        }

        @Override
        public int getIconWidth() {
            return width;
        }

        @Override
        public int getIconHeight() {
            return height;
        }
    }

}
