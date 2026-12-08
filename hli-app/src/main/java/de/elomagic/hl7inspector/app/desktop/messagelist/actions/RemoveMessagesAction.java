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
package de.elomagic.hl7inspector.app.desktop.messagelist.actions;

import de.elomagic.hl7inspector.app.desktop.messagelist.events.RemoveMessagesEvent;
import de.elomagic.hl7inspector.platform.events.EventMessengerProcessor;
import de.elomagic.hl7inspector.platform.ui.actions.AbstractThenPublishAction;
import de.elomagic.hl7inspector.platform.utils.PlatformTool;

import org.springframework.stereotype.Component;

import javax.swing.KeyStroke;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

@Component
public class RemoveMessagesAction extends AbstractThenPublishAction {

    public RemoveMessagesAction(EventMessengerProcessor eventMessengerProcessor) {
        super(eventMessengerProcessor);

        setName("remove_selected_messages");
        setShortDescription("remove_selected_messages_description");
        setSmallIcon("edit-clear.png");
        setAcceleratorKey(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, PlatformTool.isMacOS() ? InputEvent.META_DOWN_MASK : InputEvent.CTRL_DOWN_MASK));

        thenPublish(RemoveMessagesEvent.class);
    }

}
