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

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.phoxtrot.xsd.EXsdCompositor;
import com.helger.phoxtrot.xsd.EXsdContentKind;
import com.helger.phoxtrot.xsd.EXsdUse;
import com.helger.phoxtrot.xsd.EXsdVariety;
import com.helger.phoxtrot.xsd.IXsdTypeDefinitionView;
import com.helger.phoxtrot.xsd.XsdAttributeUseView;
import com.helger.phoxtrot.xsd.XsdComplexTypeView;
import com.helger.phoxtrot.xsd.XsdConstants;
import com.helger.phoxtrot.xsd.XsdElementView;
import com.helger.phoxtrot.xsd.XsdFacetsView;
import com.helger.phoxtrot.xsd.XsdModelGroupView;
import com.helger.phoxtrot.xsd.XsdName;
import com.helger.phoxtrot.xsd.XsdParticleView;
import com.helger.phoxtrot.xsd.XsdSimpleTypeView;
import com.helger.phoxtrot.xsd.XsdWildcardView;
import com.helger.xsdimages.ControlCharHelper;
import com.helger.xsdimages.schema.FragmentLocator;
import com.helger.xsdimages.schema.XsdFragment;

/**
 * Builds the {@link DiagramNode} tree of an {@link XsdFragment} from the phoxtrot schema view. The
 * recursion is bounded by {@link DiagramOptions#depth()}; a complex type that is already being
 * expanded on the current path is not expanded again but marked as recursive.
 *
 * @author Philip Helger
 */
@NotThreadSafe
public final class DiagramBuilder
{
  /** The maximum number of characters of one type info line. */
  private static final int MAX_INFO_LINE_LENGTH = 80;
  /** The maximum number of enumeration values listed before abbreviating. */
  private static final int MAX_ENUM_VALUES = 6;
  /**
   * The default maximum number of nodes of one diagram: about ten times the nodes of a UBL invoice
   * expanded four element levels deep. Protects against schemas whose diagrams grow exponentially.
   */
  public static final int DEFAULT_MAX_NODES = 100_000;

  private final FragmentLocator m_aLocator;
  private final DiagramOptions m_aOptions;
  private final int m_nMaxNodes;
  private int m_nNodes;
  // The complex types expanded on the current path, compared by identity (the schema view caches them)
  private final ICommonsList <XsdComplexTypeView> m_aTypePath = new CommonsArrayList <> ();

  /**
   * Constructor with at most {@link #DEFAULT_MAX_NODES} nodes per diagram.
   *
   * @param aLocator
   *        The locator of the schema view the fragments come from. May not be <code>null</code>.
   * @param aOptions
   *        What to show. May not be <code>null</code>.
   */
  public DiagramBuilder (@NonNull final FragmentLocator aLocator, @NonNull final DiagramOptions aOptions)
  {
    this (aLocator, aOptions, DEFAULT_MAX_NODES);
  }

  /**
   * Constructor.
   *
   * @param aLocator
   *        The locator of the schema view the fragments come from. May not be <code>null</code>.
   * @param aOptions
   *        What to show. May not be <code>null</code>.
   * @param nMaxNodes
   *        The maximum number of nodes of one diagram. Must be &gt; 0.
   */
  public DiagramBuilder (@NonNull final FragmentLocator aLocator,
                         @NonNull final DiagramOptions aOptions,
                         final int nMaxNodes)
  {
    ValueEnforcer.notNull (aLocator, "Locator");
    ValueEnforcer.notNull (aOptions, "Options");
    ValueEnforcer.isGT0 (nMaxNodes, "MaxNodes");
    m_aLocator = aLocator;
    m_aOptions = aOptions;
    m_nMaxNodes = nMaxNodes;
  }

  @Nullable
  static String getDisplayName (@Nullable final XsdName aName)
  {
    if (aName == null || aName.isZero ())
      return null;
    if (XsdConstants.NS_XS.equals (aName.space ()))
      return "xs:" + aName.local ();
    return aName.local ();
  }

  @NonNull
  private static String _getTypeDisplayName (@NonNull final IXsdTypeDefinitionView aType)
  {
    final String ret = getDisplayName (aType.getName ());
    return ret != null ? ret : "(anonymous)";
  }

  /**
   * @return The line with control characters from the schema made visible, shortened to
   *         {@link #MAX_INFO_LINE_LENGTH} characters.
   */
  @NonNull
  private static String _getDisplayLine (@NonNull final String sLine)
  {
    final String sSafe = ControlCharHelper.getEscaped (sLine, false);
    if (sSafe.length () <= MAX_INFO_LINE_LENGTH)
      return sSafe;
    return sSafe.substring (0, MAX_INFO_LINE_LENGTH - 1) + "…";
  }

