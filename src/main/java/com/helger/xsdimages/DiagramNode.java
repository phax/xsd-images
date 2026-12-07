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

import java.util.List;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.phoxtrot.xsd.EXsdCompositor;
import com.helger.phoxtrot.xsd.XsdConstants;

/**
 * One node of a diagram, independent of the schema model. Created by {@link DiagramBuilder},
 * positioned by {@link DiagramLayout} (the package private layout fields) and drawn by
 * {@link DiagramRenderer}.
 *
 * @author Philip Helger
 */
@NotThreadSafe
public final class DiagramNode
{
  /**
   * One attribute of an {@link ENodeKind#ATTRIBUTES} node.
   *
   * @param name
   *        The attribute name.
   * @param typeName
   *        The display name of the attribute type. May be <code>null</code>.
   * @param required
   *        <code>true</code> for a required attribute.
   * @param valueConstraint
   *        <code>"default: x"</code> or <code>"fixed: x"</code>, or <code>null</code>.
   */
  public record AttributeRow (@NonNull String name, @Nullable String typeName, boolean required, @Nullable String valueConstraint)
  {}

  private final ENodeKind m_eKind;
  private final String m_sLabel;
  private final int m_nMinOccurs;
  private final int m_nMaxOccurs;
  private final ICommonsList <String> m_aInfoLines = new CommonsArrayList <> ();
  private final ICommonsList <DiagramNode> m_aChildren = new CommonsArrayList <> ();
  private final ICommonsList <AttributeRow> m_aAttributeRows = new CommonsArrayList <> ();
  private EXsdCompositor m_eCompositor;
  private boolean m_bReference;
  private boolean m_bSimpleContent;
  private boolean m_bAbstract;
  private boolean m_bExpandable;
  private boolean m_bRecursive;

  // Layout, set by DiagramLayout. The own block is the box plus the labels below it, the anchor is
  // the vertical centre of the box (where connectors attach), relative to the block or subtree top.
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
  // Absolute positions, set by DiagramLayout
  double m_dX;
  double m_dY;
  double m_dOwnX;
  double m_dOwnY;

  /**
   * Constructor.
   *
   * @param eKind
   *        Node kind. May not be <code>null</code>.
   * @param sLabel
   *        The label: element name, type name of a frame, or empty. May not be <code>null</code>.
   * @param nMinOccurs
   *        Minimum occurrence.
   * @param nMaxOccurs
   *        Maximum occurrence, {@link XsdConstants#UNBOUNDED} for unbounded.
   */
  public DiagramNode (@NonNull final ENodeKind eKind, @NonNull final String sLabel, final int nMinOccurs, final int nMaxOccurs)
  {
    ValueEnforcer.notNull (eKind, "Kind");
    ValueEnforcer.notNull (sLabel, "Label");
    m_eKind = eKind;
    m_sLabel = sLabel;
    m_nMinOccurs = nMinOccurs;
    m_nMaxOccurs = nMaxOccurs;
  }

  @NonNull
  public ENodeKind getKind ()
  {
    return m_eKind;
  }

  @NonNull
  public String getLabel ()
  {
    return m_sLabel;
  }

  public int getMinOccurs ()
  {
    return m_nMinOccurs;
  }

  public int getMaxOccurs ()
  {
    return m_nMaxOccurs;
  }

  /** @return <code>true</code> if the minimum occurrence is 0. */
  public boolean isOptional ()
  {
    return m_nMinOccurs == 0;
  }

  /** @return <code>true</code> if the node may occur more than once. */
  public boolean isRepeating ()
  {
    return m_nMaxOccurs == XsdConstants.UNBOUNDED || m_nMaxOccurs > 1;
  }

  /**
   * @return The occurrence as <code>min..max</code> (with <code>∞</code> for unbounded), or
   *         <code>null</code> if it is shown by the border alone (1..1 and 0..1).
   */
  @Nullable
  public String getOccurrenceLabel ()
  {
    if (m_nMaxOccurs == 1 && m_nMinOccurs <= 1)
      return null;
    return m_nMinOccurs + ".." + (m_nMaxOccurs == XsdConstants.UNBOUNDED ? "∞" : Integer.toString (m_nMaxOccurs));
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <String> getAllInfoLines ()
  {
    return m_aInfoLines.getClone ();
  }

  boolean hasInfoLines ()
  {
    return m_aInfoLines.isNotEmpty ();
  }

  @NonNull
  ICommonsList <String> infoLines ()
  {
    return m_aInfoLines;
  }

  @NonNull
  public DiagramNode addInfoLine (@NonNull final String sLine)
  {
    m_aInfoLines.add (sLine);
    return this;
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <DiagramNode> getAllChildren ()
  {
    return m_aChildren.getClone ();
  }

  @NonNull
  ICommonsList <DiagramNode> children ()
  {
    return m_aChildren;
  }

  public boolean hasChildren ()
  {
    return m_aChildren.isNotEmpty ();
  }

  @NonNull
  public DiagramNode addChild (@NonNull final DiagramNode aChild)
  {
    ValueEnforcer.notNull (aChild, "Child");
    m_aChildren.add (aChild);
    return this;
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <AttributeRow> getAllAttributeRows ()
  {
    return m_aAttributeRows.getClone ();
  }

  @NonNull
  ICommonsList <AttributeRow> attributeRows ()
  {
    return m_aAttributeRows;
  }

  @NonNull
  public DiagramNode addAttributeRows (@NonNull final List <AttributeRow> aRows)
  {
    m_aAttributeRows.addAll (aRows);
    return this;
  }

  @Nullable
  public EXsdCompositor getCompositor ()
  {
    return m_eCompositor;
  }

  @NonNull
  public DiagramNode setCompositor (@Nullable final EXsdCompositor eCompositor)
  {
    m_eCompositor = eCompositor;
    return this;
  }

  /** @return <code>true</code> if the element is a reference to a global element declaration. */
  public boolean isReference ()
  {
    return m_bReference;
  }

  @NonNull
  public DiagramNode setReference (final boolean bReference)
  {
    m_bReference = bReference;
    return this;
  }

  /** @return <code>true</code> if the element has text content (simple or mixed). */
  public boolean isSimpleContent ()
  {
    return m_bSimpleContent;
  }

  @NonNull
  public DiagramNode setSimpleContent (final boolean bSimpleContent)
  {
    m_bSimpleContent = bSimpleContent;
    return this;
  }

  public boolean isAbstract ()
  {
    return m_bAbstract;
  }

  @NonNull
  public DiagramNode setAbstract (final boolean bAbstract)
  {
    m_bAbstract = bAbstract;
    return this;
  }

  /**
   * @return <code>true</code> if the node has content (child elements or attributes) that can be
   *         expanded. Whether it is expanded is {@link #hasChildren()}.
   */
  public boolean isExpandable ()
  {
    return m_bExpandable;
  }

  @NonNull
  public DiagramNode setExpandable (final boolean bExpandable)
  {
    m_bExpandable = bExpandable;
    return this;
  }

  /** @return <code>true</code> if the element was not expanded because its type is recursive. */
  public boolean isRecursive ()
  {
    return m_bRecursive;
  }

  @NonNull
  public DiagramNode setRecursive (final boolean bRecursive)
  {
    m_bRecursive = bRecursive;
    return this;
  }

  @Override
  public String toString ()
  {
    return m_eKind + " " + m_sLabel + " [" + m_nMinOccurs + ".." + m_nMaxOccurs + "] " + m_aChildren.size () + " children";
  }
}
