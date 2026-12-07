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

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.Immutable;
import com.helger.base.string.StringHex;

/**
 * Makes text from a schema safe to show. XML 1.1 schemas may contain control characters (as
 * character references), which would otherwise reach a terminal as escape sequences or end up as
 * invalid characters in an SVG document.
 *
 * @author Philip Helger
 */
@Immutable
public final class ControlCharHelper
{
  private ControlCharHelper ()
  {}

  /**
   * @param c
   *        The character to check.
   * @return <code>true</code> for a C0 control character, DEL or a C1 control character.
   */
  public static boolean isControlChar (final char c)
  {
    return c < 0x20 || (c >= 0x7f && c <= 0x9f);
  }

  /**
   * Replace all control characters with a visible <code>&#92;u</code> notation with four
   * lower case hex digits.
   *
   * @param sText
   *        The text. May not be <code>null</code>.
   * @param bKeepLineBreaks
   *        <code>true</code> to keep line feeds and tabs, e.g. in multi-line messages.
   * @return The text without control characters. Never <code>null</code>.
   */
  @NonNull
  public static String getEscaped (@NonNull final String sText, final boolean bKeepLineBreaks)
  {
    StringBuilder aSB = null;
    for (int i = 0; i < sText.length (); i++)
    {
      final char c = sText.charAt (i);
      final boolean bEscape = isControlChar (c) && !(bKeepLineBreaks && (c == '\n' || c == '\t'));
      if (bEscape && aSB == null)
        aSB = new StringBuilder (sText.length () + 16).append (sText, 0, i);
      if (aSB != null)
      {
        if (bEscape)
          aSB.append ("\\u").append (StringHex.getHexStringLeadingZero (c, 4));
        else
          aSB.append (c);
      }
    }
    return aSB == null ? sText : aSB.toString ();
  }
}
