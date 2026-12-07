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
package com.helger.xsdimages.diagram;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.base.id.IHasID;
import com.helger.base.lang.EnumHelper;

/**
 * The image variants that can be rendered for one fragment. Each variant is a preset of
 * {@link DiagramOptions} and is used as suffix of the image file name.
 *
 * @author Philip Helger
 */
public enum EDiagramVariant implements IHasID <String>
{
  /** The fragment element with its direct children only. */
  COLLAPSED ("collapsed"),
  /** The fragment element expanded recursively up to the configured depth. */
  EXPANDED ("expanded"),
  /** Like {@link #COLLAPSED}, with the attributes listed. */
  ATTRIBUTES ("attributes"),
  /** Like {@link #COLLAPSED}, with type name, facets and enumerations below each element. */
  TYPES ("types"),
  /** Expanded up to the configured depth, with attributes, types and facets. */
  FULL ("full");

  private final String m_sID;

  EDiagramVariant (@NonNull @Nonempty final String sID)
  {
    m_sID = sID;
  }

  /** @return The ID of the variant as used on the command line. Never <code>null</code>. */
  @NonNull
  @Nonempty
  public String getID ()
  {
    return m_sID;
  }

  /**
   * Get the diagram options of this variant.
   *
   * @param nExpandedDepth
   *        The number of element levels below the fragment element to expand for
   *        {@link #EXPANDED} and {@link #FULL}. Must be &ge; 1.
   * @return The options without the visual settings. Never <code>null</code>.
   */
  @NonNull
  public DiagramOptions getOptions (final int nExpandedDepth)
  {
    return switch (this)
    {
      case COLLAPSED -> new DiagramOptions (1, false, false);
      case EXPANDED -> new DiagramOptions (nExpandedDepth, false, false);
      case ATTRIBUTES -> new DiagramOptions (1, true, false);
      case TYPES -> new DiagramOptions (1, false, true);
      case FULL -> new DiagramOptions (nExpandedDepth, true, true);
    };
  }

  /**
   * Find the variant with the given ID.
   *
   * @param sID
   *        The ID to search. May be <code>null</code>.
   * @return The matching variant or <code>null</code> if none matches.
   */
  @Nullable
  public static EDiagramVariant getFromIDOrNull (@Nullable final String sID)
  {
    return EnumHelper.getFromIDOrNull (EDiagramVariant.class, sID);
  }
}
