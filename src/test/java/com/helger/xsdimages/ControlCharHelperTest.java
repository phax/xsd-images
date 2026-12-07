/*
 * Copyright (C) 2026 Philip Helger (www.helger.com)
 * philip[at]helger[dot]com
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.helger.xsdimages;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Test class for class {@link ControlCharHelper}.
 *
 * @author Philip Helger
 */
public final class ControlCharHelperTest
{
  @Test
  public void testIsControlChar ()
  {
    assertTrue (ControlCharHelper.isControlChar ((char) 0x1b));
    assertTrue (ControlCharHelper.isControlChar ((char) 0x7f));
    assertTrue (ControlCharHelper.isControlChar ((char) 0x9b));
    assertFalse (ControlCharHelper.isControlChar (' '));
    assertFalse (ControlCharHelper.isControlChar ((char) 0xe4));
    assertFalse (ControlCharHelper.isControlChar ((char) 0x221e));
  }

  @Test
  public void testGetEscaped ()
  {
    final String sPlain = "no control chars: " + (char) 0xe4 + " " + (char) 0x221e;
    assertSame (sPlain, ControlCharHelper.getEscaped (sPlain, false));
    final String sEsc = Character.toString (0x1b);
    assertEquals ("\\u001b[31mred", ControlCharHelper.getEscaped (sEsc + "[31mred", false));
    assertEquals ("a\\u000ab\\u0009c\\u009b", ControlCharHelper.getEscaped ("a\nb\tc" + (char) 0x9b, false));
    assertEquals ("a\nb\tc\\u0007", ControlCharHelper.getEscaped ("a\nb\tc" + (char) 0x07, true));
  }
}
