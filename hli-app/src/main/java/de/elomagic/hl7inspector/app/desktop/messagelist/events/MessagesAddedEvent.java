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
package de.elomagic.hl7inspector.app.desktop.messagelist.events;

import de.elomagic.hl7inspector.shared.hl7.model.Message;

import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationEvent;

import java.util.Collection;

public class MessagesAddedEvent extends ApplicationEvent {

    private final transient Collection<? extends Message> messages;

    public MessagesAddedEvent(@NotNull Object source, @NotNull  Collection<? extends Message> messages) {
        super(source);

        this.messages = messages;
    }

    @NotNull
    public Collection<? extends Message> getMessages() {
        return messages;
    }
}
