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

import org.kapott.hbci.GV_Result.GVRKreditkartenUmsatzHK;
import org.kapott.hbci.GV_Result.GVRSaldoReq;
import org.kapott.hbci.exceptions.HBCI_Exception;
import org.kapott.hbci.manager.HBCIHandler;
import org.kapott.hbci.manager.HBCIUtils;
import org.kapott.hbci.manager.LogFilter;
import org.kapott.hbci.status.HBCIMsgStatus;
import org.kapott.hbci.structures.Konto;
import org.kapott.hbci.structures.Saldo;

/**
 * Abruf des Kreditkartensaldos nach FinTS G112 (HKKKS/HIKKS).
 * Das Ergebnis ist ein normales {@link GVRSaldoReq}: aktueller Saldo als
 * {@code ready}, verfuegbarer Betrag als {@code available}, Kreditrahmen als {@code kredit}.
 */
public class GVKreditkartenSaldoHK extends HBCIJobImpl<GVRSaldoReq>
{
    /**
     * @return der Lowlevelname.
     */
    public static String getLowlevelName()
    {
        return "KreditkartenSaldoHK";
    }

    /**
     * ct.
     * @param handler der HBCI-Handler.
     */
    public GVKreditkartenSaldoHK(HBCIHandler handler)
    {
        super(handler,getLowlevelName(),new GVRSaldoReq());

        // Kontoverbindung des Kartenemittenten, Pflicht wenn die BPD sie verlangen (needaccount).
        // Wie bei DKKKU nur national: Kartenkonten haben in den UPD meist keine IBAN, eine
        // uebernommene BIC ohne IBAN waere eine unvollstaendige Kontoverbindung (9160).
        addConstraint("my.country",      "KTV.KIK.country", "",   LogFilter.FILTER_NONE);
        addConstraint("my.blz",          "KTV.KIK.blz",     "",   LogFilter.FILTER_MOST);
        addConstraint("my.number",       "KTV.number",      "",   LogFilter.FILTER_IDS);
        addConstraint("my.subnumber",    "KTV.subnumber",   "",   LogFilter.FILTER_MOST);
        addConstraint("cardnumber",      "cardnumber",      null, LogFilter.FILTER_IDS);
        addConstraint("cardsubnumber",   "cardsubnumber",   "",   LogFilter.FILTER_MOST);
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
        try
        {
            GVRSaldoReq.Info info = new GVRSaldoReq.Info();
            info.konto = new Konto();
            info.konto.number = result.getProperty(header + ".cardnumber");
            info.konto.subnumber = result.getProperty(header + ".cardsubnumber");

            info.ready = new Saldo();
            info.ready.value = GVRKreditkartenUmsatzHK.parseValue(result,header + ".balance");
            info.ready.timestamp = HBCIUtils.strings2DateTimeISO(result.getProperty(header + ".balance.date"),
                                                                 result.getProperty(header + ".balance.time"));

            if (result.getProperty(header + ".available.value") != null)
                info.available = GVRKreditkartenUmsatzHK.parseValue(result,header + ".available");

            if (result.getProperty(header + ".limit.value") != null)
                info.kredit = GVRKreditkartenUmsatzHK.parseValue(result,header + ".limit");

            jobResult.store(info);
        }
        catch (IllegalArgumentException | ArithmeticException e)
        {
            throw new HBCI_Exception("Kreditkartensaldo konnte nicht gelesen werden",e);
        }
    }
}
