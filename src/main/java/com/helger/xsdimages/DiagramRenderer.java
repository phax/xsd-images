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
package com.helger.xsdimages;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.Immutable;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.phoxtrot.xsd.EXsdCompositor;

/**
 * Draws a laid out {@link DiagramNode} tree into an image.
 *
 * @author Philip Helger
 */
@Immutable
public final class DiagramRenderer
{
  private static final Stroke STROKE_SOLID = new BasicStroke (1f);
  private static final Stroke STROKE_DASHED = new BasicStroke (1f,
                                                               BasicStroke.CAP_BUTT,
                                                               BasicStroke.JOIN_MITER,
                                                               10f,
                                                               new float [] { 3f, 2f },
                                                               0f);
  private static final Stroke STROKE_FRAME = new BasicStroke (1f,
                                                              BasicStroke.CAP_BUTT,
                                                              BasicStroke.JOIN_MITER,
                                                              10f,
                                                              new float [] { 6f, 4f },
                                                              0f);

  private final DiagramStyle m_aStyle;
  private final DiagramLayout m_aLayout;

  /**
   * Constructor.
   *
   * @param aStyle
   *        The style. May not be <code>null</code>.
   */
  public DiagramRenderer (@NonNull final DiagramStyle aStyle)
  {
    ValueEnforcer.notNull (aStyle, "Style");
    m_aStyle = aStyle;
    m_aLayout = new DiagramLayout (aStyle);
  }

  private static double _getConnectY (@NonNull final DiagramNode aNode)
  {
    return aNode.m_dOwnY + aNode.m_dOwnAnchor;
  }

  /**
   * @return The nodes a node's connectors lead to: the children, and for an element the content
   *         of its type frame.
   */
  @NonNull
  private static ICommonsList <DiagramNode> _getConnectTargets (@NonNull final DiagramNode aNode)
  {
    final ICommonsList <DiagramNode> ret = new CommonsArrayList <> ();
    for (final DiagramNode aChild : aNode.children ())
      if (aChild.getKind () == ENodeKind.TYPE_FRAME)
        ret.addAll (aChild.children ());
      else
        ret.add (aChild);
    return ret;
  }

  private static void _drawConnectors (@NonNull final Graphics2D g, @NonNull final DiagramNode aNode)
  {
    final ICommonsList <DiagramNode> aTargets = _getConnectTargets (aNode);
    if (aTargets.isEmpty ())
      return;
    final double dStartX = aNode.m_dOwnX + aNode.m_dBoxWidth;
    final double dY = _getConnectY (aNode);
    final double dSpineX = aNode.m_dOwnX + aNode.m_dOwnWidth + DiagramStyle.H_GAP / 2;
    g.setColor (DiagramStyle.COLOR_LINE);
    g.setStroke (STROKE_SOLID);
    g.draw (new Line2D.Double (dStartX, dY, dSpineX, dY));
    // Optional ones first, so that solid lines win where they overlap
    for (final boolean bOptionalPass : new boolean [] { true, false })
      for (final DiagramNode aTarget : aTargets)
      {
        final boolean bDashed = aTarget.isOptional () || aTarget.getKind () == ENodeKind.ATTRIBUTES;
        if (bDashed != bOptionalPass)
          continue;
        final double dTargetY = _getConnectY (aTarget);
        final Path2D aPath = new Path2D.Double ();
        aPath.moveTo (dSpineX, dY);
        aPath.lineTo (dSpineX, dTargetY);
        aPath.lineTo (aTarget.m_dOwnX, dTargetY);
        g.setStroke (bDashed ? STROKE_DASHED : STROKE_SOLID);
        g.draw (aPath);
      }
  }

