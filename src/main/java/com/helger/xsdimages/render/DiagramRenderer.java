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
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.Immutable;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.phoxtrot.xsd.EXsdCompositor;
import com.helger.xsdimages.diagram.DiagramBuilder;
import com.helger.xsdimages.diagram.DiagramNode;
import com.helger.xsdimages.diagram.ENodeKind;

/**
 * Lays out a {@link DiagramNode} tree and draws it on an {@link IDiagramCanvas}. The image formats
 * provide the canvas (sub packages <code>png</code> and <code>svg</code>), so all formats show the
 * same diagram.
 *
 * @author Philip Helger
 */
@Immutable
public final class DiagramRenderer
{
  private static final BasicStroke STROKE_SOLID = new BasicStroke (1f);
  private static final BasicStroke STROKE_DASHED = new BasicStroke (1f,
                                                               BasicStroke.CAP_BUTT,
                                                               BasicStroke.JOIN_MITER,
                                                               10f,
                                                               new float [] { 3f, 2f },
                                                               0f);
  private static final BasicStroke STROKE_FRAME = new BasicStroke (1f,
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

  /** Draw a solid line in the border colour, as used for the symbols. */
  private static void _drawLine (@NonNull final IDiagramCanvas c, @NonNull final Line2D aLine)
  {
    c.draw (aLine, DiagramStyle.COLOR_BORDER, STROKE_SOLID);
  }

  private static double _getConnectY (@NonNull final NodeGeometry aNodeGeo)
  {
    return aNodeGeo.m_dOwnY + aNodeGeo.m_dOwnAnchor;
  }

  /**
   * @return The nodes a node's connectors lead to: the children, and for an element the content
   *         of its type frame.
   */
  @NonNull
  private static ICommonsList <DiagramNode> _getConnectTargets (@NonNull final DiagramNode aNode)
  {
    final ICommonsList <DiagramNode> ret = new CommonsArrayList <> ();
    for (final DiagramNode aChild : aNode.getAllChildren ())
      if (aChild.getKind () == ENodeKind.TYPE_FRAME)
        ret.addAll (aChild.getAllChildren ());
      else
        ret.add (aChild);
    return ret;
  }

  private static void _drawConnectors (@NonNull final IDiagramCanvas c,
                                       @NonNull final DiagramGeometry aGeo,
                                       @NonNull final DiagramNode aNode)
  {
    final NodeGeometry aNodeGeo = aGeo.get (aNode);
    final ICommonsList <DiagramNode> aTargets = _getConnectTargets (aNode);
    if (aTargets.isEmpty ())
      return;
    final double dStartX = aNodeGeo.m_dOwnX + aNodeGeo.m_dBoxWidth;
    final double dY = _getConnectY (aNodeGeo);
    final double dSpineX = aNodeGeo.m_dOwnX + aNodeGeo.m_dOwnWidth + DiagramStyle.H_GAP / 2;
    c.draw (new Line2D.Double (dStartX, dY, dSpineX, dY), DiagramStyle.COLOR_LINE, STROKE_SOLID);
    // Optional ones first, so that solid lines win where they overlap
    for (final boolean bOptionalPass : new boolean [] { true, false })
      for (final DiagramNode aTarget : aTargets)
      {
        final boolean bDashed = aTarget.isOptional () || aTarget.getKind () == ENodeKind.ATTRIBUTES;
        if (bDashed != bOptionalPass)
          continue;
        final NodeGeometry aTargetGeo = aGeo.get (aTarget);
        final double dTargetY = _getConnectY (aTargetGeo);
        final Path2D aPath = new Path2D.Double ();
        aPath.moveTo (dSpineX, dY);
        aPath.lineTo (dSpineX, dTargetY);
        aPath.lineTo (aTargetGeo.m_dOwnX, dTargetY);
        c.draw (aPath, DiagramStyle.COLOR_LINE, bDashed ? STROKE_DASHED : STROKE_SOLID);
      }
  }

  private static void _drawExpander (@NonNull final IDiagramCanvas c,
                                     final double dRight,
                                     final double dCentreY,
                                     final boolean bExpanded)
  {
    final double dSize = DiagramStyle.EXPANDER_SIZE;
    final double dX = dRight - (DiagramStyle.EXPANDER_AREA + dSize) / 2;
    final double dY = dCentreY - dSize / 2;
    final Rectangle2D aBox = new Rectangle2D.Double (dX, dY, dSize, dSize);
    c.fill (aBox, DiagramStyle.COLOR_BOX);
    c.draw (aBox, DiagramStyle.COLOR_BORDER, STROKE_SOLID);
    _drawLine (c, new Line2D.Double (dX + 2, dCentreY, dX + dSize - 2, dCentreY));
    if (!bExpanded)
      _drawLine (c, new Line2D.Double (dX + dSize / 2, dY + 2, dX + dSize / 2, dY + dSize - 2));
  }

  private void _drawText (@NonNull final IDiagramCanvas c,
                          @NonNull final Font aFont,
                          @NonNull final Color aColor,
                          @NonNull final String sText,
                          final double dX,
                          final double dCentreY)
  {
    c.drawText (sText, aFont, aColor, dX, dCentreY + m_aStyle.getBaselineOffset (aFont, sText));
  }

  private static void _drawBoxShape (@NonNull final IDiagramCanvas c,
                                     @NonNull final Shape aShape,
                                     final boolean bOptional)
  {
    c.fill (aShape, DiagramStyle.COLOR_BOX);
    c.draw (aShape, DiagramStyle.COLOR_BORDER, bOptional ? STROKE_DASHED : STROKE_SOLID);
  }

  @NonNull
  private static Shape _createShape (@NonNull final DiagramNode aNode,
                                     @NonNull final NodeGeometry aNodeGeo,
                                     final double dX,
                                     final double dY)
  {
    if (aNode.getKind () == ENodeKind.COMPOSITOR)
    {
      // Octagon
      final double dW = aNodeGeo.m_dBoxWidth;
      final double dH = aNodeGeo.m_dBoxHeight;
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
    return new Rectangle2D.Double (dX, dY, aNodeGeo.m_dBoxWidth, aNodeGeo.m_dBoxHeight);
  }

  /** Draw the box with its shadow or repetition box behind it. */
  private static void _drawDecoratedBox (@NonNull final IDiagramCanvas c,
                                         @NonNull final DiagramNode aNode,
                                         @NonNull final NodeGeometry aNodeGeo)
  {
    final double dX = aNodeGeo.m_dOwnX;
    final double dY = aNodeGeo.m_dOwnY;
    if (aNode.isRepeating ())
      _drawBoxShape (c,
                     _createShape (aNode, aNodeGeo, dX + DiagramStyle.REPEAT_OFFSET, dY + DiagramStyle.REPEAT_OFFSET),
                     aNode.isOptional ());
    else
    {
      c.fill (_createShape (aNode, aNodeGeo, dX + DiagramStyle.SHADOW_OFFSET, dY + DiagramStyle.SHADOW_OFFSET),
              DiagramStyle.COLOR_SHADOW);
    }
    _drawBoxShape (c, _createShape (aNode, aNodeGeo, dX, dY), aNode.isOptional ());
  }

  private void _drawBelowLines (@NonNull final IDiagramCanvas c,
                                @NonNull final DiagramNode aNode,
                                @NonNull final NodeGeometry aNodeGeo)
  {
    final double dDecoration = aNode.isRepeating () ? DiagramStyle.REPEAT_OFFSET : DiagramStyle.SHADOW_OFFSET;
    double dLineY = aNodeGeo.m_dOwnY + aNodeGeo.m_dBoxHeight + dDecoration + DiagramStyle.BELOW_PADDING;
    final Font aSmall = m_aStyle.getSmallFont ();
    final String sOccurrence = aNode.getOccurrenceLabel ();
    if (sOccurrence != null)
    {
      final double dRight = aNodeGeo.m_dOwnX + aNodeGeo.m_dBoxWidth + dDecoration;
      _drawText (c,
                 aSmall,
                 DiagramStyle.COLOR_BORDER,
                 sOccurrence,
                 dRight - m_aStyle.getTextWidth (aSmall, sOccurrence),
                 dLineY + DiagramStyle.SMALL_LINE_HEIGHT / 2);
      dLineY += DiagramStyle.SMALL_LINE_HEIGHT;
    }
    for (final String sLine : DiagramLayout.getExtraLines (aNode))
    {
      _drawText (c, aSmall, DiagramStyle.COLOR_INFO, sLine, aNodeGeo.m_dOwnX, dLineY + DiagramStyle.SMALL_LINE_HEIGHT / 2);
      dLineY += DiagramStyle.SMALL_LINE_HEIGHT;
    }
  }

  private void _drawElementOrWildcard (@NonNull final IDiagramCanvas c,
                                       @NonNull final DiagramNode aNode,
                                       @NonNull final NodeGeometry aNodeGeo)
  {
    _drawDecoratedBox (c, aNode, aNodeGeo);
    final double dX = aNodeGeo.m_dOwnX;
    final double dY = aNodeGeo.m_dOwnY;
    final double dCentreY = dY + aNodeGeo.m_dBoxHeight / 2;
    if (aNode.isSimpleContent ())
    {
      // Three short lines in the top left corner: the element has text content
      for (int i = 0; i < 3; i++)
        _drawLine (c, new Line2D.Double (dX + 3, dY + 3.5 + i * 2, dX + 8, dY + 3.5 + i * 2));
    }
    if (aNode.isReference ())
    {
      // Small arrow in the bottom left corner: reference to a global element
      final double dBottom = dY + aNodeGeo.m_dBoxHeight - 3;
      _drawLine (c, new Line2D.Double (dX + 3, dBottom, dX + 8, dBottom - 5));
      final Path2D aHead = new Path2D.Double ();
      aHead.moveTo (dX + 8, dBottom - 5);
      aHead.lineTo (dX + 4.5, dBottom - 4.5);
      aHead.lineTo (dX + 7.5, dBottom - 1.5);
      aHead.closePath ();
      c.fill (aHead, DiagramStyle.COLOR_BORDER);
    }
    final boolean bElement = aNode.getKind () == ENodeKind.ELEMENT;
    _drawText (c,
               bElement ? m_aStyle.getNameFont (aNode.isAbstract ()) : m_aStyle.getPlainFont (),
               DiagramStyle.COLOR_BORDER,
               aNode.getLabel (),
               dX + DiagramStyle.ICON_AREA + DiagramStyle.BOX_PADDING_X,
               dCentreY);
    if (aNode.isExpandable ())
      _drawExpander (c, dX + aNodeGeo.m_dBoxWidth, dCentreY, aNode.hasChildren ());
    _drawBelowLines (c, aNode, aNodeGeo);
  }

  private void _drawCompositor (@NonNull final IDiagramCanvas c,
                                @NonNull final DiagramNode aNode,
                                @NonNull final NodeGeometry aNodeGeo)
  {
    _drawDecoratedBox (c, aNode, aNodeGeo);
    final double dX = aNodeGeo.m_dOwnX;
    final double dW = aNodeGeo.m_dBoxWidth;
    final double dCentreX = dX + dW / 2;
    final double dCentreY = aNodeGeo.m_dOwnY + aNodeGeo.m_dBoxHeight / 2;
    final EXsdCompositor eCompositor = aNode.getCompositor ();
    if (eCompositor == EXsdCompositor.CHOICE)
    {
      // A switch: one input, three outputs
      _drawLine (c, new Line2D.Double (dX + 7, dCentreY, dCentreX - 6, dCentreY));
      _drawLine (c, new Line2D.Double (dCentreX - 6, dCentreY, dCentreX + 3, dCentreY - 5));
      for (int i = -1; i <= 1; i++)
      {
        final double dOutY = dCentreY + i * 5;
        c.fill (new Ellipse2D.Double (dCentreX + 3 - 1.5, dOutY - 1.5, 3, 3), DiagramStyle.COLOR_BORDER);
        _drawLine (c, new Line2D.Double (dCentreX + 3, dOutY, dX + dW - 7, dOutY));
      }
    }
    else
      if (eCompositor == EXsdCompositor.ALL)
      {
        // Three parallel lines with a dot each
        for (int i = -1; i <= 1; i++)
        {
          final double dLineY = dCentreY + i * 5;
          _drawLine (c, new Line2D.Double (dX + 9, dLineY, dX + dW - 9, dLineY));
          c.fill (new Ellipse2D.Double (dCentreX - 2, dLineY - 2, 4, 4), DiagramStyle.COLOR_BORDER);
        }
        _drawLine (c, new Line2D.Double (dX + 9, dCentreY - 6, dX + 9, dCentreY + 6));
        _drawLine (c, new Line2D.Double (dX + dW - 9, dCentreY - 6, dX + dW - 9, dCentreY + 6));
      }
      else
      {
        // Sequence: a line with three dots
        _drawLine (c, new Line2D.Double (dX + 6, dCentreY, dX + dW - 6, dCentreY));
        for (int i = -1; i <= 1; i++)
          c.fill (new Ellipse2D.Double (dCentreX + i * 7 - 2.25, dCentreY - 2.25, 4.5, 4.5), DiagramStyle.COLOR_BORDER);
      }
    _drawBelowLines (c, aNode, aNodeGeo);
  }

  private void _drawAttributes (@NonNull final IDiagramCanvas c,
                                @NonNull final DiagramNode aNode,
                                @NonNull final NodeGeometry aNodeGeo)
  {
    final double dX = aNodeGeo.m_dOwnX;
    final double dY = aNodeGeo.m_dOwnY;
    c.fill (new Rectangle2D.Double (dX + DiagramStyle.SHADOW_OFFSET,
                                    dY + DiagramStyle.SHADOW_OFFSET,
                                    aNodeGeo.m_dBoxWidth,
                                    aNodeGeo.m_dBoxHeight),
            DiagramStyle.COLOR_SHADOW);
    _drawBoxShape (c, new Rectangle2D.Double (dX, dY, aNodeGeo.m_dBoxWidth, aNodeGeo.m_dBoxHeight), false);
    final double dHeaderCentreY = dY + DiagramStyle.ATTR_HEADER_HEIGHT / 2;
    _drawText (c,
               m_aStyle.getItalicFont (),
               DiagramStyle.COLOR_BORDER,
               aNode.getLabel (),
               dX + DiagramStyle.BOX_PADDING_X,
               dHeaderCentreY);
    _drawExpander (c, dX + aNodeGeo.m_dBoxWidth, dHeaderCentreY, aNode.hasAttributeRows ());

    double dRowY = dY + DiagramStyle.ATTR_HEADER_HEIGHT;
    for (final DiagramNode.AttributeRow aRow : aNode.getAllAttributeRows ())
    {
      final double dRowX = dX + DiagramStyle.ATTR_INDENT;
      final double dRowWidth = m_aLayout.getAttributeRowWidth (aRow);
      _drawBoxShape (c, new Rectangle2D.Double (dRowX, dRowY, dRowWidth, DiagramStyle.ATTR_ROW_HEIGHT), !aRow.required ());
      final double dCentreY = dRowY + DiagramStyle.ATTR_ROW_HEIGHT / 2;
      double dTextX = dRowX + DiagramStyle.BOX_PADDING_X;
      final Font aNameFont = m_aStyle.getNameFont (false);
      _drawText (c, aNameFont, DiagramStyle.COLOR_BORDER, aRow.name (), dTextX, dCentreY);
      dTextX += m_aStyle.getTextWidth (aNameFont, aRow.name ());
      final Font aSmall = m_aStyle.getSmallFont ();
      if (aRow.typeName () != null)
      {
        dTextX += DiagramStyle.ATTR_TEXT_GAP;
        _drawText (c, aSmall, DiagramStyle.COLOR_INFO, aRow.typeName (), dTextX, dCentreY);
        dTextX += m_aStyle.getTextWidth (aSmall, aRow.typeName ());
      }
      if (aRow.valueConstraint () != null)
      {
        dTextX += DiagramStyle.ATTR_TEXT_GAP;
        _drawText (c, aSmall, DiagramStyle.COLOR_INFO, aRow.valueConstraint (), dTextX, dCentreY);
      }
      dRowY += DiagramStyle.ATTR_ROW_HEIGHT + DiagramStyle.ATTR_ROW_GAP;
    }
  }

  private void _drawFrame (@NonNull final IDiagramCanvas c,
                           @NonNull final DiagramNode aFrame,
                           @NonNull final NodeGeometry aFrameGeo)
  {
    if (aFrame.getLabel ().isEmpty ())
      return;
    c.draw (new Rectangle2D.Double (aFrameGeo.m_dX, aFrameGeo.m_dY, aFrameGeo.m_dWidth, aFrameGeo.m_dHeight),
            DiagramStyle.COLOR_FRAME,
            STROKE_FRAME);
    final double dTextX = aFrameGeo.m_dX + DiagramStyle.FRAME_PADDING / 2;
    double dLineY = aFrameGeo.m_dY + DiagramStyle.FRAME_TITLE_HEIGHT / 2 + 2;
    _drawText (c, m_aStyle.getTitleFont (), DiagramStyle.COLOR_FRAME_TITLE, aFrame.getLabel (), dTextX, dLineY);
    dLineY += DiagramStyle.FRAME_TITLE_HEIGHT / 2 + DiagramStyle.SMALL_LINE_HEIGHT / 2;
    for (final String sLine : aFrame.getAllInfoLines ())
    {
      _drawText (c, m_aStyle.getSmallFont (), DiagramStyle.COLOR_FRAME_TITLE, sLine, dTextX, dLineY);
      dLineY += DiagramStyle.SMALL_LINE_HEIGHT;
    }
  }

  private void _drawRecursive (@NonNull final IDiagramCanvas c,
                               @NonNull final DiagramGeometry aGeo,
                               @NonNull final DiagramNode aNode)
  {
    final NodeGeometry aNodeGeo = aGeo.get (aNode);
    switch (aNode.getKind ())
    {
      case TYPE_FRAME -> _drawFrame (c, aNode, aNodeGeo);
      case ELEMENT, WILDCARD ->
      {
        _drawConnectors (c, aGeo, aNode);
        _drawElementOrWildcard (c, aNode, aNodeGeo);
      }
      case COMPOSITOR ->
      {
        _drawConnectors (c, aGeo, aNode);
        _drawCompositor (c, aNode, aNodeGeo);
      }
      case ATTRIBUTES -> _drawAttributes (c, aNode, aNodeGeo);
    }
    for (final DiagramNode aChild : aNode.getAllChildren ())
      _drawRecursive (c, aGeo, aChild);
  }

  /**
   * @return The style used. Never <code>null</code>.
   */
  @NonNull
  public DiagramStyle getStyle ()
  {
    return m_aStyle;
  }

  /**
   * Measure and position a diagram.
   *
   * @param aRoot
   *        The root node, as built by {@link DiagramBuilder}. May not be <code>null</code>.
   * @return The geometry to draw with. Never <code>null</code>.
   */
  @NonNull
  public DiagramGeometry layout (@NonNull final DiagramNode aRoot)
  {
    return m_aLayout.layout (aRoot);
  }

  /**
   * Draw a laid out diagram. The canvas coordinates start at the top left corner of the drawing area,
   * inside the margin; the background is the job of the caller.
   *
   * @param aGeo
   *        The geometry created by {@link #layout(DiagramNode)}. May not be <code>null</code>.
   * @param aCanvas
   *        The canvas to draw on. May not be <code>null</code>.
   */
  public void draw (@NonNull final DiagramGeometry aGeo, @NonNull final IDiagramCanvas aCanvas)
  {
    ValueEnforcer.notNull (aGeo, "Geometry");
    ValueEnforcer.notNull (aCanvas, "Canvas");
    _drawRecursive (aCanvas, aGeo, aGeo.getRoot ());
  }
}
