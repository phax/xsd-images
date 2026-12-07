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

import com.helger.annotation.concurrent.NotThreadSafe;

/**
 * The layout of one diagram node, written by {@link DiagramLayout} and read by
 * {@link DiagramRenderer}. The own block is the box plus the labels below it, the anchor is the
 * vertical centre of the box (where connectors attach), relative to the block or subtree top.
 *
 * @author Philip Helger
 */
@NotThreadSafe
final class NodeGeometry
{
  double m_dBoxWidth;
  double m_dBoxHeight;
  double m_dOwnWidth;
  double m_dOwnHeight;
  double m_dOwnAnchor;
  double m_dWidth;
  double m_dHeight;
  double m_dAnchor;
  double m_dOwnOffsetY;
  double m_dContentOffsetY;
  // Absolute positions
  double m_dX;
  double m_dY;
  double m_dOwnX;
  double m_dOwnY;
}
