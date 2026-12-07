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
package com.helger.xsdimages.schema;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.Immutable;
import com.helger.phoxtrot.xsd.XsdElementView;

/**
 * The element a diagram is drawn for, located by {@link FragmentLocator}.
 *
 * @param path
 *        The element path the fragment was located by, e.g. <code>Invoice/Delivery/Address</code>.
 * @param element
 *        The element declaration.
 * @param minOccurs
 *        The minimum occurrence of the element in its parent (1 for a global element).
 * @param maxOccurs
 *        The maximum occurrence of the element in its parent (1 for a global element).
 * @param reference
 *        <code>true</code> if the element is a reference to a global element declaration inside a
 *        parent.
 * @author Philip Helger
 */
@Immutable
public record XsdFragment (@NonNull @Nonempty String path,
                           @NonNull XsdElementView element,
                           int minOccurs,
                           int maxOccurs,
                           boolean reference)
{
  /**
   * @return The path as a file name part: the path segments joined with <code>.</code>, without
   *         namespace URIs.
   */
  @NonNull
  @Nonempty
  public String getFileNameBase ()
  {
    final StringBuilder aSB = new StringBuilder ();
    for (final String sSegment : path.split ("/"))
    {
      if (sSegment.isEmpty ())
        continue;
      if (aSB.length () > 0)
        aSB.append ('.');
      // Strip a namespace URI in Clark notation
      final int nClose = sSegment.lastIndexOf ('}');
      aSB.append (nClose >= 0 ? sSegment.substring (nClose + 1) : sSegment);
    }
    return aSB.toString ();
  }
}
