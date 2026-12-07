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

import java.io.IOException;

import org.jspecify.annotations.NonNull;

/**
 * Thrown if a diagram is too large: it has more nodes than the {@link DiagramBuilder} allows, or its
 * raster image would have more pixels than the PNG output allows.
 *
 * @author Philip Helger
 */
public class DiagramTooLargeException extends IOException
{
  /**
   * Constructor.
   *
   * @param sMessage
   *        The message. May not be <code>null</code>.
   */
  public DiagramTooLargeException (@NonNull final String sMessage)
  {
    super (sMessage);
  }
}
