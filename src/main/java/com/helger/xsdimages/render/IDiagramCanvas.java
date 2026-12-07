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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Shape;

import org.jspecify.annotations.NonNull;

/**
 * The drawing operations {@link DiagramRenderer} uses, independent of the output format. All
 * coordinates are unscaled diagram coordinates, relative to the top left corner of the drawing
 * area (inside the margin).
 *
 * @author Philip Helger
 */
public interface IDiagramCanvas
{
  /**
   * Fill a shape.
   *
   * @param aShape
   *        The shape. May not be <code>null</code>.
   * @param aColor
   *        The fill colour. May not be <code>null</code>.
   */
  void fill (@NonNull Shape aShape, @NonNull Color aColor);

  /**
   * Draw the outline of a shape.
   *
   * @param aShape
   *        The shape. May not be <code>null</code>.
   * @param aColor
   *        The line colour. May not be <code>null</code>.
   * @param aStroke
   *        The line width and dash pattern. May not be <code>null</code>.
   */
  void draw (@NonNull Shape aShape, @NonNull Color aColor, @NonNull BasicStroke aStroke);

  /**
   * Draw a single line of text.
   *
   * @param sText
   *        The text. May not be <code>null</code>.
   * @param aFont
   *        The font. May not be <code>null</code>.
   * @param aColor
   *        The text colour. May not be <code>null</code>.
   * @param dX
   *        Left end of the text.
   * @param dBaselineY
   *        Y coordinate of the baseline.
   */
  void drawText (@NonNull String sText, @NonNull Font aFont, @NonNull Color aColor, double dX, double dBaselineY);
}
