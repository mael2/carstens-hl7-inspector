/*
 * HL7 Inspector - Shared
 *
 * Copyright © 2000-present Carsten Rambow (hl7inspector.dev@elomagic.de)
 *
 * This file is part of HL7 Inspector - Shared.
 *
 * HL7 Inspector - Shared is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * HL7 Inspector - Shared is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with HL7 Inspector - Shared. If not, see <https://www.gnu.org/licenses/>.
 */
package de.elomagic.hl7inspector.shared.ui.actions;

import de.elomagic.hl7inspector.shared.events.ShowDocumentFindBarEvent;
import de.elomagic.hl7inspector.platform.events.EventMessengerProcessor;
import de.elomagic.hl7inspector.platform.ui.actions.AbstractThenPublishAction;
import de.elomagic.hl7inspector.platform.utils.PlatformTool;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.swing.KeyStroke;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

@Component
public class ShowDocumentFindBarAction extends AbstractThenPublishAction {
    
    public @Autowired ShowDocumentFindBarAction(EventMessengerProcessor eventMessengerProcessor) {
        super(eventMessengerProcessor);

        setName("find");
        setShortDescription("find");
        setSmallIcon("find.png");
        setAcceleratorKey(KeyStroke.getKeyStroke(KeyEvent.VK_F, PlatformTool.isMacOS() ? InputEvent.META_DOWN_MASK : InputEvent.CTRL_DOWN_MASK));

        thenPublish(ShowDocumentFindBarEvent.class);
    }

}