  private static void _drawExpander (@NonNull final Graphics2D g,
                                     final double dRight,
                                     final double dCentreY,
                                     final boolean bExpanded)
  {
    final double dSize = DiagramStyle.EXPANDER_SIZE;
    final double dX = dRight - (DiagramStyle.EXPANDER_AREA + dSize) / 2;
    final double dY = dCentreY - dSize / 2;
    g.setStroke (STROKE_SOLID);
    g.setColor (DiagramStyle.COLOR_BOX);
    g.fill (new Rectangle2D.Double (dX, dY, dSize, dSize));
    g.setColor (DiagramStyle.COLOR_BORDER);
    g.draw (new Rectangle2D.Double (dX, dY, dSize, dSize));
    g.draw (new Line2D.Double (dX + 2, dCentreY, dX + dSize - 2, dCentreY));
    if (!bExpanded)
      g.draw (new Line2D.Double (dX + dSize / 2, dY + 2, dX + dSize / 2, dY + dSize - 2));
  }

  private void _drawText (@NonNull final Graphics2D g,
                          @NonNull final Font aFont,
                          @NonNull final Color aColor,
                          @NonNull final String sText,
                          final double dX,
                          final double dCentreY)
  {
    g.setFont (aFont);
    g.setColor (aColor);
    final double dAscent = aFont.getLineMetrics (sText, g.getFontRenderContext ()).getAscent ();
    final double dDescent = aFont.getLineMetrics (sText, g.getFontRenderContext ()).getDescent ();
    g.drawString (sText, (float) dX, (float) (dCentreY + (dAscent - dDescent) / 2));
  }

  private static void _drawBoxShape (@NonNull final Graphics2D g,
                                     @NonNull final Shape aShape,
                                     final boolean bOptional)
  {
    g.setColor (DiagramStyle.COLOR_BOX);
    g.fill (aShape);
    g.setColor (DiagramStyle.COLOR_BORDER);
    g.setStroke (bOptional ? STROKE_DASHED : STROKE_SOLID);
    g.draw (aShape);
  }

  @NonNull
  private static Shape _createShape (@NonNull final DiagramNode aNode, final double dX, final double dY)
  {
    if (aNode.getKind () == ENodeKind.COMPOSITOR)
    {
      // Octagon
      final double dW = aNode.m_dBoxWidth;
      final double dH = aNode.m_dBoxHeight;
      final double c = 5;
      final Path2D ret = new Path2D.Double ();
      ret.moveTo (dX + c, dY);
      ret.lineTo (dX + dW - c, dY);
      ret.lineTo (dX + dW, dY + c);
      ret.lineTo (dX + dW, dY + dH - c);
      ret.lineTo (dX + dW - c, dY + dH);
      ret.lineTo (dX + c, dY + dH);
      ret.lineTo (dX, dY + dH - c);
      ret.lineTo (dX, dY + c);
      ret.closePath ();
      return ret;
    }
    return new Rectangle2D.Double (dX, dY, aNode.m_dBoxWidth, aNode.m_dBoxHeight);
  }

  /** Draw the box with its shadow or repetition box behind it. */
  private static void _drawDecoratedBox (@NonNull final Graphics2D g, @NonNull final DiagramNode aNode)
  {
    final double dX = aNode.m_dOwnX;
    final double dY = aNode.m_dOwnY;
    if (aNode.isRepeating ())
      _drawBoxShape (g,
                     _createShape (aNode, dX + DiagramStyle.REPEAT_OFFSET, dY + DiagramStyle.REPEAT_OFFSET),
                     aNode.isOptional ());
    else
    {
      g.setColor (DiagramStyle.COLOR_SHADOW);
      g.fill (_createShape (aNode, dX + DiagramStyle.SHADOW_OFFSET, dY + DiagramStyle.SHADOW_OFFSET));
    }
    _drawBoxShape (g, _createShape (aNode, dX, dY), aNode.isOptional ());
  }

