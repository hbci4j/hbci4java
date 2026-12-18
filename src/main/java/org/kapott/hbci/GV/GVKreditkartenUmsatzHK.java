/**********************************************************************
 *
 * This file is part of HBCI4Java.
 * Copyright (c) 2026 René Marth
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301  USA
 *
 **********************************************************************/

package org.kapott.hbci.GV;

import org.kapott.hbci.GV_Result.GVRKreditkartenUmsatzHK;
import org.kapott.hbci.manager.HBCIHandler;
import org.kapott.hbci.manager.LogFilter;

/**
 * Abruf von Kreditkartenumsaetzen nach FinTS G112 (HKKKU/HIKKU).
 * Parameter und Ergebnis entsprechen {@link GVKreditkartenUmsatzDK} (DKKKU).
 */
public class GVKreditkartenUmsatzHK extends AbstractGVKreditkartenUmsatz<GVRKreditkartenUmsatzHK>
{
    /**
     * @return der Lowlevelname.
     */
    public static String getLowlevelName()
    {
        return "KreditkartenUmsatzHK";
    }

    /**
     * ct.
     * @param handler der HBCI-Handler.
     */
    public GVKreditkartenUmsatzHK(HBCIHandler handler)
    {
        super(handler,getLowlevelName(),new GVRKreditkartenUmsatzHK());

        // Kontoverbindung des Kartenemittenten, Pflicht wenn die BPD sie verlangen (needaccount).
        // Wie bei DKKKU nur national: Kartenkonten haben in den UPD meist keine IBAN, eine
        // uebernommene BIC ohne IBAN waere eine unvollstaendige Kontoverbindung (9160).
        addConstraint("my.country",      "KTV.KIK.country", "",   LogFilter.FILTER_NONE);
        addConstraint("my.blz",          "KTV.KIK.blz",     "",   LogFilter.FILTER_MOST);
        addConstraint("my.number",       "KTV.number",      "",   LogFilter.FILTER_IDS);
        addConstraint("my.subnumber",    "KTV.subnumber",   "",   LogFilter.FILTER_MOST);
    }
}
