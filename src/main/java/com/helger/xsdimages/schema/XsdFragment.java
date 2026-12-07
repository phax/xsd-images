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
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.Immutable;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.phoxtrot.xsd.XsdComplexTypeView;
import com.helger.phoxtrot.xsd.XsdElementView;

/**
 * The element or named complex type a diagram is drawn for, located by {@link FragmentLocator}.
 * Exactly one of <code>element</code> and <code>type</code> is set.
 *
 * @param path
 *        The path the fragment was located by, e.g. <code>Invoice/Delivery/Address</code> or
 *        <code>AddressType/Street</code>.
 * @param typePath
 *        <code>true</code> if the path starts with a type name instead of a global element name.
 * @param element
 *        The element declaration, or <code>null</code> for a type fragment.
 * @param type
 *        The named complex type, or <code>null</code> for an element fragment.
 * @param minOccurs
 *        The minimum occurrence of the element in its parent (1 for a global element or a type).
 * @param maxOccurs
 *        The maximum occurrence of the element in its parent (1 for a global element or a type).
 * @param reference
 *        <code>true</code> if the element is a reference to a global element declaration inside a
 *        parent.
 * @author Philip Helger
 */
@Immutable
public record XsdFragment (@NonNull @Nonempty String path,
                           boolean typePath,
                           @Nullable XsdElementView element,
                           @Nullable XsdComplexTypeView type,
                           int minOccurs,
                           int maxOccurs,
                           boolean reference)
{
  /** The file name prefix of fragments whose path starts with a type name. */
  public static final String TYPE_FILE_NAME_PREFIX = "type.";

  /**
   * Constructor checking that exactly one of element and type is set.
   */
  public XsdFragment
  {
    ValueEnforcer.notEmpty (path, "Path");
    ValueEnforcer.isTrue ((element == null) != (type == null), "Exactly one of element and type must be set");
  }

  /**
   * Create a fragment for an element.
   *
   * @param sPath
   *        The path the element was located by. May neither be <code>null</code> nor empty.
   * @param bTypePath
   *        <code>true</code> if the path starts with a type name.
   * @param aElement
   *        The element declaration. May not be <code>null</code>.
   * @param nMinOccurs
   *        The minimum occurrence of the element in its parent.
   * @param nMaxOccurs
   *        The maximum occurrence of the element in its parent.
   * @param bReference
   *        <code>true</code> if the element is a reference to a global element inside a parent.
   * @return The new fragment. Never <code>null</code>.
   */
  @NonNull
  public static XsdFragment ofElement (@NonNull @Nonempty final String sPath,
                                       final boolean bTypePath,
                                       @NonNull final XsdElementView aElement,
                                       final int nMinOccurs,
                                       final int nMaxOccurs,
                                       final boolean bReference)
  {
    ValueEnforcer.notNull (aElement, "Element");
    return new XsdFragment (sPath, bTypePath, aElement, null, nMinOccurs, nMaxOccurs, bReference);
  }

  /**
   * Create a fragment for a named complex type.
   *
   * @param sPath
   *        The path, the type name. May neither be <code>null</code> nor empty.
   * @param aType
   *        The complex type. May not be <code>null</code>.
   * @return The new fragment. Never <code>null</code>.
   */
  @NonNull
  public static XsdFragment ofType (@NonNull @Nonempty final String sPath, @NonNull final XsdComplexTypeView aType)
  {
    ValueEnforcer.notNull (aType, "Type");
    return new XsdFragment (sPath, true, null, aType, 1, 1, false);
  }

  /**
   * @return The path as a file name part: the path segments joined with <code>.</code>, without
   *         namespace URIs, with the prefix {@link #TYPE_FILE_NAME_PREFIX} for a path that starts
   *         with a type name.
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
    return typePath ? TYPE_FILE_NAME_PREFIX + aSB.toString () : aSB.toString ();
  }
}
