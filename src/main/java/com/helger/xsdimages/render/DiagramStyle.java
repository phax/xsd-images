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

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.image.BufferedImage;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.Immutable;
import com.helger.base.enforce.ValueEnforcer;

/**
 * Sizes, fonts and colours shared by {@link DiagramLayout} and {@link DiagramRenderer}. All sizes
 * are in unscaled pixels; the renderer scales the whole drawing.
 *
 * @author Philip Helger
 */
@Immutable
public final class DiagramStyle
{
  /** The default background colour: light blue. */
  public static final Color DEFAULT_BACKGROUND = new Color (0xE6F0FA);

  static final double MARGIN = 16;
  static final double BOX_HEIGHT = 22;
  static final double BOX_PADDING_X = 6;
  static final double ICON_AREA = 10;
  static final double EXPANDER_SIZE = 9;
  static final double EXPANDER_AREA = 14;
  static final double SHADOW_OFFSET = 2;
  static final double REPEAT_OFFSET = 4;
  static final double SMALL_LINE_HEIGHT = 12;
  static final double BELOW_PADDING = 2;
  static final double H_GAP = 30;
  static final double V_GAP = 8;
  static final double COMPOSITOR_WIDTH = 42;
  static final double COMPOSITOR_HEIGHT = 20;
  static final double FRAME_PADDING = 10;
  static final double FRAME_TITLE_HEIGHT = 16;
  static final double ATTR_HEADER_HEIGHT = 20;
  static final double ATTR_ROW_HEIGHT = 18;
  static final double ATTR_ROW_GAP = 4;
  static final double ATTR_INDENT = 8;
  static final double ATTR_TEXT_GAP = 8;

  static final Color COLOR_BOX = Color.WHITE;
  static final Color COLOR_BORDER = Color.BLACK;
  static final Color COLOR_LINE = Color.BLACK;
  static final Color COLOR_SHADOW = new Color (0xA9B8C8);
  static final Color COLOR_FRAME = new Color (0x7F93A8);
  static final Color COLOR_FRAME_TITLE = new Color (0x5D7086);
  static final Color COLOR_INFO = new Color (0x4A5560);

  private static final String FONT_FAMILY = Font.SANS_SERIF;

  private final Font m_aNameFont = new Font (FONT_FAMILY, Font.BOLD, 12);
  private final Font m_aAbstractNameFont = new Font (FONT_FAMILY, Font.BOLD | Font.ITALIC, 12);
  private final Font m_aPlainFont = new Font (FONT_FAMILY, Font.PLAIN, 12);
  private final Font m_aItalicFont = new Font (FONT_FAMILY, Font.ITALIC, 12);
  private final Font m_aSmallFont = new Font (FONT_FAMILY, Font.PLAIN, 10);
  private final Font m_aTitleFont = new Font (FONT_FAMILY, Font.BOLD, 11);
  private final FontRenderContext m_aFRC;
  private final Color m_aBackground;

  /**
   * Constructor.
   *
   * @param aBackground
   *        The background colour of the images. May not be <code>null</code>.
   */
  public DiagramStyle (@NonNull final Color aBackground)
  {
    ValueEnforcer.notNull (aBackground, "Background");
    m_aBackground = aBackground;
    final BufferedImage aImg = new BufferedImage (1, 1, BufferedImage.TYPE_INT_RGB);
    final Graphics2D g = aImg.createGraphics ();
    try
    {
      applyRenderingHints (g);
      m_aFRC = g.getFontRenderContext ();
    }
    finally
    {
      g.dispose ();
    }
  }

  /**
   * Set the rendering hints all measuring and drawing uses, so that measured text widths match the
   * drawn ones.
   *
   * @param g
   *        The graphics to modify. May not be <code>null</code>.
   */
  public static void applyRenderingHints (@NonNull final Graphics2D g)
  {
    g.setRenderingHint (RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint (RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g.setRenderingHint (RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    g.setRenderingHint (RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    g.setRenderingHint (RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
  }

  /** @return The background colour of the image. Never <code>null</code>. */
  @NonNull
  public Color getBackground ()
  {
    return m_aBackground;
  }

  /**
   * Get the font of element names.
   *
   * @param bAbstract
   *        <code>true</code> for an abstract element, which is drawn in italics.
   * @return The font. Never <code>null</code>.
   */
  @NonNull
  Font getNameFont (final boolean bAbstract)
  {
    return bAbstract ? m_aAbstractNameFont : m_aNameFont;
  }

  /** @return The plain text font. Never <code>null</code>. */
  @NonNull
  Font getPlainFont ()
  {
    return m_aPlainFont;
  }

  /** @return The italic text font. Never <code>null</code>. */
  @NonNull
  Font getItalicFont ()
  {
    return m_aItalicFont;
  }

  /** @return The small font of occurrence labels, info lines and attribute details. Never <code>null</code>. */
  @NonNull
  Font getSmallFont ()
  {
    return m_aSmallFont;
  }

  /** @return The font of frame titles. Never <code>null</code>. */
  @NonNull
  Font getTitleFont ()
  {
    return m_aTitleFont;
  }

  /**
   * @param aFont
   *        The font. May not be <code>null</code>.
   * @param sText
   *        The text. May not be <code>null</code>.
   * @return The width of the text in the font, as laid out.
   */
  public double getTextWidth (@NonNull final Font aFont, @NonNull final String sText)
  {
    return aFont.getStringBounds (sText, m_aFRC).getWidth ();
  }

  /**
   * @param aFont
   *        The font. May not be <code>null</code>.
   * @param sText
   *        The text. May not be <code>null</code>.
   * @return The distance from the vertical centre of a line of text to its baseline.
   */
  double getBaselineOffset (@NonNull final Font aFont, @NonNull final String sText)
  {
    final LineMetrics aMetrics = aFont.getLineMetrics (sText, m_aFRC);
    return (aMetrics.getAscent () - aMetrics.getDescent ()) / 2;
  }
}
