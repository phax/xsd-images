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

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.Immutable;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;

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
    ret.addAll (aNode.infoLines ());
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

  private void _measureAttributes (@NonNull final DiagramNode aNode)
  {
    final double dHeaderWidth = DiagramStyle.BOX_PADDING_X * 2 +
                                m_aStyle.getTextWidth (m_aStyle.getItalicFont (), aNode.getLabel ()) +
                                DiagramStyle.EXPANDER_AREA;
    double dWidth = dHeaderWidth;
    double dHeight = DiagramStyle.ATTR_HEADER_HEIGHT;
    for (final DiagramNode.AttributeRow aRow : aNode.attributeRows ())
    {
      dWidth = Math.max (dWidth, DiagramStyle.ATTR_INDENT * 2 + getAttributeRowWidth (aRow));
      dHeight += DiagramStyle.ATTR_ROW_HEIGHT + DiagramStyle.ATTR_ROW_GAP;
    }
    if (aNode.attributeRows ().isNotEmpty ())
      dHeight += DiagramStyle.ATTR_INDENT - DiagramStyle.ATTR_ROW_GAP;
    aNode.m_dBoxWidth = dWidth;
    aNode.m_dBoxHeight = dHeight;
    aNode.m_dOwnWidth = dWidth + DiagramStyle.SHADOW_OFFSET;
    aNode.m_dOwnHeight = dHeight + DiagramStyle.SHADOW_OFFSET;
    aNode.m_dOwnAnchor = DiagramStyle.ATTR_HEADER_HEIGHT / 2;
  }

  private void _measureOwnBlock (@NonNull final DiagramNode aNode)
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
        aNode.m_dBoxWidth = dWidth;
        aNode.m_dBoxHeight = DiagramStyle.BOX_HEIGHT;
      }
      case COMPOSITOR ->
      {
        aNode.m_dBoxWidth = DiagramStyle.COMPOSITOR_WIDTH;
        aNode.m_dBoxHeight = DiagramStyle.COMPOSITOR_HEIGHT;
      }
      case ATTRIBUTES ->
      {
        _measureAttributes (aNode);
        return;
      }
      default -> throw new IllegalStateException ("Unexpected node kind " + aNode.getKind ());
    }

    // Repeated boxes are drawn twice, slightly offset; others get a shadow
    final double dDecoration = aNode.isRepeating () ? DiagramStyle.REPEAT_OFFSET : DiagramStyle.SHADOW_OFFSET;
    double dWidth = aNode.m_dBoxWidth + dDecoration;
    double dHeight = aNode.m_dBoxHeight + dDecoration;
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
    aNode.m_dOwnWidth = dWidth;
    aNode.m_dOwnHeight = dHeight;
    aNode.m_dOwnAnchor = aNode.m_dBoxHeight / 2;
  }

  static double getFrameTitleHeight (@NonNull final DiagramNode aFrame)
  {
    if (aFrame.getLabel ().isEmpty () && !aFrame.hasInfoLines ())
      return 0;
    return DiagramStyle.FRAME_TITLE_HEIGHT + aFrame.infoLines ().size () * DiagramStyle.SMALL_LINE_HEIGHT;
  }

  static double getFramePadding (@NonNull final DiagramNode aFrame)
  {
    // An anonymous type gets no visible frame and therefore no padding
    return aFrame.getLabel ().isEmpty () ? 0 : DiagramStyle.FRAME_PADDING;
  }

  private void _measureFrame (@NonNull final DiagramNode aFrame)
  {
    final double dTitle = getFrameTitleHeight (aFrame);
    final double dPadding = getFramePadding (aFrame);
    double dInnerWidth = aFrame.getLabel ().isEmpty () ? 0
                                                       : m_aStyle.getTextWidth (m_aStyle.getTitleFont (), aFrame.getLabel ());
    for (final String sLine : aFrame.infoLines ())
      dInnerWidth = Math.max (dInnerWidth, m_aStyle.getTextWidth (m_aStyle.getSmallFont (), sLine));
    double dInnerHeight = 0;
    double dAnchor = -1;
    for (final DiagramNode aChild : aFrame.children ())
    {
      _measureRecursive (aChild);
      if (dInnerHeight > 0)
        dInnerHeight += DiagramStyle.V_GAP * 2;
      // The content model is the main connection point, the attributes only if there is nothing else
      if (dAnchor < 0 || aChild.getKind () == ENodeKind.COMPOSITOR)
        dAnchor = dTitle + dPadding + dInnerHeight + aChild.m_dAnchor;
      dInnerHeight += aChild.m_dHeight;
      dInnerWidth = Math.max (dInnerWidth, aChild.m_dWidth);
    }
    aFrame.m_dWidth = dInnerWidth + dPadding * 2;
    aFrame.m_dHeight = dTitle + dInnerHeight + dPadding * 2;
    aFrame.m_dAnchor = Math.max (dAnchor, 0);
    aFrame.m_dContentOffsetY = dTitle + dPadding;
  }

  private void _measureRecursive (@NonNull final DiagramNode aNode)
  {
    if (aNode.getKind () == ENodeKind.TYPE_FRAME)
    {
      _measureFrame (aNode);
      return;
    }

    _measureOwnBlock (aNode);
    if (!aNode.hasChildren ())
    {
      aNode.m_dWidth = aNode.m_dOwnWidth;
      aNode.m_dHeight = aNode.m_dOwnHeight;
      aNode.m_dAnchor = aNode.m_dOwnAnchor;
      aNode.m_dOwnOffsetY = 0;
      return;
    }

    // Children column
    double dColumnWidth = 0;
    double dColumnHeight = 0;
    double dFirstAnchor = 0;
    double dLastAnchor = 0;
    boolean bFirst = true;
    for (final DiagramNode aChild : aNode.children ())
    {
      _measureRecursive (aChild);
      if (!bFirst)
        dColumnHeight += DiagramStyle.V_GAP;
      if (bFirst)
        dFirstAnchor = aChild.m_dAnchor;
      dLastAnchor = dColumnHeight + aChild.m_dAnchor;
      dColumnHeight += aChild.m_dHeight;
      dColumnWidth = Math.max (dColumnWidth, aChild.m_dWidth);
      bFirst = false;
    }
    final double dColumnAnchor = (dFirstAnchor + dLastAnchor) / 2;

    // Centre the own block on the column, without letting either stick out at the top
    final double dAnchor = Math.max (aNode.m_dOwnAnchor, dColumnAnchor);
    aNode.m_dOwnOffsetY = dAnchor - aNode.m_dOwnAnchor;
    aNode.m_dContentOffsetY = dAnchor - dColumnAnchor;
    aNode.m_dAnchor = dAnchor;
    aNode.m_dWidth = aNode.m_dOwnWidth + DiagramStyle.H_GAP + dColumnWidth;
    aNode.m_dHeight = Math.max (aNode.m_dOwnOffsetY + aNode.m_dOwnHeight, aNode.m_dContentOffsetY + dColumnHeight);
  }

  private static void _placeRecursive (@NonNull final DiagramNode aNode, final double dX, final double dY)
  {
    aNode.m_dX = dX;
    aNode.m_dY = dY;
    if (aNode.getKind () == ENodeKind.TYPE_FRAME)
    {
      final double dPadding = getFramePadding (aNode);
      double dChildY = dY + aNode.m_dContentOffsetY;
      for (final DiagramNode aChild : aNode.children ())
      {
        _placeRecursive (aChild, dX + dPadding, dChildY);
        dChildY += aChild.m_dHeight + DiagramStyle.V_GAP * 2;
      }
      return;
    }

    aNode.m_dOwnX = dX;
    aNode.m_dOwnY = dY + aNode.m_dOwnOffsetY;
    final double dChildX = dX + aNode.m_dOwnWidth + DiagramStyle.H_GAP;
    double dChildY = dY + aNode.m_dContentOffsetY;
    for (final DiagramNode aChild : aNode.children ())
    {
      _placeRecursive (aChild, dChildX, dChildY);
      dChildY += aChild.m_dHeight + DiagramStyle.V_GAP;
    }
  }

  /**
   * Measure and position a diagram. The root's subtree starts at (0, 0).
   *
   * @param aRoot
   *        The root node. May not be <code>null</code>.
   */
  public void layout (@NonNull final DiagramNode aRoot)
  {
    ValueEnforcer.notNull (aRoot, "Root");
    _measureRecursive (aRoot);
    _placeRecursive (aRoot, 0, 0);
  }

  /**
   * @param aRoot
   *        A laid out root node. May not be <code>null</code>.
   * @return The width of the diagram.
   */
  public static double getWidth (@NonNull final DiagramNode aRoot)
  {
    return aRoot.m_dWidth;
  }

  /**
   * @param aRoot
   *        A laid out root node. May not be <code>null</code>.
   * @return The height of the diagram.
   */
  public static double getHeight (@NonNull final DiagramNode aRoot)
  {
    return aRoot.m_dHeight;
  }
}