  /**
   * Create a node, counting it against the maximum number of nodes.
   *
   * @return The new node. Never <code>null</code>.
   * @throws DiagramTooLargeException
   *         if the diagram would get more nodes than allowed
   */
  @NonNull
  private DiagramNode _createNode (@NonNull final ENodeKind eKind,
                                   @NonNull final String sLabel,
                                   final int nMinOccurs,
                                   final int nMaxOccurs) throws DiagramTooLargeException
  {
    m_nNodes++;
    if (m_nNodes > m_nMaxNodes)
      throw new DiagramTooLargeException ("The diagram would have more than " + m_nMaxNodes + " nodes - use a lower depth");
    return new DiagramNode (eKind, sLabel, nMinOccurs, nMaxOccurs);
  }

  private static void _addFacetLines (@NonNull final XsdSimpleTypeView aType, @NonNull final DiagramNode aNode)
  {
    if (aType.getVariety () == EXsdVariety.LIST)
    {
      final XsdSimpleTypeView aItem = aType.getItemType ();
      if (aItem != null)
        aNode.addInfoLine (_getDisplayLine ("list of: " + _getTypeDisplayName (aItem)));
    }
    else
      if (aType.getVariety () == EXsdVariety.UNION)
      {
        aNode.addInfoLine (_getDisplayLine ("union of: " +
                                     String.join (" | ", aType.getMemberTypes ().getAllMapped (DiagramBuilder::_getTypeDisplayName))));
      }

    final XsdFacetsView aFacets = aType.getFacets ();
    final ICommonsList <String> aParts = new CommonsArrayList <> ();
    if (aFacets.length () != null)
      aParts.add ("length " + aFacets.length ());
    if (aFacets.minLength () != null)
      aParts.add ("minLength " + aFacets.minLength ());
    if (aFacets.maxLength () != null)
      aParts.add ("maxLength " + aFacets.maxLength ());
    if (aFacets.minInclusive () != null)
      aParts.add ("≥ " + aFacets.minInclusive ());
    if (aFacets.minExclusive () != null)
      aParts.add ("> " + aFacets.minExclusive ());
    if (aFacets.maxInclusive () != null)
      aParts.add ("≤ " + aFacets.maxInclusive ());
    if (aFacets.maxExclusive () != null)
      aParts.add ("< " + aFacets.maxExclusive ());
    if (aFacets.totalDigits () != null)
      aParts.add ("totalDigits " + aFacets.totalDigits ());
    if (aFacets.fractionDigits () != null)
      aParts.add ("fractionDigits " + aFacets.fractionDigits ());
    if (aParts.isNotEmpty ())
      aNode.addInfoLine (_getDisplayLine (String.join (", ", aParts)));

    for (final ICommonsList <String> aPatternGroup : aFacets.patterns ())
      aNode.addInfoLine (_getDisplayLine ("pattern: " + String.join (" | ", aPatternGroup)));

    final ICommonsList <String> aEnum = aType.getEnumeration ();
    if (aEnum.isNotEmpty ())
    {
      final StringBuilder aSB = new StringBuilder ("enum: ");
      final int nShown = Math.min (aEnum.size (), MAX_ENUM_VALUES);
      aSB.append (String.join (" | ", aEnum.subList (0, nShown)));
      if (aEnum.size () > nShown)
        aSB.append (" | … (").append (aEnum.size ()).append (" values)");
      aNode.addInfoLine (_getDisplayLine (aSB.toString ()));
    }
  }

  private static void _addSimpleTypeLines (@NonNull final XsdSimpleTypeView aType, @NonNull final DiagramNode aNode)
  {
    final XsdName aName = aType.getName ();
    final XsdName aBuiltin = aType.getBuiltinBase ();
    if (aBuiltin != null && !aBuiltin.equals (aName) && aType.getVariety () == EXsdVariety.ATOMIC)
      aNode.addInfoLine ("base: " + getDisplayName (aBuiltin));
    _addFacetLines (aType, aNode);
  }

  private static void _addElementTypeLines (@NonNull final XsdElementView aElement, @NonNull final DiagramNode aNode)
  {
    final IXsdTypeDefinitionView aType = aElement.getType ();
    aNode.addInfoLine ("type: " + _getTypeDisplayName (aType));
    switch (aType)
    {
      case final XsdSimpleTypeView aST -> _addSimpleTypeLines (aST, aNode);
      case final XsdComplexTypeView aCT ->
      {
        final XsdSimpleTypeView aSimpleContent = aCT.getSimpleContent ();
        if (aSimpleContent != null)
          _addSimpleTypeLines (aSimpleContent, aNode);
      }
    }
    if (aElement.getDefault () != null)
      aNode.addInfoLine (_getDisplayLine ("default: " + aElement.getDefault ()));
    if (aElement.getFixed () != null)
      aNode.addInfoLine (_getDisplayLine ("fixed: " + aElement.getFixed ()));
    if (aElement.isNillable ())
      aNode.addInfoLine ("nillable");
  }

