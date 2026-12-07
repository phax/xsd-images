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

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.Immutable;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.xsdimages.diagram.DiagramBuilder;
import com.helger.xsdimages.diagram.DiagramNode;
import com.helger.xsdimages.diagram.ENodeKind;

/**
 * Positions a {@link DiagramNode} tree as a horizontal tree: each node's own block on the left,
 * its children stacked in a column to the right, the own block vertically centred on its children
 * (like the XMLSpy schema diagrams). A type frame stacks its attributes above its content model.
 * The recursion follows the node tree, whose depth {@link DiagramBuilder} limits.
 *
 * @author Philip Helger
 */
@Immutable
public final class DiagramLayout
{
  private final DiagramStyle m_aStyle;

  /**
   * Constructor.
   *
   * @param aStyle
   *        The style to measure with. May not be <code>null</code>.
   */
  public DiagramLayout (@NonNull final DiagramStyle aStyle)
  {
    ValueEnforcer.notNull (aStyle, "Style");
    m_aStyle = aStyle;
  }

  /**
   * Get the left aligned small text lines drawn below the box of a node.
   *
   * @param aNode
   *        The node. May not be <code>null</code>.
   * @return The lines. Never <code>null</code>.
   */
  @NonNull
  @ReturnsMutableCopy
  static ICommonsList <String> getExtraLines (@NonNull final DiagramNode aNode)
  {
    final ICommonsList <String> ret = new CommonsArrayList <> ();
    if (aNode.isRecursive ())
      ret.add ("(recursive)");
    ret.addAll (aNode.getAllInfoLines ());
    return ret;
  }

  double getAttributeRowWidth (final DiagramNode.@NonNull AttributeRow aRow)
  {
    double ret = DiagramStyle.BOX_PADDING_X * 2 + m_aStyle.getTextWidth (m_aStyle.getNameFont (false), aRow.name ());
    if (aRow.typeName () != null)
      ret += DiagramStyle.ATTR_TEXT_GAP + m_aStyle.getTextWidth (m_aStyle.getSmallFont (), aRow.typeName ());
    if (aRow.valueConstraint () != null)
      ret += DiagramStyle.ATTR_TEXT_GAP + m_aStyle.getTextWidth (m_aStyle.getSmallFont (), aRow.valueConstraint ());
    return ret;
  }

  private void _measureAttributes (@NonNull final DiagramNode aNode, @NonNull final NodeGeometry aNodeGeo)
  {
    final double dHeaderWidth = DiagramStyle.BOX_PADDING_X * 2 +
                                m_aStyle.getTextWidth (m_aStyle.getItalicFont (), aNode.getLabel ()) +
                                DiagramStyle.EXPANDER_AREA;
    double dWidth = dHeaderWidth;
    double dHeight = DiagramStyle.ATTR_HEADER_HEIGHT;
    for (final DiagramNode.AttributeRow aRow : aNode.getAllAttributeRows ())
    {
      dWidth = Math.max (dWidth, DiagramStyle.ATTR_INDENT * 2 + getAttributeRowWidth (aRow));
      dHeight += DiagramStyle.ATTR_ROW_HEIGHT + DiagramStyle.ATTR_ROW_GAP;
    }
    if (aNode.hasAttributeRows ())
      dHeight += DiagramStyle.ATTR_INDENT - DiagramStyle.ATTR_ROW_GAP;
    aNodeGeo.m_dBoxWidth = dWidth;
    aNodeGeo.m_dBoxHeight = dHeight;
    aNodeGeo.m_dOwnWidth = dWidth + DiagramStyle.SHADOW_OFFSET;
    aNodeGeo.m_dOwnHeight = dHeight + DiagramStyle.SHADOW_OFFSET;
    aNodeGeo.m_dOwnAnchor = DiagramStyle.ATTR_HEADER_HEIGHT / 2;
  }

