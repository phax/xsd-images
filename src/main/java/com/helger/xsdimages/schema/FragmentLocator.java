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
package com.helger.xsdimages.schema;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Function;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.Immutable;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.phoxtrot.xsd.IXsdTypeDefinitionView;
import com.helger.phoxtrot.xsd.XsdComplexTypeView;
import com.helger.phoxtrot.xsd.XsdConstants;
import com.helger.phoxtrot.xsd.XsdElementView;
import com.helger.phoxtrot.xsd.XsdModelGroupView;
import com.helger.phoxtrot.xsd.XsdName;
import com.helger.phoxtrot.xsd.XsdParticleView;
import com.helger.phoxtrot.xsd.XsdSchemaView;

/**
 * Locates {@link XsdFragment}s in a compiled schema. A path is a list of names separated by
 * <code>/</code>: the first is a global element ({@link #locate(String)}) or a named complex type
 * ({@link #locateType(String)}), every further one a child element of the previous one's type
 * (searched through nested model groups). A name is either a local name or an expanded name in
 * Clark notation (<code>{namespace}local</code>).
 *
 * @author Philip Helger
 */
@Immutable
public final class FragmentLocator
{
  /**
   * A found child element particle.
   *
   * @param element
   *        The element.
   * @param minOccurs
   *        Minimum occurrence of the particle.
   * @param maxOccurs
   *        Maximum occurrence of the particle.
   */
  private record ChildMatch (@NonNull XsdElementView element, int minOccurs, int maxOccurs)
  {}

  private final XsdSchemaView m_aSchemaView;

  /**
   * Constructor.
   *
   * @param aSchemaView
   *        The schema to search. Must be the same view instance the diagrams are built from. May
   *        not be <code>null</code>.
   */
  public FragmentLocator (@NonNull final XsdSchemaView aSchemaView)
  {
    ValueEnforcer.notNull (aSchemaView, "SchemaView");
    m_aSchemaView = aSchemaView;
  }

  private static boolean _matches (@NonNull final XsdName aName, @NonNull final String sSegment)
  {
    if (sSegment.startsWith ("{"))
      return aName.toString ().equals (sSegment);
    return aName.local ().equals (sSegment);
  }

  @Nullable
  private static ChildMatch _findChild (@NonNull final XsdComplexTypeView aType, @NonNull final String sSegment)
  {
    final XsdParticleView aRoot = aType.getContentModel ();
    if (aRoot == null)
      return null;
    // Iterative depth first search in document order through the nested model groups
    final Deque <XsdParticleView> aStack = new ArrayDeque <> ();
    aStack.push (aRoot);
    while (!aStack.isEmpty ())
    {
      final XsdParticleView aParticle = aStack.pop ();
      switch (aParticle.term ())
      {
        case final XsdElementView aElement:
          if (_matches (aElement.getName (), sSegment))
            return new ChildMatch (aElement, aParticle.minOccurs (), aParticle.maxOccurs ());
          break;
        case final XsdModelGroupView aGroup:
        {
          final ICommonsList <XsdParticleView> aParticles = aGroup.particles ();
          for (int i = aParticles.size () - 1; i >= 0; i--)
            aStack.push (aParticles.get (i));
          break;
        }
        default:
          // Wildcards contain no named elements
          break;
      }
    }
    return null;
  }

  @NonNull
  private static ICommonsList <String> _getSegments (@NonNull final String sPath, @NonNull final String sKind)
  {
    ValueEnforcer.notNull (sPath, "Path");
    final ICommonsList <String> ret = new CommonsArrayList <> ();
    for (final String sSegment : sPath.split ("/"))
      if (!sSegment.isEmpty ())
        ret.add (sSegment);
    if (ret.isEmpty ())
      throw new IllegalArgumentException ("The " + sKind + " path '" + sPath + "' is empty");
    return ret;
  }

  /**
   * Get the only candidate whose name matches a path segment.
   *
   * @return The candidate. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         if none or more than one matches
   */
  @NonNull
  private static <T> T _getUnique (@NonNull final ICommonsList <T> aCandidates,
                                   @NonNull final Function <? super T, XsdName> aNameGetter,
                                   @NonNull final String sSegment,
                                   @NonNull final String sKind)
  {
    final ICommonsList <T> aMatches = aCandidates.getAll (x -> _matches (aNameGetter.apply (x), sSegment));
    if (aMatches.isEmpty ())
      throw new IllegalArgumentException ("No " + sKind + " '" + sSegment + "' found");
    if (aMatches.size () > 1)
      throw new IllegalArgumentException ("The " +
                                          sKind +
                                          " name '" +
                                          sSegment +
                                          "' is ambiguous - use one of " +
                                          aMatches.getAllMapped (x -> aNameGetter.apply (x).toString ()));
    return aMatches.getFirstOrNull ();
  }

  /**
   * Follow the child element names of a path, starting at the type of its first segment.
   *
   * @return The last child element found. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         if a child element is not found
   */
  @NonNull
  private static ChildMatch _locateChildren (@NonNull final String sFirst,
                                             final boolean bTypePath,
                                             @Nullable final IXsdTypeDefinitionView aStartType,
                                             @NonNull final List <String> aChildSegments)
  {
    IXsdTypeDefinitionView aCurType = aStartType;
    ChildMatch ret = null;
    final StringBuilder aSoFar = new StringBuilder (sFirst);
    for (final String sSegment : aChildSegments)
    {
      final ChildMatch aMatch = aCurType instanceof final XsdComplexTypeView aCT ? _findChild (aCT, sSegment) : null;
      if (aMatch == null)
        throw new IllegalArgumentException ((ret == null && bTypePath ? "Type '" : "Element '") +
                                            aSoFar +
                                            "' has no child element '" +
                                            sSegment +
                                            "'");
      ret = aMatch;
      aCurType = aMatch.element ().getType ();
      aSoFar.append ('/').append (sSegment);
    }
    ValueEnforcer.notNull (ret, "Child segments must not be empty");
    return ret;
  }

