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
package com.helger.xsdimages.render.svg;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Shape;
import java.awt.geom.PathIterator;
import java.math.BigDecimal;
import java.math.RoundingMode;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.string.StringHex;
import com.helger.xml.microdom.IMicroDocument;
import com.helger.xml.microdom.IMicroElement;
import com.helger.xml.microdom.MicroDocument;
import com.helger.xsdimages.render.DiagramStyle;
import com.helger.xsdimages.render.IDiagramCanvas;

/**
 * {@link IDiagramCanvas} that builds an SVG document. Shapes become <code>path</code> elements,
 * text becomes <code>text</code> elements. The viewer chooses the actual font, so every text gets
 * the width measured by Java2D as <code>textLength</code>: the text always fits the boxes laid out
 * for it.
 *
 * @author Philip Helger
 */
@NotThreadSafe
final class SvgCanvas implements IDiagramCanvas
{
  /** The SVG namespace URI. */
  static final String NS_SVG = "http://www.w3.org/2000/svg";
  /** The font family used for all texts: common sans serif fonts. */
  static final String FONT_FAMILY = "Arial, Helvetica, sans-serif";

  private final DiagramStyle m_aStyle;
  private final IMicroDocument m_aDoc = new MicroDocument ();
  private final IMicroElement m_aContent;

  /**
   * Constructor. Creates the SVG root with the background and a group translated by the margin.
   *
   * @param aStyle
   *        The style, used for the background and to measure texts. May not be <code>null</code>.
   * @param dWidth
   *        Image width, including the margin.
   * @param dHeight
   *        Image height, including the margin.
   * @param dMargin
   *        The margin around the drawing area.
   */
  SvgCanvas (@NonNull final DiagramStyle aStyle, final double dWidth, final double dHeight, final double dMargin)
  {
    ValueEnforcer.notNull (aStyle, "Style");
    m_aStyle = aStyle;
    final String sWidth = getNumber (dWidth);
    final String sHeight = getNumber (dHeight);
    final IMicroElement eSvg = m_aDoc.addElementNS (NS_SVG, "svg");
    eSvg.setAttribute ("version", "1.1");
    eSvg.setAttribute ("width", sWidth);
    eSvg.setAttribute ("height", sHeight);
    eSvg.setAttribute ("viewBox", "0 0 " + sWidth + " " + sHeight);
    eSvg.addElementNS (NS_SVG, "rect")
        .setAttribute ("width", sWidth)
        .setAttribute ("height", sHeight)
        .setAttribute ("fill", getColor (aStyle.getBackground ()));
    m_aContent = eSvg.addElementNS (NS_SVG, "g");
    m_aContent.setAttribute ("transform", "translate(" + getNumber (dMargin) + "," + getNumber (dMargin) + ")");
  }

  /**
   * @param d
   *        The number to format.
   * @return The number rounded to 2 fraction digits, without trailing zeros. Never
   *         <code>null</code>.
   */
  @NonNull
  static String getNumber (final double d)
  {
    final BigDecimal aBD = BigDecimal.valueOf (d).setScale (2, RoundingMode.HALF_UP);
    if (aBD.signum () == 0)
      return "0";
    return aBD.stripTrailingZeros ().toPlainString ();
  }

  /**
   * @param aColor
   *        The colour to format. May not be <code>null</code>.
   * @return The colour as <code>#rrggbb</code>. Never <code>null</code>.
   */
  @NonNull
  static String getColor (@NonNull final Color aColor)
  {
    return "#" + StringHex.getHexStringLeadingZero (aColor.getRGB () & 0xFFFFFF, 6);
  }

