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
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.IntConsumer;

public class DocumentTabPane<D extends DocumentData<?>> extends JPanel {

    private final JTabbedPane tabbedPane = new JTabbedPane();
    private final List<D> documents = new ArrayList<>();

    public DocumentTabPane() {
        super(new BorderLayout());

        tabbedPane.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        tabbedPane.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_CLOSABLE, true);
        tabbedPane.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_CLOSE_CALLBACK, (IntConsumer) this::closeTabAt);

        add(tabbedPane, BorderLayout.CENTER);
    }

    public void setTabPlacement(int tabPlacement) {
        tabbedPane.setTabPlacement(tabPlacement);
    }

    public void openDocument(@NotNull D document) {
        int existingIndex = findDocumentIndex(document.getId());
        if (existingIndex >= 0) {
            tabbedPane.setSelectedIndex(existingIndex);
            return;
        }

        if (document.getComponent() instanceof JComponent jc) {
            jc.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_CLOSABLE, document.isClosable());
        }

        documents.add(document);
        tabbedPane.addTab(document.getTitle(), document.getIcon(), document.getComponent());
        tabbedPane.setSelectedIndex(tabbedPane.getTabCount() - 1);
    }

    public void closeDocument(@NotNull String id) {
        int index = findDocumentIndex(id);
        if (index >= 0) {
            closeTabAt(index);
        }
    }

    private void closeTabAt(int index) {
        if (index >= 0 && index < documents.size()) {
            D removed = documents.remove(index);
            tabbedPane.removeTabAt(index);
            onDocumentClosed(removed);
        }
    }

    protected void onDocumentClosed(@NotNull D document) {
        // Hook for subclasses
    }

    public @Nullable D getDocument(@NotNull String id) {
        int index = findDocumentIndex(id);
        return index >= 0 ? documents.get(index) : null;
    }

    public @NotNull List<D> getDocuments() {
        return Collections.unmodifiableList(documents);
    }

    public @Nullable D getSelectedDocument() {
        int index = tabbedPane.getSelectedIndex();
        return index >= 0 && index < documents.size() ? documents.get(index) : null;
    }

    public void setSelected(@NotNull String id) {
        int index = findDocumentIndex(id);
        if (index >= 0) {
            tabbedPane.setSelectedIndex(index);
        }
    }

    private int findDocumentIndex(@NotNull String id) {
        for (int i = 0; i < documents.size(); i++) {
            if (Objects.equals(documents.get(i).getId(), id)) {
                return i;
            }
        }
        return -1;
    }

}
