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

package org.kapott.hbci4java.msg;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Hashtable;
import java.util.List;
import java.util.Properties;

import org.junit.Assert;
import org.junit.Test;
import org.kapott.hbci.GV_Result.GVRKUms.UmsLine;
import org.kapott.hbci.GV_Result.GVRKreditkartenUmsatzHK;
import org.kapott.hbci.manager.HBCIKernelImpl;
import org.kapott.hbci.manager.MsgGen;
import org.kapott.hbci.protocol.MSG;
import org.kapott.hbci.structures.Value;
import org.kapott.hbci4java.AbstractTest;

/**
 * Tests fuer HKKKU/HIKKU und HKKKS/HIKKS nach FinTS G112. Nur synthetische Daten.
 */
public class TestKreditkartenG112 extends AbstractTest
{
    private static final String CARD = "0000000000000001";

    /** Alle Felder belegt, Originalbetrag in USD. */
    private static final String FULL = "0000********0003:20261001:20261002:20261031:20261003:" +
        "12,345:USD:D:1,234567:10,:EUR:D:A:B:C:D:E:F:G:H:280:Shop:T42:N:Ref:0042:Okt:Bar:AEE";

    /** Nur Pflichtfelder: ohne Valuta, Originalbetrag und Beschreibungen. */
    private static final String MINIMAL = "0000********0002:20261001:20261002:::::2,5:EUR:C";

    /**
     * Prueft Parameterreihenfolge, Ergebnisfelder und BPD-Restriktionen.
     */
    @Test
    public void testSyntax()
    {
        HBCIKernelImpl kernel = new HBCIKernelImpl(null,"300");

        Assert.assertTrue(kernel.getAllLowlevelJobs().get("KreditkartenUmsatzHK").contains("1"));
        List<String> params = kernel.getLowlevelJobParameterNames("KreditkartenUmsatzHK","1");
        Assert.assertTrue(params.indexOf("KTV.number") < params.indexOf("cardnumber"));
        Assert.assertTrue(params.indexOf("cardnumber") < params.indexOf("cardsubnumber"));
        Assert.assertTrue(params.indexOf("cardsubnumber") < params.indexOf("startdate"));
        Assert.assertTrue(params.indexOf("startdate") < params.indexOf("enddate"));
        Assert.assertTrue(params.indexOf("enddate") < params.indexOf("maxentries"));
        Assert.assertTrue(params.indexOf("maxentries") < params.indexOf("offset"));
        List<String> restrictions = kernel.getLowlevelJobRestrictionNames("KreditkartenUmsatzHK","1");
        Assert.assertTrue(restrictions.contains("timerange"));
        Assert.assertTrue(restrictions.contains("canmaxentries"));
        Assert.assertTrue(restrictions.contains("canrange"));
        Assert.assertTrue(restrictions.contains("needaccount"));

        Assert.assertTrue(kernel.getAllLowlevelJobs().get("KreditkartenSaldoHK").contains("1"));
        params = kernel.getLowlevelJobParameterNames("KreditkartenSaldoHK","1");
        Assert.assertTrue(params.indexOf("KTV.number") < params.indexOf("cardnumber"));
        Assert.assertTrue(params.indexOf("cardnumber") < params.indexOf("cardsubnumber"));
        Assert.assertTrue(kernel.getLowlevelJobRestrictionNames("KreditkartenSaldoHK","1").contains("needaccount"));
    }

    /**
     * Prueft das Wire-Format von HIKKU und die Umwandlung in normale Umsatzzeilen.
     */
    @Test
    public void testUmsaetze() throws Exception
    {
        Properties data = parse("KreditkartenUmsatzHK","HIKKU:4:1:3+" + CARD + "++C:44,:EUR:20261002+20260930+20261031+" + FULL + "+" + MINIMAL);
        String header = prefix(data,".transactions.bookingdate");

        GVRKreditkartenUmsatzHK result = new GVRKreditkartenUmsatzHK();
        result.addTransaction(data,header + ".transactions");
        result.addTransaction(data,header + ".transactions_2");
        List<UmsLine> lines = result.getFlatData();
        Assert.assertEquals(2,lines.size());
        Assert.assertTrue(result.getFlatDataUnbooked().isEmpty());

        UmsLine full = lines.get(0);
        Assert.assertEquals(date(2026,10,2),full.bdate);
        Assert.assertEquals(date(2026,10,3),full.valuta);
        assertAmount("-10",full.value);
        Assert.assertEquals("EUR",full.value.getCurr());
        // Drei Nachkommastellen passen nicht in Value, der Betrag steht nur im Verwendungszweck.
        Assert.assertNull(full.orig_value);
        Assert.assertEquals("Ref",full.customerref);
        Assert.assertEquals("Kreditkartenzahlung",full.text);
        Assert.assertEquals("Shop / A / B / C / D / E / F / G / H / -12.345 USD",full.usage.get(0));

        // Ohne Valuta gilt das Buchungsdatum, ohne Beschreibung "-".
        UmsLine minimal = lines.get(1);
        Assert.assertEquals(date(2026,10,2),minimal.valuta);
        assertAmount("2.5",minimal.value);
        Assert.assertNull(minimal.orig_value);
        Assert.assertEquals("-",minimal.usage.get(0));
    }