  /**
   * @param aShape
   *        The shape to convert. May not be <code>null</code>.
   * @return The shape outline as SVG path data. Never <code>null</code>.
   */
  @NonNull
  static String getPathData (@NonNull final Shape aShape)
  {
    final StringBuilder aSB = new StringBuilder ();
    final double [] aCoords = new double [6];
    for (final PathIterator aIter = aShape.getPathIterator (null); !aIter.isDone (); aIter.next ())
    {
      final int nPoints;
      final char cCommand;
      switch (aIter.currentSegment (aCoords))
      {
        case PathIterator.SEG_MOVETO -> {
          cCommand = 'M';
          nPoints = 1;
        }
        case PathIterator.SEG_LINETO -> {
          cCommand = 'L';
          nPoints = 1;
        }
        case PathIterator.SEG_QUADTO -> {
          cCommand = 'Q';
          nPoints = 2;
        }
        case PathIterator.SEG_CUBICTO -> {
          cCommand = 'C';
          nPoints = 3;
        }
        default -> {
          cCommand = 'Z';
          nPoints = 0;
        }
      }
      if (aSB.length () > 0)
        aSB.append (' ');
      aSB.append (cCommand);
      for (int i = 0; i < nPoints * 2; i++)
      {
        if (i > 0)
          aSB.append (' ');
        aSB.append (getNumber (aCoords[i]));
      }
    }
    return aSB.toString ();
  }

  public void fill (@NonNull final Shape aShape, @NonNull final Color aColor)
  {
    m_aContent.addElementNS (NS_SVG, "path")
              .setAttribute ("d", getPathData (aShape))
              .setAttribute ("fill", getColor (aColor));
  }

  public void draw (@NonNull final Shape aShape, @NonNull final Color aColor, @NonNull final BasicStroke aStroke)
  {
    final IMicroElement ePath = m_aContent.addElementNS (NS_SVG, "path");
    ePath.setAttribute ("d", getPathData (aShape));
    ePath.setAttribute ("fill", "none");
    ePath.setAttribute ("stroke", getColor (aColor));
    if (aStroke.getLineWidth () != 1f)
      ePath.setAttribute ("stroke-width", getNumber (aStroke.getLineWidth ()));
    switch (aStroke.getEndCap ())
    {
      case BasicStroke.CAP_ROUND -> ePath.setAttribute ("stroke-linecap", "round");
      case BasicStroke.CAP_SQUARE -> ePath.setAttribute ("stroke-linecap", "square");
      default -> {
        // "butt" is the SVG default
      }
    }
    switch (aStroke.getLineJoin ())
    {
      case BasicStroke.JOIN_ROUND -> ePath.setAttribute ("stroke-linejoin", "round");
      case BasicStroke.JOIN_BEVEL -> ePath.setAttribute ("stroke-linejoin", "bevel");
      default -> {
        // "miter" is the SVG default
      }
    }
    final float [] aDash = aStroke.getDashArray ();
    if (aDash != null && aDash.length > 0)
    {
      final StringBuilder aSB = new StringBuilder ();
      for (final float fDash : aDash)
      {
        if (aSB.length () > 0)
          aSB.append (' ');
        aSB.append (getNumber (fDash));
      }
      ePath.setAttribute ("stroke-dasharray", aSB.toString ());
      if (aStroke.getDashPhase () != 0f)
        ePath.setAttribute ("stroke-dashoffset", getNumber (aStroke.getDashPhase ()));
    }
  }

  public void drawText (@NonNull final String sText,
                        @NonNull final Font aFont,
                        @NonNull final Color aColor,
                        final double dX,
                        final double dBaselineY)
  {
    final IMicroElement eText = m_aContent.addElementNS (NS_SVG, "text");
    eText.setAttribute ("x", getNumber (dX));
    eText.setAttribute ("y", getNumber (dBaselineY));
    eText.setAttribute ("font-family", FONT_FAMILY);
    eText.setAttribute ("font-size", getNumber (aFont.getSize2D ()));
    if (aFont.isBold ())
      eText.setAttribute ("font-weight", "bold");
    if (aFont.isItalic ())
      eText.setAttribute ("font-style", "italic");
    eText.setAttribute ("fill", getColor (aColor));
    eText.setAttribute ("textLength", getNumber (m_aStyle.getTextWidth (aFont, sText)));
    eText.setAttribute ("lengthAdjust", "spacingAndGlyphs");
    eText.addText (sText);
  }

  /**
   * @return The SVG document. Never <code>null</code>.
   */
  @NonNull
  IMicroDocument getDocument ()
  {
    return m_aDoc;
  }
}
