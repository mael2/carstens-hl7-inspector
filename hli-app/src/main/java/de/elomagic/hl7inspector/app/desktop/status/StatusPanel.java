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

import de.elomagic.hl7inspector.shared.desktop.StatusLineToolDescriptor;

import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.FlowLayout;
import java.util.Comparator;

@Component
public class StatusPanel extends JPanel {

    private final transient ListableBeanFactory listableBeanFactory;

    @Autowired
    public StatusPanel(ListableBeanFactory listableBeanFactory) {
        super(new FlowLayout(FlowLayout.RIGHT, 10, 0));

        this.listableBeanFactory = listableBeanFactory;
    }

    @PostConstruct
    private void initUI() {
        setBorder(BorderFactory.createEmptyBorder());

        rebuildUI();
    }

    public void rebuildUI() {
        removeAll();

        listableBeanFactory.getBeansOfType(StatusLineToolDescriptor.class).values().stream()
                .sorted(Comparator.comparingDouble(StatusLineToolDescriptor::getPriority))
                .filter(StatusLineToolDescriptor::isEnabled)
                .forEach(d -> add(d.getComponent()));
    }

}
