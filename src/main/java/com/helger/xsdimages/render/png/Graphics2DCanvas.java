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
package com.helger.xsdimages.render.png;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.xsdimages.render.IDiagramCanvas;

/**
 * {@link IDiagramCanvas} drawing on a Java2D {@link Graphics2D}, used for the PNG output. Scaling
 * and the margin are set up on the graphics by the caller.
 *
 * @author Philip Helger
 */
@NotThreadSafe
final class Graphics2DCanvas implements IDiagramCanvas
{
  private final Graphics2D m_aGraphics;

  /**
   * Constructor.
   *
   * @param aGraphics
   *        The graphics to draw on. May not be <code>null</code>.
   */
  Graphics2DCanvas (@NonNull final Graphics2D aGraphics)
  {
    ValueEnforcer.notNull (aGraphics, "Graphics");
    m_aGraphics = aGraphics;
  }

  public void fill (@NonNull final Shape aShape, @NonNull final Color aColor)
  {
    m_aGraphics.setColor (aColor);
    m_aGraphics.fill (aShape);
  }

  public void draw (@NonNull final Shape aShape, @NonNull final Color aColor, @NonNull final BasicStroke aStroke)
  {
    m_aGraphics.setColor (aColor);
    m_aGraphics.setStroke (aStroke);
    m_aGraphics.draw (aShape);
  }

  public void drawText (@NonNull final String sText,
                        @NonNull final Font aFont,
                        @NonNull final Color aColor,
                        final double dX,
                        final double dBaselineY)
  {
    m_aGraphics.setFont (aFont);
    m_aGraphics.setColor (aColor);
    m_aGraphics.drawString (sText, (float) dX, (float) dBaselineY);
  }
}
