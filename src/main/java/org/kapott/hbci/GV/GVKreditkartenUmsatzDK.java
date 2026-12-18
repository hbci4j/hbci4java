/**********************************************************************
 *
 * This file is part of HBCI4Java.
 * Copyright (c) 2026 Franz Bettag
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

import org.kapott.hbci.GV_Result.GVRKreditkartenUmsatzDK;
import org.kapott.hbci.manager.HBCIHandler;
import org.kapott.hbci.manager.LogFilter;

/**
 * Implementierung des von einigen Kreditinstituten angebotenen
 * Geschaeftsvorfalls zum Abruf von Kreditkartenumsaetzen (DKKKU/DIKKU).
 */
public class GVKreditkartenUmsatzDK extends AbstractGVKreditkartenUmsatz<GVRKreditkartenUmsatzDK>
{
    /**
     * @return der Lowlevelname.
     */
    public static String getLowlevelName()
    {
        return "KreditkartenUmsatzDK";
    }

    /**
     * ct.
     * @param handler der HBCI-Handler.
     */
    public GVKreditkartenUmsatzDK(HBCIHandler handler)
    {
        super(handler,getLowlevelName(),new GVRKreditkartenUmsatzDK());

        addConstraint("my.country",      "KTV.KIK.country", "DE", LogFilter.FILTER_NONE);
        addConstraint("my.blz",          "KTV.KIK.blz",     null, LogFilter.FILTER_MOST);
        addConstraint("my.number",       "KTV.number",      null, LogFilter.FILTER_IDS);
        addConstraint("my.subnumber",    "KTV.subnumber",   "",   LogFilter.FILTER_MOST);
    }
}