  @NonNull
  private DiagramNode _buildAttributes (@NonNull final XsdComplexTypeView aType,
                                        @NonNull final ICommonsList <XsdAttributeUseView> aUses)
                                                                                                 throws DiagramTooLargeException
  {
    final DiagramNode ret = _createNode (ENodeKind.ATTRIBUTES, "attributes", 1, 1);
    if (!m_aOptions.showAttributes ())
    {
      ret.setExpandable (true);
      return ret;
    }
    final ICommonsList <DiagramNode.AttributeRow> aRows = new CommonsArrayList <> ();
    for (final XsdAttributeUseView aUse : aUses)
    {
      String sConstraint = null;
      if (aUse.fixedValue () != null)
        sConstraint = "fixed: " + aUse.fixedValue ();
      else
        if (aUse.defaultValue () != null)
          sConstraint = "default: " + aUse.defaultValue ();
      aRows.add (new DiagramNode.AttributeRow (aUse.name ().local (),
                                               aUse.type () == null ? null : _getTypeDisplayName (aUse.type ()),
                                               aUse.use () == EXsdUse.REQUIRED,
                                               sConstraint == null ? null : _getDisplayLine (sConstraint)));
    }
    if (aType.getAttributeWildcard () != null)
      aRows.add (new DiagramNode.AttributeRow ("any attribute", null, false, null));
    ret.addAttributeRows (aRows);
    return ret;
  }

  @NonNull
  private DiagramNode _buildWildcard (@NonNull final XsdWildcardView aWildcard,
                                      final int nMin,
                                      final int nMax) throws DiagramTooLargeException
  {
    final String sNamespaces = switch (aWildcard.mode ())
    {
      case "any" -> "##any";
      case "not" -> aWildcard.namespaces ().isEmpty () ? "##other" : "not " + String.join (" ", aWildcard.namespaces ());
      default -> String.join (" ", aWildcard.namespaces ().getAllMapped (x -> x.isEmpty () ? "##local" : x));
    };
    final DiagramNode ret = _createNode (ENodeKind.WILDCARD,
                                         "any " + ControlCharHelper.getEscaped (sNamespaces, false),
                                         nMin,
                                         nMax);
    if (m_aOptions.showTypeInfo ())
      ret.addInfoLine ("processContents: " + aWildcard.processContents ());
    return ret;
  }

  @NonNull
  private DiagramNode _buildParticle (@NonNull final XsdParticleView aParticle,
                                      final int nDepthLeft) throws DiagramTooLargeException
  {
    return switch (aParticle.term ())
    {
      case final XsdElementView aElement -> _buildElement (aElement,
                                                           aParticle.minOccurs (),
                                                           aParticle.maxOccurs (),
                                                           m_aLocator.isGlobal (aElement),
                                                           nDepthLeft - 1);
      case final XsdModelGroupView aGroup ->
      {
        final DiagramNode aNode = _createNode (ENodeKind.COMPOSITOR,
                                                   aGroup.compositor ().getID (),
                                                   aParticle.minOccurs (),
                                                   aParticle.maxOccurs ());
        aNode.setCompositor (aGroup.compositor ());
        for (final XsdParticleView aSub : aGroup.particles ())
          aNode.addChild (_buildParticle (aSub, nDepthLeft));
        yield aNode;
      }
      case final XsdWildcardView aWildcard -> _buildWildcard (aWildcard, aParticle.minOccurs (), aParticle.maxOccurs ());
    };
  }