  private void _measureOwnBlock (@NonNull final DiagramNode aNode, @NonNull final NodeGeometry aNodeGeo)
  {
    switch (aNode.getKind ())
    {
      case ELEMENT, WILDCARD ->
      {
        final boolean bElement = aNode.getKind () == ENodeKind.ELEMENT;
        double dWidth = DiagramStyle.ICON_AREA +
                        DiagramStyle.BOX_PADDING_X * 2 +
                        m_aStyle.getTextWidth (bElement ? m_aStyle.getNameFont (aNode.isAbstract ()) : m_aStyle.getPlainFont (),
                                               aNode.getLabel ());
        if (aNode.isExpandable ())
          dWidth += DiagramStyle.EXPANDER_AREA;
        aNodeGeo.m_dBoxWidth = dWidth;
        aNodeGeo.m_dBoxHeight = DiagramStyle.BOX_HEIGHT;
      }
      case COMPOSITOR ->
      {
        aNodeGeo.m_dBoxWidth = DiagramStyle.COMPOSITOR_WIDTH;
        aNodeGeo.m_dBoxHeight = DiagramStyle.COMPOSITOR_HEIGHT;
      }
      case ATTRIBUTES ->
      {
        _measureAttributes (aNode, aNodeGeo);
        return;
      }
      default -> throw new IllegalStateException ("Unexpected node kind " + aNode.getKind ());
    }

    // Repeated boxes are drawn twice, slightly offset; others get a shadow
    final double dDecoration = aNode.isRepeating () ? DiagramStyle.REPEAT_OFFSET : DiagramStyle.SHADOW_OFFSET;
    double dWidth = aNodeGeo.m_dBoxWidth + dDecoration;
    double dHeight = aNodeGeo.m_dBoxHeight + dDecoration;
    final String sOccurrence = aNode.getOccurrenceLabel ();
    final ICommonsList <String> aExtraLines = getExtraLines (aNode);
    if (sOccurrence != null || aExtraLines.isNotEmpty ())
      dHeight += DiagramStyle.BELOW_PADDING;
    if (sOccurrence != null)
    {
      dWidth = Math.max (dWidth, m_aStyle.getTextWidth (m_aStyle.getSmallFont (), sOccurrence));
      dHeight += DiagramStyle.SMALL_LINE_HEIGHT;
    }
    for (final String sLine : aExtraLines)
    {
      dWidth = Math.max (dWidth, m_aStyle.getTextWidth (m_aStyle.getSmallFont (), sLine));
      dHeight += DiagramStyle.SMALL_LINE_HEIGHT;
    }
    aNodeGeo.m_dOwnWidth = dWidth;
    aNodeGeo.m_dOwnHeight = dHeight;
    aNodeGeo.m_dOwnAnchor = aNodeGeo.m_dBoxHeight / 2;
  }

  static double getFrameTitleHeight (@NonNull final DiagramNode aFrame)
  {
    if (aFrame.getLabel ().isEmpty () && !aFrame.hasInfoLines ())
      return 0;
    return DiagramStyle.FRAME_TITLE_HEIGHT + aFrame.getAllInfoLines ().size () * DiagramStyle.SMALL_LINE_HEIGHT;
  }

  static double getFramePadding (@NonNull final DiagramNode aFrame)
  {
    // An anonymous type gets no visible frame and therefore no padding
    return aFrame.getLabel ().isEmpty () ? 0 : DiagramStyle.FRAME_PADDING;
  }

  private void _measureFrame (@NonNull final DiagramGeometry aGeo, @NonNull final DiagramNode aFrame)
  {
    final NodeGeometry aFrameGeo = aGeo.get (aFrame);
    final double dTitle = getFrameTitleHeight (aFrame);
    final double dPadding = getFramePadding (aFrame);
    double dInnerWidth = aFrame.getLabel ().isEmpty () ? 0
                                                       : m_aStyle.getTextWidth (m_aStyle.getTitleFont (), aFrame.getLabel ());
    for (final String sLine : aFrame.getAllInfoLines ())
      dInnerWidth = Math.max (dInnerWidth, m_aStyle.getTextWidth (m_aStyle.getSmallFont (), sLine));
    double dInnerHeight = 0;
    double dAnchor = -1;
    for (final DiagramNode aChild : aFrame.getAllChildren ())
    {
      _measureRecursive (aGeo, aChild);
      final NodeGeometry aChildGeo = aGeo.get (aChild);
      if (dInnerHeight > 0)
        dInnerHeight += DiagramStyle.V_GAP * 2;
      // The content model is the main connection point, the attributes only if there is nothing else
      if (dAnchor < 0 || aChild.getKind () == ENodeKind.COMPOSITOR)
        dAnchor = dTitle + dPadding + dInnerHeight + aChildGeo.m_dAnchor;
      dInnerHeight += aChildGeo.m_dHeight;
      dInnerWidth = Math.max (dInnerWidth, aChildGeo.m_dWidth);
    }
    aFrameGeo.m_dWidth = dInnerWidth + dPadding * 2;
    aFrameGeo.m_dHeight = dTitle + dInnerHeight + dPadding * 2;
    aFrameGeo.m_dAnchor = Math.max (dAnchor, 0);
    aFrameGeo.m_dContentOffsetY = dTitle + dPadding;
  }

