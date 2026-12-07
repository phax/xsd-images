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

import com.helger.annotation.concurrent.Immutable;

/**
 * What a diagram shows.
 *
 * @param depth
 *        The number of element levels to expand: 1 expands the fragment element only, its
 *        children are shown collapsed. Must be &ge; 1.
 * @param showAttributes
 *        <code>true</code> to list the attributes of each expanded element, <code>false</code>
 *        to show a collapsed attributes box only.
 * @param showTypeInfo
 *        <code>true</code> to show type name, derivation, facets and enumerations below each
 *        element.
 * @author Philip Helger
 */
@Immutable
public record DiagramOptions (int depth, boolean showAttributes, boolean showTypeInfo)
{
  public DiagramOptions
  {
    if (depth < 1)
      throw new IllegalArgumentException ("Depth must be at least 1 but is " + depth);
  }
}