  private void _drawBelowLines (@NonNull final Graphics2D g, @NonNull final DiagramNode aNode)
  {
    final double dDecoration = aNode.isRepeating () ? DiagramStyle.REPEAT_OFFSET : DiagramStyle.SHADOW_OFFSET;
    double dLineY = aNode.m_dOwnY + aNode.m_dBoxHeight + dDecoration + DiagramStyle.BELOW_PADDING;
    final Font aSmall = m_aStyle.getSmallFont ();
    final String sOccurrence = aNode.getOccurrenceLabel ();
    if (sOccurrence != null)
    {
      final double dRight = aNode.m_dOwnX + aNode.m_dBoxWidth + dDecoration;
      _drawText (g,
                 aSmall,
                 DiagramStyle.COLOR_BORDER,
                 sOccurrence,
                 dRight - m_aStyle.getTextWidth (aSmall, sOccurrence),
                 dLineY + DiagramStyle.SMALL_LINE_HEIGHT / 2);
      dLineY += DiagramStyle.SMALL_LINE_HEIGHT;
    }
    for (final String sLine : DiagramLayout.getExtraLines (aNode))
    {
      _drawText (g, aSmall, DiagramStyle.COLOR_INFO, sLine, aNode.m_dOwnX, dLineY + DiagramStyle.SMALL_LINE_HEIGHT / 2);
      dLineY += DiagramStyle.SMALL_LINE_HEIGHT;
    }
  }

  private void _drawElementOrWildcard (@NonNull final Graphics2D g, @NonNull final DiagramNode aNode)
  {
    _drawDecoratedBox (g, aNode);
    final double dX = aNode.m_dOwnX;
    final double dY = aNode.m_dOwnY;
    final double dCentreY = dY + aNode.m_dBoxHeight / 2;
    g.setColor (DiagramStyle.COLOR_BORDER);
    g.setStroke (STROKE_SOLID);
    if (aNode.isSimpleContent ())
    {
      // Three short lines in the top left corner: the element has text content
      for (int i = 0; i < 3; i++)
        g.draw (new Line2D.Double (dX + 3, dY + 3.5 + i * 2, dX + 8, dY + 3.5 + i * 2));
    }
    if (aNode.isReference ())
    {
      // Small arrow in the bottom left corner: reference to a global element
      final double dBottom = dY + aNode.m_dBoxHeight - 3;
      g.draw (new Line2D.Double (dX + 3, dBottom, dX + 8, dBottom - 5));
      final Path2D aHead = new Path2D.Double ();
      aHead.moveTo (dX + 8, dBottom - 5);
      aHead.lineTo (dX + 4.5, dBottom - 4.5);
      aHead.lineTo (dX + 7.5, dBottom - 1.5);
      aHead.closePath ();
      g.fill (aHead);
    }
    final boolean bElement = aNode.getKind () == ENodeKind.ELEMENT;
    _drawText (g,
               bElement ? m_aStyle.getNameFont (aNode.isAbstract ()) : m_aStyle.getPlainFont (),
               DiagramStyle.COLOR_BORDER,
               aNode.getLabel (),
               dX + DiagramStyle.ICON_AREA + DiagramStyle.BOX_PADDING_X,
               dCentreY);
    if (aNode.isExpandable ())
      _drawExpander (g, dX + aNode.m_dBoxWidth, dCentreY, aNode.hasChildren ());
    _drawBelowLines (g, aNode);
  }

  private void _drawCompositor (@NonNull final Graphics2D g, @NonNull final DiagramNode aNode)
  {
    _drawDecoratedBox (g, aNode);
    final double dX = aNode.m_dOwnX;
    final double dW = aNode.m_dBoxWidth;
    final double dCentreX = dX + dW / 2;
    final double dCentreY = aNode.m_dOwnY + aNode.m_dBoxHeight / 2;
    g.setColor (DiagramStyle.COLOR_BORDER);
    g.setStroke (STROKE_SOLID);
    final EXsdCompositor eCompositor = aNode.getCompositor ();
    if (eCompositor == EXsdCompositor.CHOICE)
    {
      // A switch: one input, three outputs
      g.draw (new Line2D.Double (dX + 7, dCentreY, dCentreX - 6, dCentreY));
      g.draw (new Line2D.Double (dCentreX - 6, dCentreY, dCentreX + 3, dCentreY - 5));
      for (int i = -1; i <= 1; i++)
      {
        final double dOutY = dCentreY + i * 5;
        g.fill (new Ellipse2D.Double (dCentreX + 3 - 1.5, dOutY - 1.5, 3, 3));
        g.draw (new Line2D.Double (dCentreX + 3, dOutY, dX + dW - 7, dOutY));
      }
    }
    else
      if (eCompositor == EXsdCompositor.ALL)
      {
        // Three parallel lines with a dot each
        for (int i = -1; i <= 1; i++)
        {
          final double dLineY = dCentreY + i * 5;
          g.draw (new Line2D.Double (dX + 9, dLineY, dX + dW - 9, dLineY));
          g.fill (new Ellipse2D.Double (dCentreX - 2, dLineY - 2, 4, 4));
        }
        g.draw (new Line2D.Double (dX + 9, dCentreY - 6, dX + 9, dCentreY + 6));
        g.draw (new Line2D.Double (dX + dW - 9, dCentreY - 6, dX + dW - 9, dCentreY + 6));
      }
      else
      {
        // Sequence: a line with three dots
        g.draw (new Line2D.Double (dX + 6, dCentreY, dX + dW - 6, dCentreY));
        for (int i = -1; i <= 1; i++)
          g.fill (new Ellipse2D.Double (dCentreX + i * 7 - 2.25, dCentreY - 2.25, 4.5, 4.5));
      }
    _drawBelowLines (g, aNode);
  }

