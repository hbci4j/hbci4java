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

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Properties;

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
