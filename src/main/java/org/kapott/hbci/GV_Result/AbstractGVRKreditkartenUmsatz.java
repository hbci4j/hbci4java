/**********************************************************************
 *
 * This file is part of HBCI4Java.
 * Copyright (c) 2026 Franz Bettag, René Marth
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
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Properties;

import org.kapott.hbci.structures.Saldo;
import org.kapott.hbci.structures.Value;
import org.kapott.hbci.tools.StringUtil;

/**
 * Gemeinsame Basis der Ergebnisse von DKKKU ({@link GVRKreditkartenUmsatzDK})
 * und HKKKU ({@link GVRKreditkartenUmsatzHK}).
 *
 * Die Buchungen werden als normale {@link GVRKUms.UmsLine} bereitgestellt,
 * damit Anwendungen ihre bestehende Umsatzverarbeitung wiederverwenden koennen.
 * Vorgemerkte Umsaetze gibt es bei beiden Geschaeftsvorfaellen nicht.
 */
public abstract class AbstractGVRKreditkartenUmsatz extends GVRKUms
{
    private final List<UmsLine> booked = new ArrayList<UmsLine>();

    /**
     * Fuegt einen von HBCI4Java dekodierten Umsatz hinzu.
     * @param data dekodierte Nachrichtendaten.
     * @param header Property-Prefix des Umsatzes.
     */
    public abstract void addTransaction(Properties data, String header);

    /**
     * Uebernimmt eine gebuchte Umsatzzeile.
     * @param line die Umsatzzeile.
     */
    protected void addBooked(UmsLine line)
    {
        booked.add(line);
    }

    /**
     * Setzt die Zwischensaldi der Umsaetze.
     * Die Bank liefert keinen Saldo je Buchung, sondern nur den Kartensaldo nach der
     * neuesten Buchung. Die Umsaetze werden nach Buchungsdatum sortiert und die Saldi
     * von diesem Kartensaldo aus rueckwaerts berechnet. Liegt eine Buchung nach dem
     * Datum des Kartensaldos, oder endet der abgefragte Zeitraum davor, bleiben die
     * Saldi leer, weil dann nicht alle Buchungen bis zum Kartensaldo vorliegen.
     * @param data die Antwortdaten.
     * @param path Pfad des Kartensaldos, z.B. "...balance".
     * @param endDate Ende des abgefragten Zeitraums oder NULL.
     */
    public void setBalance(Properties data, String path, String endDate)
    {
        if (booked.isEmpty() || data.getProperty(path + ".value") == null)
            return;

        Value balance = parseValue(data,path);
        String date = data.getProperty(path + ".date");
        Date balanceDate = date != null ? parseDate(date,"Saldodatum") : null;
        Date end = endDate != null && !endDate.isBlank() ? parseDate(endDate,"Enddatum") : null;
        setBalance(balance,balanceDate,end);
    }

    private void setBalance(Value balance, Date balanceDate, Date endDate)
    {
        if (balanceDate != null)
        {
            if (endDate != null && endDate.before(balanceDate))
                return;
            for (UmsLine line : booked)
            {
                if (line.bdate == null || line.bdate.after(balanceDate))
                    return;
            }
        }

        String curr = balance.getCurr();
        for (UmsLine line : booked)
        {
            if (line.bdate == null || line.value == null)
                return;
            if (curr != null && line.value.getCurr() != null && !Objects.equals(curr,line.value.getCurr()))
                return;
        }

        booked.sort(Comparator.comparing((UmsLine line) -> line.bdate));

        BigDecimal saldo = balance.getBigDecimalValue();
        for (int i=booked.size()-1; i>=0; i--)
        {
            UmsLine line = booked.get(i);
            line.saldo = new Saldo();
            line.saldo.timestamp = line.bdate;
            line.saldo.value = new Value(saldo,curr != null ? curr : line.value.getCurr());
            saldo = saldo.subtract(line.value.getBigDecimalValue());
        }
    }

    /**
     * Liest einen Betrag mit Soll/Haben-Kennzeichen.
     * @param data die Antwortdaten.
     * @param path Pfad des Betrags, z.B. "...balance".
     * @return der Betrag, bei Soll negativ.
     */
    public static Value parseValue(Properties data, String path)
    {
        return new Value(parseAmount(data,path),data.getProperty(path + ".curr"));
    }

    /**
     * Liest einen Betrag mit Soll/Haben-Kennzeichen.
     * @param data die Antwortdaten.
     * @param path Pfad des Betrags.
     * @return der Betrag, bei Soll negativ.
     */
    protected static BigDecimal parseAmount(Properties data, String path)
    {
        BigDecimal value = new BigDecimal(StringUtil.normalizeDecimal(data.getProperty(path + ".value")));
        return "D".equals(data.getProperty(path + ".CreditDebit")) ? value.negate() : value;
    }

    /**
     * @see org.kapott.hbci.GV_Result.GVRKUms#getFlatData()
     */
    @Override
    public List<UmsLine> getFlatData()
    {
        return new ArrayList<UmsLine>(booked);
    }

    /**
     * @see org.kapott.hbci.GV_Result.GVRKUms#getFlatDataUnbooked()
     */
    @Override
    public List<UmsLine> getFlatDataUnbooked()
    {
        return Collections.emptyList();
    }

    /**
     * Liest ein Datum im Format JJJJMMTT oder JJJJ-MM-TT.
     * @param value das Datum.
     * @param label Bezeichnung fuer Fehlermeldungen.
     * @return das Datum.
     * @throws IllegalArgumentException wenn das Datum fehlt oder ungueltig ist.
     */
    protected static Date parseDate(String value, String label)
    {
        String normalized = StringUtil.normalize(value);
        if (normalized == null)
            throw new IllegalArgumentException("Kreditkartenumsatz ohne " + label);

        if (normalized.matches("[0-9]{8}"))
            normalized = normalized.substring(0,4) + "-" +
                         normalized.substring(4,6) + "-" +
                         normalized.substring(6,8);

        try
        {
            LocalDate date = LocalDate.parse(normalized);
            return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
        }
        catch (RuntimeException e)
        {
            throw new IllegalArgumentException("Ungueltiges " + label + " im Kreditkartenumsatz",e);
        }
    }
}
