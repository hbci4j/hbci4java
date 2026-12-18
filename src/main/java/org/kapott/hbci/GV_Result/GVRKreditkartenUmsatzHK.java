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

package org.kapott.hbci.GV_Result;

import java.math.BigDecimal;
import java.util.Properties;

import org.kapott.hbci.manager.HBCIUtilsInternal;
import org.kapott.hbci.structures.Value;
import org.kapott.hbci.tools.StringUtil;

/**
 * Ergebnis des Kreditkarten-Umsatzabrufs HKKKU/HIKKU nach FinTS G112.
 */
public class GVRKreditkartenUmsatzHK extends AbstractGVRKreditkartenUmsatz
{
    /**
     * Fuegt einen von HBCI4Java dekodierten HIKKU-Umsatz hinzu.
     * @param data dekodierte Nachrichtendaten.
     * @param header Property-Prefix des Umsatzes.
     */
    @Override
    public void addTransaction(Properties data, String header)
    {
        UmsLine line = new UmsLine();
        line.bdate = parseDate(data.getProperty(header + ".bookingdate"),"Buchungsdatum");

        // Die Valuta ist in G112 optional. Ersatzweise das Buchungsdatum.
        String valuta = data.getProperty(header + ".valuedate");
        line.valuta = valuta != null ? parseDate(valuta,"Valutadatum") : line.bdate;

        line.value = parseValue(data,header + ".booked");
        line.customerref = StringUtil.normalize(data.getProperty(header + ".reference"));
        line.text = "Kreditkartenzahlung";
        line.isCamt = true;

        // Haendler und die vier Beschreibungen ergeben den Verwendungszweck.
        String purpose = StringUtil.normalize(data.getProperty(header + ".merchant"));
        for (int i=0;i<4;i++)
        {
            String description = HBCIUtilsInternal.withCounter(header + ".description",i);
            purpose = StringUtil.joinDescription(purpose,StringUtil.joinDescription(data.getProperty(description + ".text"),
                                                                                    data.getProperty(description + ".additional")));
        }
        if (data.getProperty(header + ".original.value") != null)
        {
            BigDecimal original = parseAmount(data,header + ".original");
            String currency = data.getProperty(header + ".original.curr");
            purpose = StringUtil.joinDescription(purpose,original.toPlainString() + " " + currency);
            // Value kennt nur zwei Nachkommastellen, Fremdwaehrungen koennen mehr haben.
            if (original.stripTrailingZeros().scale() <= 2)
                line.orig_value = new Value(original,currency);
        }
        line.addUsage(purpose != null ? purpose : "-");
        addBooked(line);
    }

    /**
     * Liest einen Betrag mit Soll-/Haben-Kennzeichen.
     * @param data dekodierte Nachrichtendaten.
     * @param path Property-Prefix des Betrags.
     * @return der Betrag, bei Kennzeichen D negativ.
     * @throws ArithmeticException bei mehr als zwei Nachkommastellen.
     */
    public static Value parseValue(Properties data, String path)
    {
        return new Value(parseAmount(data,path),data.getProperty(path + ".curr"));
    }

    private static BigDecimal parseAmount(Properties data, String path)
    {
        BigDecimal value = new BigDecimal(StringUtil.normalizeDecimal(data.getProperty(path + ".value")));
        return "D".equals(data.getProperty(path + ".CreditDebit")) ? value.negate() : value;
    }
}
