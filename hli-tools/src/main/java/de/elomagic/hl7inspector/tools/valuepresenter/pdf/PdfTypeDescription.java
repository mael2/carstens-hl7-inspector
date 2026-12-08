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
package de.elomagic.hl7inspector.tools.valuepresenter.pdf;

import de.elomagic.hl7inspector.tools.valuepresenter.ValueTypeDescription;
import de.elomagic.hl7inspector.tools.valuepresenter.AbstractValueTypePresenterUI;
import org.springframework.stereotype.Component;

@Component
public class PdfTypeDescription implements ValueTypeDescription {

    @Override
    public String getId() {
        return "base64+pdf";
    }

    @Override
    public String getDisplayShortText() {
        return "PDF";
    }

    @Override
    public String getDisplayText() {
        return "Base64 encoded PDF document";
    }

    @Override
    public boolean isBase64Encoded() {
        return true;
    }

    @Override
    public Class<? extends AbstractValueTypePresenterUI> getUIClass() {
        return PdfDocumentPresenterUI.class;
    }

}