  private static boolean _isBuiltin (@NonNull final XsdName aName)
  {
    return XsdConstants.NS_XS.equals (aName.space ());
  }

  /**
   * @return All named complex types of the schema, without the built-in ones. Never
   *         <code>null</code>.
   */
  @NonNull
  private ICommonsList <XsdComplexTypeView> _getAllNamedComplexTypes ()
  {
    final ICommonsList <XsdComplexTypeView> ret = new CommonsArrayList <> ();
    for (final IXsdTypeDefinitionView aType : m_aSchemaView.getAllGlobalTypes ())
      if (aType instanceof final XsdComplexTypeView aCT && !_isBuiltin (aCT.getName ()))
        ret.add (aCT);
    return ret;
  }

  private static boolean _hasStructure (@NonNull final XsdComplexTypeView aType)
  {
    return aType.getContentModel () != null || aType.getAttributes ().isNotEmpty ();
  }

  /**
   * Check whether an element view is the declaration of a global element.
   *
   * @param aElement
   *        The element to check. May not be <code>null</code>.
   * @return <code>true</code> if it is global.
   */
  public boolean isGlobal (@NonNull final XsdElementView aElement)
  {
    // The schema view caches the element views per declaration
    return m_aSchemaView.getElement (aElement.getName ()) == aElement;
  }

  /**
   * Locate the fragment of an element path.
   *
   * @param sPath
   *        The path, e.g. <code>Invoice/Delivery/Address</code>. May not be <code>null</code>.
   * @return The element fragment. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         if the path does not denote an element, with a message that names the failing segment
   */
  @NonNull
  public XsdFragment locate (@NonNull final String sPath)
  {
    final ICommonsList <String> aSegments = _getSegments (sPath, "element");
    final String sFirst = aSegments.getFirstOrNull ();
    final XsdElementView aGlobal = _getUnique (m_aSchemaView.getAllGlobalElements (),
                                               XsdElementView::getName,
                                               sFirst,
                                               "global element");
    if (aSegments.size () == 1)
      return XsdFragment.ofElement (sPath, false, aGlobal, 1, 1, false);
    final ChildMatch aMatch = _locateChildren (sFirst,
                                               false,
                                               aGlobal.getType (),
                                               aSegments.subList (1, aSegments.size ()));
    return XsdFragment.ofElement (sPath,
                                  false,
                                  aMatch.element (),
                                  aMatch.minOccurs (),
                                  aMatch.maxOccurs (),
                                  isGlobal (aMatch.element ()));
  }

  /**
   * Locate the fragment of a path that starts with a named complex type.
   *
   * @param sPath
   *        The path, e.g. <code>AddressType</code> or <code>AddressType/Street</code>. May not be
   *        <code>null</code>.
   * @return A type fragment if the path only names the type, an element fragment otherwise. Never
   *         <code>null</code>.
   * @throws IllegalArgumentException
   *         if the path does not denote a complex type or an element in it, with a message that
   *         names the failing segment
   */
  @NonNull
  public XsdFragment locateType (@NonNull final String sPath)
  {
    final ICommonsList <String> aSegments = _getSegments (sPath, "type");
    final String sFirst = aSegments.getFirstOrNull ();
    final ICommonsList <IXsdTypeDefinitionView> aTypes = m_aSchemaView.getAllGlobalTypes ()
                                                                      .getAll (x -> !_isBuiltin (x.getName ()));
    final IXsdTypeDefinitionView aType = _getUnique (aTypes, IXsdTypeDefinitionView::getName, sFirst, "type");
    if (!(aType instanceof final XsdComplexTypeView aCT))
      throw new IllegalArgumentException ("The type '" + sFirst + "' is a simple type and has no structure to draw");
    if (aSegments.size () == 1)
      return XsdFragment.ofType (sPath, aCT);
    final ChildMatch aMatch = _locateChildren (sFirst, true, aCT, aSegments.subList (1, aSegments.size ()));
    return XsdFragment.ofElement (sPath,
                                  true,
                                  aMatch.element (),
                                  aMatch.minOccurs (),
                                  aMatch.maxOccurs (),
                                  isGlobal (aMatch.element ()));
  }

  /**
   * Get a fragment for every global element with a complex type that has child elements or
   * attributes.
   *
   * @return The fragments in the order of the global elements. Never <code>null</code>.
   */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <XsdFragment> getAllGlobalFragments ()
  {
    final ICommonsList <XsdFragment> ret = new CommonsArrayList <> ();
    for (final XsdElementView aElement : m_aSchemaView.getAllGlobalElements ())
      if (aElement.getType () instanceof final XsdComplexTypeView aCT && _hasStructure (aCT))
        ret.add (XsdFragment.ofElement (aElement.getName ().local (), false, aElement, 1, 1, false));
    return ret;
  }

  /**
   * Get a fragment for every named complex type that has child elements or attributes. Simple
   * types have no structure to draw.
   *
   * @return The fragments ordered by namespace and name. Never <code>null</code>.
   */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <XsdFragment> getAllGlobalTypeFragments ()
  {
    final ICommonsList <XsdFragment> ret = new CommonsArrayList <> ();
    for (final XsdComplexTypeView aCT : _getAllNamedComplexTypes ())
      if (_hasStructure (aCT))
        ret.add (XsdFragment.ofType (aCT.getName ().local (), aCT));
    return ret;
  }
}
