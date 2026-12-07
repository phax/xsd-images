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

import java.util.IdentityHashMap;
import java.util.Map;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.xsdimages.diagram.DiagramNode;

/**
 * The result of {@link DiagramLayout}: the position and size of every node of one diagram, and the
 * size of the image including the margin. The nodes are identified by identity.
 *
 * @author Philip Helger
 */
@NotThreadSafe
public final class DiagramGeometry
{
  private final DiagramNode m_aRoot;
  private final Map <DiagramNode, NodeGeometry> m_aMap = new IdentityHashMap <> ();

  DiagramGeometry (@NonNull final DiagramNode aRoot)
  {
    ValueEnforcer.notNull (aRoot, "Root");
    m_aRoot = aRoot;
  }

  /**
   * @param aNode
   *        A node of this diagram. May not be <code>null</code>.
   * @return The geometry of the node, created empty on first access. Never <code>null</code>.
   */
  @NonNull
  NodeGeometry get (@NonNull final DiagramNode aNode)
  {
    return m_aMap.computeIfAbsent (aNode, x -> new NodeGeometry ());
  }

  /**
   * @return The root node of the diagram. Never <code>null</code>.
   */
  @NonNull
  public DiagramNode getRoot ()
  {
    return m_aRoot;
  }

  /**
   * @return The margin around the diagram, in unscaled pixels.
   */
  public double getMargin ()
  {
    return DiagramStyle.MARGIN;
  }

  /**
   * @return The width of the image including the margin, in unscaled pixels.
   */
  public double getImageWidth ()
  {
    return get (m_aRoot).m_dWidth + DiagramStyle.MARGIN * 2;
  }

  /**
   * @return The height of the image including the margin, in unscaled pixels.
   */
  public double getImageHeight ()
  {
    return get (m_aRoot).m_dHeight + DiagramStyle.MARGIN * 2;
  }
}
