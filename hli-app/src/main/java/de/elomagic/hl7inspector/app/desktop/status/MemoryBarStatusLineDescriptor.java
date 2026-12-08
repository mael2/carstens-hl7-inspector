/*
 * HL7 Inspector
 *
 * Copyright © 2000-present Carsten Rambow (hl7inspector.dev@elomagic.de)
 *
 * This file is part of HL7 Inspector.
 *
 * HL7 Inspector is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * HL7 Inspector is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with HL7 Inspector. If not, see <https://www.gnu.org/licenses/>.
 */
package de.elomagic.hl7inspector.app.desktop.status;

import com.formdev.flatlaf.FlatClientProperties;

import de.elomagic.hl7inspector.shared.desktop.StatusLineToolDescriptor;

import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import javax.swing.JComponent;
import javax.swing.JProgressBar;
import javax.swing.Timer;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

@Component
public class MemoryBarStatusLineDescriptor implements StatusLineToolDescriptor {

    @Override
    public float getPriority() {
        return 1100;
    }

    @Override
    public @NotNull JComponent getComponent() {
        return new MemoryBar();
    }

    private static class MemoryBar extends JProgressBar {

        private final Timer timer;

        MemoryBar() {
            setStringPainted(true);
            setFocusable(false);
            setBorderPainted(false);
            setPreferredSize(new Dimension(130, 18));
            putClientProperty(FlatClientProperties.STYLE, "arc: 4");
            updateMemory();

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    System.gc();
                    updateMemory();
                }
            });

            timer = new Timer(1000, e -> updateMemory());
        }

        @Override
        public void addNotify() {
            super.addNotify();
            timer.start();
        }

        @Override
        public void removeNotify() {
            timer.stop();
            super.removeNotify();
        }

        private void updateMemory() {
            Runtime rt = Runtime.getRuntime();
            long total = rt.totalMemory();
            long used = total - rt.freeMemory();
            long max = rt.maxMemory();
            int usedMb = (int) (used / (1024 * 1024));
            int totalMb = (int) (total / (1024 * 1024));
            int maxMb = (int) (max / (1024 * 1024));
            setMaximum(Math.max(1, totalMb));
            setValue(usedMb);
            setString(usedMb + "M of " + totalMb + "M");
            setToolTipText("Heap: " + usedMb + " MB / " + totalMb + " MB (max " + maxMb + " MB)");
        }
    }

}
