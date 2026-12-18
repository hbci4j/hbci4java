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

import java.util.Properties;

import org.kapott.hbci.GV_Result.GVRKreditkartenUmsaetze;
import org.kapott.hbci.exceptions.HBCI_Exception;
import org.kapott.hbci.manager.HBCIHandler;
import org.kapott.hbci.manager.HBCIUtilsInternal;
import org.kapott.hbci.manager.LogFilter;
import org.kapott.hbci.status.HBCIMsgStatus;

/**
 * Abruf von Kreditkartenumsaetzen nach FinTS G112 (HKKKU/HIKKU).
 * Parameter und Ergebnis entsprechen {@link GVKreditkartenUmsatz} (DKKKU).
 */
public class GVKreditkartenUmsaetze extends HBCIJobImpl<GVRKreditkartenUmsaetze>
{
    /**
     * @return der Lowlevelname.
     */
    public static String getLowlevelName()
    {
        return "KreditkartenUmsaetze";
    }

    /**
     * ct.
     * @param handler der HBCI-Handler.
     */
    public GVKreditkartenUmsaetze(HBCIHandler handler)
    {
        super(handler,getLowlevelName(),new GVRKreditkartenUmsaetze());

        // Kontoverbindung des Kartenemittenten, Pflicht wenn die BPD sie verlangen (needaccount).
        // Wie bei DKKKU nur national: Kartenkonten haben in den UPD meist keine IBAN, eine
        // uebernommene BIC ohne IBAN waere eine unvollstaendige Kontoverbindung (9160).
        addConstraint("my.country",      "KTV.KIK.country", "",   LogFilter.FILTER_NONE);
        addConstraint("my.blz",          "KTV.KIK.blz",     "",   LogFilter.FILTER_MOST);
        addConstraint("my.number",       "KTV.number",      "",   LogFilter.FILTER_IDS);
        addConstraint("my.subnumber",    "KTV.subnumber",   "",   LogFilter.FILTER_MOST);
        addConstraint("cardnumber",      "cardnumber",      null, LogFilter.FILTER_IDS);
        addConstraint("cardsubnumber",   "cardsubnumber",   "",   LogFilter.FILTER_MOST);
        addConstraint("startdate",       "startdate",       "",   LogFilter.FILTER_NONE);
        addConstraint("enddate",         "enddate",         "",   LogFilter.FILTER_NONE);
        addConstraint("maxentries",      "maxentries",      "",   LogFilter.FILTER_NONE);
        addConstraint("offset",          "offset",          "",   LogFilter.FILTER_MOST);
    }

    /**
     * @see org.kapott.hbci.GV.HBCIJobImpl#redoAllowed()
     */
    @Override
    protected boolean redoAllowed()
    {
        return true;
    }

    /**
     * @see org.kapott.hbci.GV.HBCIJobImpl#extractResults(org.kapott.hbci.status.HBCIMsgStatus, java.lang.String, int)
     */
    @Override
    protected void extractResults(HBCIMsgStatus msgstatus, String header, int idx)
    {
        Properties result = msgstatus.getData();
        for (int i=0; ; i++)
        {
            String transactionHeader = HBCIUtilsInternal.withCounter(header + ".transactions",i);
            if (result.getProperty(transactionHeader + ".bookingdate") == null)
                break;

            try
            {
                jobResult.addTransaction(result,transactionHeader);
            }
            catch (IllegalArgumentException | ArithmeticException e)
            {
                throw new HBCI_Exception("Kreditkartenumsatz konnte nicht gelesen werden",e);
            }
        }
    }
}