  @NonNull
  private DiagramNode _buildFrame (@NonNull final XsdComplexTypeView aType,
                                   @Nullable final XsdParticleView aContent,
                                   @NonNull final ICommonsList <XsdAttributeUseView> aUses,
                                   final int nDepthLeft) throws DiagramTooLargeException
  {
    final String sTypeName = getDisplayName (aType.getName ());
    final DiagramNode ret = _createNode (ENodeKind.TYPE_FRAME, sTypeName == null ? "" : sTypeName, 1, 1);
    if (m_aOptions.showTypeInfo () && !aType.getDerivation ().isEmpty ())
    {
      final IXsdTypeDefinitionView aBase = aType.getBase ();
      final String sBaseName = aBase == null ? null : getDisplayName (aBase.getName ());
      if (sBaseName != null && !"xs:anyType".equals (sBaseName))
        ret.addInfoLine (aType.getDerivation () + " of " + sBaseName);
    }
    if (aUses.isNotEmpty () || aType.getAttributeWildcard () != null)
      ret.addChild (_buildAttributes (aType, aUses));
    if (aContent != null)
    {
      m_aTypePath.add (aType);
      try
      {
        DiagramNode aContentNode = _buildParticle (aContent, nDepthLeft);
        if (aContentNode.getKind () != ENodeKind.COMPOSITOR)
        {
          // A single element or wildcard: show it inside a sequence like any other content
          final DiagramNode aSeq = _createNode (ENodeKind.COMPOSITOR, EXsdCompositor.SEQUENCE.getID (), 1, 1);
          aSeq.setCompositor (EXsdCompositor.SEQUENCE);
          aSeq.addChild (aContentNode);
          aContentNode = aSeq;
        }
        ret.addChild (aContentNode);
      }
      finally
      {
        m_aTypePath.removeLast ();
      }
    }
    return ret;
  }

  private boolean _isOnTypePath (@NonNull final XsdComplexTypeView aType)
  {
    for (final XsdComplexTypeView aCur : m_aTypePath)
      if (aCur == aType)
        return true;
    return false;
  }

  /**
   * @return The content model of a type with element content, <code>null</code> otherwise.
   */
  @Nullable
  private static XsdParticleView _getContent (@NonNull final XsdComplexTypeView aType)
  {
    final EXsdContentKind eKind = aType.getContentKind ();
    return eKind == EXsdContentKind.ELEMENT_ONLY || eKind == EXsdContentKind.MIXED ? aType.getContentModel () : null;
  }

  @NonNull
  private static ICommonsList <XsdAttributeUseView> _getAttributeUses (@NonNull final XsdComplexTypeView aType)
  {
    return aType.getAttributes ().getAll (x -> x.use () != EXsdUse.PROHIBITED);
  }

  @NonNull
  private DiagramNode _buildElement (@NonNull final XsdElementView aElement,
                                     final int nMin,
                                     final int nMax,
                                     final boolean bReference,
                                     final int nDepthLeft) throws DiagramTooLargeException
  {
    final DiagramNode ret = _createNode (ENodeKind.ELEMENT, aElement.getName ().local (), nMin, nMax);
    ret.setReference (bReference);
    ret.setAbstract (aElement.isAbstract ());
    if (m_aOptions.showTypeInfo ())
      _addElementTypeLines (aElement, ret);

    if (aElement.getType () instanceof final XsdComplexTypeView aCT)
    {
      final EXsdContentKind eKind = aCT.getContentKind ();
      ret.setSimpleContent (eKind == EXsdContentKind.SIMPLE || eKind == EXsdContentKind.MIXED);
      final XsdParticleView aContent = _getContent (aCT);
      final ICommonsList <XsdAttributeUseView> aUses = _getAttributeUses (aCT);
      final boolean bHasAttrs = aUses.isNotEmpty () || aCT.getAttributeWildcard () != null;
      ret.setExpandable (aContent != null || bHasAttrs);
      // Expanding a type without content model only pays off if its attributes are listed
      final boolean bWorthExpanding = aContent != null || (bHasAttrs && m_aOptions.showAttributes ());
      if (bWorthExpanding && nDepthLeft > 0)
      {
        if (_isOnTypePath (aCT))
          ret.setRecursive (true);
        else
          ret.addChild (_buildFrame (aCT, aContent, aUses, nDepthLeft));
      }
    }
    else
      ret.setSimpleContent (true);
    return ret;
  }

  /**
   * Build the diagram of a fragment.
   *
   * @param aFragment
   *        The fragment. Must come from the same schema view as the locator. May not be
   *        <code>null</code>.
   * @return The root node: an {@link ENodeKind#ELEMENT}, or an {@link ENodeKind#TYPE_FRAME} for a
   *         type fragment. Never <code>null</code>.
   * @throws DiagramTooLargeException
   *         if the diagram would have more nodes than allowed
   */
  @NonNull
  public DiagramNode build (@NonNull final XsdFragment aFragment) throws DiagramTooLargeException
  {
    ValueEnforcer.notNull (aFragment, "Fragment");
    m_aTypePath.clear ();
    m_nNodes = 0;
    final XsdComplexTypeView aType = aFragment.type ();
    if (aType != null)
    {
      // The type frame is the root; its child elements are the first element level
      return _buildFrame (aType, _getContent (aType), _getAttributeUses (aType), m_aOptions.depth ());
    }
    return _buildElement (aFragment.element (),
                          aFragment.minOccurs (),
                          aFragment.maxOccurs (),
                          aFragment.reference (),
                          m_aOptions.depth ());
  }
}
