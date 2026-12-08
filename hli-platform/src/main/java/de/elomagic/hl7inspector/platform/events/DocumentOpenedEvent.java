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
package de.elomagic.hl7inspector.platform.events;

import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationEvent;

import java.awt.Component;

/**
 * Occur when document was successful opened (Content now visible for the user).
 *
 * Compare also with {@link OpenDocumentEvent} .
 */
public class DocumentOpenedEvent extends ApplicationEvent {

    private final String id;
    private final Component component;
    private final String title;

    public DocumentOpenedEvent(@NotNull Object source, @NotNull String id, @NotNull Component component, @NotNull String title) {
        super(source);

        this.id = id;
        this.component = component;
        this.title = title;
    }

    @NotNull
    public String getId() {
        return id;
    }

    @NotNull
    public Component getComponent() {
        return component;
    }

    @NotNull
    public String getTitle() {
        return title;
    }

}