  private void _drawAttributes (@NonNull final Graphics2D g, @NonNull final DiagramNode aNode)
  {
    final double dX = aNode.m_dOwnX;
    final double dY = aNode.m_dOwnY;
    g.setColor (DiagramStyle.COLOR_SHADOW);
    g.fill (new Rectangle2D.Double (dX + DiagramStyle.SHADOW_OFFSET,
                                    dY + DiagramStyle.SHADOW_OFFSET,
                                    aNode.m_dBoxWidth,
                                    aNode.m_dBoxHeight));
    _drawBoxShape (g, new Rectangle2D.Double (dX, dY, aNode.m_dBoxWidth, aNode.m_dBoxHeight), false);
    final double dHeaderCentreY = dY + DiagramStyle.ATTR_HEADER_HEIGHT / 2;
    _drawText (g,
               m_aStyle.getItalicFont (),
               DiagramStyle.COLOR_BORDER,
               aNode.getLabel (),
               dX + DiagramStyle.BOX_PADDING_X,
               dHeaderCentreY);
    final boolean bListed = aNode.attributeRows ().isNotEmpty ();
    _drawExpander (g, dX + aNode.m_dBoxWidth, dHeaderCentreY, bListed);

    double dRowY = dY + DiagramStyle.ATTR_HEADER_HEIGHT;
    for (final DiagramNode.AttributeRow aRow : aNode.attributeRows ())
    {
      final double dRowX = dX + DiagramStyle.ATTR_INDENT;
      final double dRowWidth = m_aLayout.getAttributeRowWidth (aRow);
      _drawBoxShape (g, new Rectangle2D.Double (dRowX, dRowY, dRowWidth, DiagramStyle.ATTR_ROW_HEIGHT), !aRow.required ());
      final double dCentreY = dRowY + DiagramStyle.ATTR_ROW_HEIGHT / 2;
      double dTextX = dRowX + DiagramStyle.BOX_PADDING_X;
      final Font aNameFont = m_aStyle.getNameFont (false);
      _drawText (g, aNameFont, DiagramStyle.COLOR_BORDER, aRow.name (), dTextX, dCentreY);
      dTextX += m_aStyle.getTextWidth (aNameFont, aRow.name ());
      final Font aSmall = m_aStyle.getSmallFont ();
      if (aRow.typeName () != null)
      {
        dTextX += DiagramStyle.ATTR_TEXT_GAP;
        _drawText (g, aSmall, DiagramStyle.COLOR_INFO, aRow.typeName (), dTextX, dCentreY);
        dTextX += m_aStyle.getTextWidth (aSmall, aRow.typeName ());
      }
      if (aRow.valueConstraint () != null)
      {
        dTextX += DiagramStyle.ATTR_TEXT_GAP;
        _drawText (g, aSmall, DiagramStyle.COLOR_INFO, aRow.valueConstraint (), dTextX, dCentreY);
      }
      dRowY += DiagramStyle.ATTR_ROW_HEIGHT + DiagramStyle.ATTR_ROW_GAP;
    }
  }

