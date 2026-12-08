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
package de.elomagic.hl7inspector.tools.generator.tabs;

import de.elomagic.hl7inspector.platform.ui.components.AbstractToolTabDocumentPanel;
import de.elomagic.hl7inspector.platform.ui.components.HighlighterPanel;
import de.elomagic.hl7inspector.platform.utils.LocaleTool;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import javax.swing.ImageIcon;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.format.DateTimeFormatter;

@Component
public class LogTabPanel extends AbstractToolTabDocumentPanel {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    private final HighlighterPanel highlighterPane;

    @Autowired
    public LogTabPanel(HighlighterPanel highlighterPane) {
        this.highlighterPane = highlighterPane;
    }

    @PostConstruct
    private void initUI() {
        setLayout(new BorderLayout());

        JScrollPane sp = new JScrollPane(highlighterPane);

        add(sp, BorderLayout.CENTER);

        setPreferredSize(new Dimension(400, 200));
    }

    @Override
    public @NotNull String getTitle() {
        return LocaleTool.get("generator_log");
    }

    @Override
    public @Nullable ImageIcon getIcon() {
        return null;
    }

    @EventListener
    public void handleMessageGeneratorLoggedEvent(MessageGeneratorLoggedEvent e) {
        String line = e.getEventTime().format(FORMATTER) + " " + e.getMessage();
        highlighterPane.addLine(line);
    }

}
