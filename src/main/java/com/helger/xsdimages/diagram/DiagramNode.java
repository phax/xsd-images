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
package com.helger.xsdimages.diagram;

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
 * One node of a diagram, independent of the schema model and of any layout. Created by
 * {@link DiagramBuilder}; the package <code>com.helger.xsdimages.render</code> lays it out and draws
 * it.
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

  /** @return The node kind. Never <code>null</code>. */
  @NonNull
  public ENodeKind getKind ()
  {
    return m_eKind;
  }

  /** @return The label: element name, type name of a frame, or empty. Never <code>null</code>. */
  @NonNull
  public String getLabel ()
  {
    return m_sLabel;
  }

  /** @return The minimum occurrence. */
  public int getMinOccurs ()
  {
    return m_nMinOccurs;
  }

  /** @return The maximum occurrence, {@link XsdConstants#UNBOUNDED} for unbounded. */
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

  /**
   * @return A copy of the info lines shown below the box (type, facets, enumerations). Never
   *        <code>null</code>.
   */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <String> getAllInfoLines ()
  {
    return m_aInfoLines.getClone ();
  }

  /**
   * @return <code>true</code> if the node has at least one info line.
   */
  public boolean hasInfoLines ()
  {
    return m_aInfoLines.isNotEmpty ();
  }

  /**
   * Add an info line shown below the box.
   *
   * @param sLine
   *        The line to add. May not be <code>null</code>.
   * @return this for chaining
   */
  @NonNull
  public DiagramNode addInfoLine (@NonNull final String sLine)
  {
    m_aInfoLines.add (sLine);
    return this;
  }

  /** @return A copy of the child nodes in document order. Never <code>null</code>. */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <DiagramNode> getAllChildren ()
  {
    return m_aChildren.getClone ();
  }

  /** @return <code>true</code> if the node has at least one child node. */
  public boolean hasChildren ()
  {
    return m_aChildren.isNotEmpty ();
  }

  /**
   * Add a child node.
   *
   * @param aChild
   *        The child to add. May not be <code>null</code>.
   * @return this for chaining
   */
  @NonNull
  public DiagramNode addChild (@NonNull final DiagramNode aChild)
  {
    ValueEnforcer.notNull (aChild, "Child");
    m_aChildren.add (aChild);
    return this;
  }

  /**
   * @return A copy of the attribute rows of an {@link ENodeKind#ATTRIBUTES} node. Never
   *        <code>null</code>.
   */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <AttributeRow> getAllAttributeRows ()
  {
    return m_aAttributeRows.getClone ();
  }

  /**
   * @return <code>true</code> if the node lists at least one attribute.
   */
  public boolean hasAttributeRows ()
  {
    return m_aAttributeRows.isNotEmpty ();
  }

  /**
   * Add attribute rows.
   *
   * @param aRows
   *        The rows to add. May not be <code>null</code>.
   * @return this for chaining
   */
  @NonNull
  public DiagramNode addAttributeRows (@NonNull final List <AttributeRow> aRows)
  {
    m_aAttributeRows.addAll (aRows);
    return this;
  }

  /** @return The compositor of a compositor node, or <code>null</code> for other nodes. */
  @Nullable
  public EXsdCompositor getCompositor ()
  {
    return m_eCompositor;
  }

  /**
   * Set the compositor of a compositor node.
   *
   * @param eCompositor
   *        The compositor. May be <code>null</code>.
   * @return this for chaining
   */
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

  /**
   * Mark the element as reference to a global element declaration.
   *
   * @param bReference
   *        <code>true</code> for a reference.
   * @return this for chaining
   */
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

  /**
   * Mark the element as having text content.
   *
   * @param bSimpleContent
   *        <code>true</code> for simple or mixed content.
   * @return this for chaining
   */
  @NonNull
  public DiagramNode setSimpleContent (final boolean bSimpleContent)
  {
    m_bSimpleContent = bSimpleContent;
    return this;
  }

  /** @return <code>true</code> if the element declaration is abstract. */
  public boolean isAbstract ()
  {
    return m_bAbstract;
  }

  /**
   * Mark the element declaration as abstract.
   *
   * @param bAbstract
   *        <code>true</code> for an abstract element.
   * @return this for chaining
   */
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

  /**
   * Mark the node as having content that can be expanded.
   *
   * @param bExpandable
   *        <code>true</code> if the node has child elements or attributes.
   * @return this for chaining
   */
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

  /**
   * Mark the element as not expanded because its type is recursive.
   *
   * @param bRecursive
   *        <code>true</code> for a recursive element.
   * @return this for chaining
   */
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