    /**
     * Prueft die Zwischensaldi, rueckwaerts gerechnet vom Kartensaldo der Antwort.
     */
    @Test
    public void testZwischensaldo() throws Exception
    {
        // Kartensaldo +44 am 02.10., beide Umsaetze am selben Tag.
        Properties data = parse("KreditkartenUmsatzHK","HIKKU:4:1:3+" + CARD + "++C:44,:EUR:20261002+20260930+20261031+" + FULL + "+" + MINIMAL);
        String header = prefix(data,".transactions.bookingdate");

        GVRKreditkartenUmsatzHK result = umsaetze(data,header);
        result.setBalance(data,header + ".balance","2026-10-31");
        List<UmsLine> lines = result.getFlatData();
        // Die neueste Buchung hat den Kartensaldo, davor wird zurueckgerechnet.
        assertAmount("44",lines.get(1).saldo.value);
        assertAmount("41.5",lines.get(0).saldo.value);
        Assert.assertEquals("EUR",lines.get(0).saldo.value.getCurr());
        Assert.assertEquals(date(2026,10,2),lines.get(0).saldo.timestamp);

        // Endet der Zeitraum vor dem Saldodatum, fehlen ggf. Buchungen: keine Saldi.
        result = umsaetze(data,header);
        result.setBalance(data,header + ".balance","2026-10-01");
        Assert.assertNull(result.getFlatData().get(0).saldo);

        // Liegt eine Buchung nach dem Saldodatum, passt der Saldo nicht: keine Saldi.
        data.setProperty(header + ".balance.date","2026-10-01");
        result = umsaetze(data,header);
        result.setBalance(data,header + ".balance",null);
        Assert.assertNull(result.getFlatData().get(0).saldo);

        // Ohne Kartensaldo keine Saldi.
        data.remove(header + ".balance.value");
        result = umsaetze(data,header);
        result.setBalance(data,header + ".balance",null);
        Assert.assertNull(result.getFlatData().get(0).saldo);
    }

    private static GVRKreditkartenUmsatzHK umsaetze(Properties data, String header)
    {
        GVRKreditkartenUmsatzHK result = new GVRKreditkartenUmsatzHK();
        result.addTransaction(data,header + ".transactions");
        result.addTransaction(data,header + ".transactions_2");
        return result;
    }

    /**
     * Prueft das Wire-Format von HIKKS mit allen optionalen Betraegen.
     */
    @Test
    public void testSaldo() throws Exception
    {
        Properties data = parse("KreditkartenSaldoHK","HIKKS:4:1:3+" + CARD + "+ID01+D:12,34:EUR:20261002:091530+100,01:EUR:C+22,:EUR+500,:EUR+20261031");
        String header = prefix(data,".balance.value");
        assertAmount("-12.34",GVRKreditkartenUmsatzHK.parseValue(data,header + ".balance"));
        assertAmount("100.01",GVRKreditkartenUmsatzHK.parseValue(data,header + ".available"));
        assertAmount("500",GVRKreditkartenUmsatzHK.parseValue(data,header + ".limit"));
        Assert.assertEquals("ID01",data.getProperty(header + ".cardsubnumber"));
    }

    private static void assertAmount(String expected, Value value)
    {
        Assert.assertEquals(0,new BigDecimal(expected).compareTo(value.getBigDecimalValue()));
    }

    private static Properties parse(String job, String segment)
    {
        String data =
            "HNHBK:1:3+000000000000+300+1234567890+1+1234567890:1'" +
            "HIRMG:2:2+0010::Nachricht entgegengenommen.'" +
            "HIRMS:3:2:3+0020::Auftrag ausgefuehrt.'" +
            segment + "'" +
            "HNHBS:5:1+1'";
        data = data.replace("000000000000",String.format("%012d",data.length()));

        HBCIKernelImpl kernel = new HBCIKernelImpl(null,"300");
        kernel.rawNewMsg(job);
        MsgGen gen = kernel.getMsgGen();
        MSG msg = new MSG("CustomMsgRes",data,data.length(),gen);
        Hashtable<String,String> values = new Hashtable<String,String>();
        msg.extractValues(values);
        Properties props = new Properties();
        props.putAll(values);
        return props;
    }

    private static String prefix(Properties data, String suffix)
    {
        for (String key : data.stringPropertyNames())
        {
            if (key.endsWith(suffix))
                return key.substring(0,key.length() - suffix.length());
        }
        throw new AssertionError("kein Feld " + suffix);
    }

    private static java.util.Date date(int year, int month, int day)
    {
        return java.util.Date.from(LocalDate.of(year,month,day).atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
