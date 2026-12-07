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
package com.helger.xsdimages.render;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.base.id.IHasID;
import com.helger.base.lang.EnumHelper;

/**
 * The image formats a diagram can be written in. The ID is the file extension.
 *
 * @author Philip Helger
 */
public enum EImageFormat implements IHasID <String>
{
  /** Raster image, scaled by the scale factor. */
  PNG ("png"),
  /** Vector image, at its natural size. */
  SVG ("svg");

  private final String m_sID;

  EImageFormat (@NonNull @Nonempty final String sID)
  {
    m_sID = sID;
  }

  /** @return The ID of the format as used on the command line. Never <code>null</code>. */
  @NonNull
  @Nonempty
  public String getID ()
  {
    return m_sID;
  }

  /**
   * @return The file extension without the leading dot. Never <code>null</code>.
   */
  @NonNull
  @Nonempty
  public String getFileExtension ()
  {
    return m_sID;
  }

  /**
   * Find the format with the given ID.
   *
   * @param sID
   *        The ID to search. May be <code>null</code>.
   * @return The matching format or <code>null</code> if none matches.
   */
  @Nullable
  public static EImageFormat getFromIDOrNull (@Nullable final String sID)
  {
    return EnumHelper.getFromIDOrNull (EImageFormat.class, sID);
  }
}