  private void _drawFrame (@NonNull final Graphics2D g, @NonNull final DiagramNode aFrame)
  {
    if (aFrame.getLabel ().isEmpty ())
      return;
    g.setColor (DiagramStyle.COLOR_FRAME);
    g.setStroke (STROKE_FRAME);
    g.draw (new Rectangle2D.Double (aFrame.m_dX, aFrame.m_dY, aFrame.m_dWidth, aFrame.m_dHeight));
    final double dTextX = aFrame.m_dX + DiagramStyle.FRAME_PADDING / 2;
    double dLineY = aFrame.m_dY + DiagramStyle.FRAME_TITLE_HEIGHT / 2 + 2;
    _drawText (g, m_aStyle.getTitleFont (), DiagramStyle.COLOR_FRAME_TITLE, aFrame.getLabel (), dTextX, dLineY);
    dLineY += DiagramStyle.FRAME_TITLE_HEIGHT / 2 + DiagramStyle.SMALL_LINE_HEIGHT / 2;
    for (final String sLine : aFrame.infoLines ())
    {
      _drawText (g, m_aStyle.getSmallFont (), DiagramStyle.COLOR_FRAME_TITLE, sLine, dTextX, dLineY);
      dLineY += DiagramStyle.SMALL_LINE_HEIGHT;
    }
  }

  private void _drawRecursive (@NonNull final Graphics2D g, @NonNull final DiagramNode aNode)
  {
    switch (aNode.getKind ())
    {
      case TYPE_FRAME -> _drawFrame (g, aNode);
      case ELEMENT, WILDCARD ->
      {
        _drawConnectors (g, aNode);
        _drawElementOrWildcard (g, aNode);
      }
      case COMPOSITOR ->
      {
        _drawConnectors (g, aNode);
        _drawCompositor (g, aNode);
      }
      case ATTRIBUTES -> _drawAttributes (g, aNode);
    }
    for (final DiagramNode aChild : aNode.children ())
      _drawRecursive (g, aChild);
  }

  /**
   * Lay out and draw a diagram.
   *
   * @param aRoot
   *        The root node, as built by {@link DiagramBuilder}. May not be <code>null</code>.
   * @param fScale
   *        The scale factor, e.g. 2 for high resolution images. Must be &gt; 0.
   * @return The image. Never <code>null</code>.
   */
  @NonNull
  public BufferedImage render (@NonNull final DiagramNode aRoot, final float fScale)
  {
    ValueEnforcer.notNull (aRoot, "Root");
    ValueEnforcer.isTrue (fScale > 0, "Scale must be positive");
    m_aLayout.layout (aRoot);
    final double dWidth = DiagramLayout.getWidth (aRoot) + DiagramStyle.MARGIN * 2;
    final double dHeight = DiagramLayout.getHeight (aRoot) + DiagramStyle.MARGIN * 2;
    final BufferedImage ret = new BufferedImage ((int) Math.ceil (dWidth * fScale),
                                                 (int) Math.ceil (dHeight * fScale),
                                                 BufferedImage.TYPE_INT_RGB);
    final Graphics2D g = ret.createGraphics ();
    try
    {
      DiagramStyle.applyRenderingHints (g);
      g.setColor (m_aStyle.getBackground ());
      g.fillRect (0, 0, ret.getWidth (), ret.getHeight ());
      g.scale (fScale, fScale);
      g.translate (DiagramStyle.MARGIN, DiagramStyle.MARGIN);
      _drawRecursive (g, aRoot);
    }
    finally
    {
      g.dispose ();
    }
    return ret;
  }

  /**
   * Lay out and draw a diagram and write it as PNG file.
   *
   * @param aRoot
   *        The root node. May not be <code>null</code>.
   * @param fScale
   *        The scale factor. Must be &gt; 0.
   * @param aFile
   *        The PNG file to write. May not be <code>null</code>.
   * @throws IOException
   *         if writing fails
   */
  public void writePng (@NonNull final DiagramNode aRoot, final float fScale, @NonNull final File aFile) throws IOException
  {
    ValueEnforcer.notNull (aFile, "File");
    final BufferedImage aImage = render (aRoot, fScale);
    if (!ImageIO.write (aImage, "png", aFile))
      throw new IOException ("No PNG writer available");
  }
}
