/**********************************************************************
 *
 * This file is part of HBCI4Java.
 * Copyright (c) 2023 Olaf Willuhn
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

package org.kapott.hbci4java.swift;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;
import org.kapott.hbci.GV_Result.GVRKUms;
import org.kapott.hbci.GV_Result.GVRKUms.UmsLine;
import org.kapott.hbci4java.AbstractTest;

/**
 * 
 */
public class TestMT940Parse extends AbstractTest
{
  /**
   * Prüft, dass Tag :61: mit Buchungsdatum gelesen werden kann.
   * @throws Exception
   */
  @Test
  public void test001() throws Exception
  {
    final String mt940 = new String(this.getBytes("test-mt940-001.sta"),StandardCharsets.ISO_8859_1);
    GVRKUms ums = new GVRKUms();
    ums.appendMT940Data(mt940);
    final List<UmsLine> lines = ums.getFlatData();
    Assert.assertEquals(2,lines.size());
    for (UmsLine line:lines)
    {
      Assert.assertNotNull(line.valuta);
      Assert.assertNotNull(line.bdate);
    }
  }

  /**
   * Prüft, dass Tag :61: ihne Buchungsdatum gelesen werden kann.
   * @throws Exception
   */
  @Test
  public void test002() throws Exception
  {
    final String mt940 = new String(this.getBytes("test-mt940-002.sta"),StandardCharsets.ISO_8859_1);
    GVRKUms ums = new GVRKUms();
    ums.appendMT940Data(mt940);
    final List<UmsLine> lines = ums.getFlatData();
    Assert.assertEquals(2,lines.size());
    for (UmsLine line:lines)
    {
      Assert.assertNotNull(line.valuta);
      Assert.assertNotNull(line.bdate);
    }
  }

  /**
   * Prüft, dass das optionale Tag :86: immer dem richtigen Umsatz zugeordnet wird, auch wenn
   * es bei einem anderen Umsatz fehlt. Das :86: nach dem Schlusssaldo gehört zu keinem Umsatz.
   * @throws Exception
   */
  @Test
  public void test003() throws Exception
  {
    final String mt940 = new String(this.getBytes("test-mt940-003.sta"),StandardCharsets.ISO_8859_1);
    GVRKUms ums = new GVRKUms();
    ums.appendMT940Data(mt940);
    final List<UmsLine> lines = ums.getFlatData();
    Assert.assertEquals(4,lines.size());

    Assert.assertEquals(-80000L,lines.get(0).value.getLongValue());
    Assert.assertEquals("Miete November",String.join("",lines.get(0).usage));
    Assert.assertEquals("VERMIETER",lines.get(0).other.name);

    // Umsatz ohne :86:
    Assert.assertEquals(-250L,lines.get(1).value.getLongValue());
    Assert.assertNull(lines.get(1).gvcode);
    Assert.assertNull(lines.get(1).other);
    Assert.assertTrue(lines.get(1).usage.isEmpty());

    Assert.assertEquals(300000L,lines.get(2).value.getLongValue());
    Assert.assertEquals("Gehalt Oktober",String.join("",lines.get(2).usage));
    Assert.assertEquals("MUSTERMANN GMBH",lines.get(2).other.name);

    // Letzter Umsatz ohne :86:. Danach folgt nur noch das :86: des Kontoauszuges
    Assert.assertEquals(-1000L,lines.get(3).value.getLongValue());
    Assert.assertNull(lines.get(3).gvcode);
    Assert.assertNull(lines.get(3).additional);
    Assert.assertTrue(lines.get(3).usage.isEmpty());
  }

}


