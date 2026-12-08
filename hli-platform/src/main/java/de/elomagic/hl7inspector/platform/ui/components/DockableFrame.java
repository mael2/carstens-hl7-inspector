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

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.JPanel;

public class DockableFrame extends JPanel {

    public enum Position {
        WEST,
        EAST
    }

    private final String id;
    private String title;
    private Position position = Position.WEST;
    private boolean closed = false;
    private int preferredDockWidth = 220;
    private transient DockablePane ownerPane;

    public DockableFrame(@NotNull String id, @NotNull String title) {
        this.id = id;
        this.title = title;
    }

    public @NotNull String getId() {
        return id;
    }

    public @NotNull String getTitle() {
        return title;
    }

    public void setTitle(@NotNull String title) {
        this.title = title;
        if (ownerPane != null) {
            ownerPane.refreshFrameTitle(this);
        }
    }

    public @NotNull Position getPosition() {
        return position;
    }

    public void setPosition(@NotNull Position position) {
        this.position = position;
        if (ownerPane != null) {
            ownerPane.relayout();
        }
    }

    public boolean isClosed() {
        return closed;
    }

    public void dock() {
        setClosedState(false, true);
    }

    public void close() {
        setClosedState(true, true);
    }

    void setOwnerPane(@Nullable DockablePane ownerPane) {
        this.ownerPane = ownerPane;
    }

    void setClosedState(boolean closed, boolean notifyPane) {
        if (this.closed != closed) {
            this.closed = closed;
            setVisible(!closed);
            if (notifyPane && ownerPane != null) {
                ownerPane.onFrameStateChanged(this);
            }
        }
    }

    int getPreferredDockWidth() {
        int prefW = getPreferredSize() != null ? getPreferredSize().width : 0;
        return preferredDockWidth > 0 ? preferredDockWidth : Math.max(prefW, 200);
    }

    void setPreferredDockWidth(int preferredDockWidth) {
        if (preferredDockWidth > 60) {
            this.preferredDockWidth = preferredDockWidth;
        }
    }

}