  private void _measureRecursive (@NonNull final DiagramGeometry aGeo, @NonNull final DiagramNode aNode)
  {
    if (aNode.getKind () == ENodeKind.TYPE_FRAME)
    {
      _measureFrame (aGeo, aNode);
      return;
    }

    final NodeGeometry aNodeGeo = aGeo.get (aNode);
    _measureOwnBlock (aNode, aNodeGeo);
    if (!aNode.hasChildren ())
    {
      aNodeGeo.m_dWidth = aNodeGeo.m_dOwnWidth;
      aNodeGeo.m_dHeight = aNodeGeo.m_dOwnHeight;
      aNodeGeo.m_dAnchor = aNodeGeo.m_dOwnAnchor;
      aNodeGeo.m_dOwnOffsetY = 0;
      return;
    }

    // Children column
    double dColumnWidth = 0;
    double dColumnHeight = 0;
    double dFirstAnchor = 0;
    double dLastAnchor = 0;
    boolean bFirst = true;
    for (final DiagramNode aChild : aNode.getAllChildren ())
    {
      _measureRecursive (aGeo, aChild);
      final NodeGeometry aChildGeo = aGeo.get (aChild);
      if (!bFirst)
        dColumnHeight += DiagramStyle.V_GAP;
      if (bFirst)
        dFirstAnchor = aChildGeo.m_dAnchor;
      dLastAnchor = dColumnHeight + aChildGeo.m_dAnchor;
      dColumnHeight += aChildGeo.m_dHeight;
      dColumnWidth = Math.max (dColumnWidth, aChildGeo.m_dWidth);
      bFirst = false;
    }
    final double dColumnAnchor = (dFirstAnchor + dLastAnchor) / 2;

    // Centre the own block on the column, without letting either stick out at the top
    final double dAnchor = Math.max (aNodeGeo.m_dOwnAnchor, dColumnAnchor);
    aNodeGeo.m_dOwnOffsetY = dAnchor - aNodeGeo.m_dOwnAnchor;
    aNodeGeo.m_dContentOffsetY = dAnchor - dColumnAnchor;
    aNodeGeo.m_dAnchor = dAnchor;
    aNodeGeo.m_dWidth = aNodeGeo.m_dOwnWidth + DiagramStyle.H_GAP + dColumnWidth;
    aNodeGeo.m_dHeight = Math.max (aNodeGeo.m_dOwnOffsetY + aNodeGeo.m_dOwnHeight, aNodeGeo.m_dContentOffsetY + dColumnHeight);
  }

  private static void _placeRecursive (@NonNull final DiagramGeometry aGeo,
                                       @NonNull final DiagramNode aNode,
                                       final double dX,
                                       final double dY)
  {
    final NodeGeometry aNodeGeo = aGeo.get (aNode);
    aNodeGeo.m_dX = dX;
    aNodeGeo.m_dY = dY;
    if (aNode.getKind () == ENodeKind.TYPE_FRAME)
    {
      final double dPadding = getFramePadding (aNode);
      double dChildY = dY + aNodeGeo.m_dContentOffsetY;
      for (final DiagramNode aChild : aNode.getAllChildren ())
      {
        _placeRecursive (aGeo, aChild, dX + dPadding, dChildY);
        dChildY += aGeo.get (aChild).m_dHeight + DiagramStyle.V_GAP * 2;
      }
      return;
    }

    aNodeGeo.m_dOwnX = dX;
    aNodeGeo.m_dOwnY = dY + aNodeGeo.m_dOwnOffsetY;
    final double dChildX = dX + aNodeGeo.m_dOwnWidth + DiagramStyle.H_GAP;
    double dChildY = dY + aNodeGeo.m_dContentOffsetY;
    for (final DiagramNode aChild : aNode.getAllChildren ())
    {
      _placeRecursive (aGeo, aChild, dChildX, dChildY);
      dChildY += aGeo.get (aChild).m_dHeight + DiagramStyle.V_GAP;
    }
  }

  /**
   * Measure and position a diagram. The root's subtree starts at (0, 0); the margin is added by
   * {@link DiagramGeometry#getImageWidth()} and {@link DiagramGeometry#getImageHeight()}.
   *
   * @param aRoot
   *        The root node. May not be <code>null</code>.
   * @return The geometry of all nodes. Never <code>null</code>.
   */
  @NonNull
  public DiagramGeometry layout (@NonNull final DiagramNode aRoot)
  {
    ValueEnforcer.notNull (aRoot, "Root");
    final DiagramGeometry ret = new DiagramGeometry (aRoot);
    _measureRecursive (ret, aRoot);
    _placeRecursive (ret, aRoot, 0, 0);
    return ret;
  }
}
