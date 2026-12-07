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

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.Immutable;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.phoxtrot.xsd.XsdComplexTypeView;
import com.helger.phoxtrot.xsd.XsdElementView;
import com.helger.phoxtrot.xsd.XsdModelGroupView;
import com.helger.phoxtrot.xsd.XsdName;
import com.helger.phoxtrot.xsd.XsdParticleView;
import com.helger.phoxtrot.xsd.XsdSchemaView;

/**
 * Locates {@link XsdFragment}s in a compiled schema. A path is a list of element names separated
 * by <code>/</code>: the first is a global element, every further one a child element of the
 * previous one's type (searched through nested model groups). A name is either a local name or
 * an expanded name in Clark notation (<code>{namespace}local</code>).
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
   * Locate the fragment of a path.
   *
   * @param sPath
   *        The path, e.g. <code>Invoice/Delivery/Address</code>. May not be <code>null</code>.
   * @return The fragment. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         if the path does not denote an element, with a message that names the failing segment
   */
  @NonNull
  public XsdFragment locate (@NonNull final String sPath)
  {
    ValueEnforcer.notNull (sPath, "Path");
    final ICommonsList <String> aSegments = new CommonsArrayList <> ();
    for (final String sSegment : sPath.split ("/"))
      if (!sSegment.isEmpty ())
        aSegments.add (sSegment);
    if (aSegments.isEmpty ())
      throw new IllegalArgumentException ("The element path '" + sPath + "' is empty");

    final String sFirst = aSegments.getFirstOrNull ();
    final ICommonsList <XsdElementView> aGlobals = m_aSchemaView.getAllGlobalElements ()
                                                                .getAll (x -> _matches (x.getName (), sFirst));
    if (aGlobals.isEmpty ())
      throw new IllegalArgumentException ("No global element '" + sFirst + "' found");
    if (aGlobals.size () > 1)
      throw new IllegalArgumentException ("The global element name '" +
                                          sFirst +
                                          "' is ambiguous - use one of " +
                                          aGlobals.getAllMapped (x -> x.getName ().toString ()));

    XsdElementView aCur = aGlobals.getFirstOrNull ();
    int nMin = 1;
    int nMax = 1;
    final StringBuilder aSoFar = new StringBuilder (sFirst);
    for (final String sSegment : aSegments.subList (1, aSegments.size ()))
    {
      final ChildMatch aMatch = aCur.getType () instanceof final XsdComplexTypeView aCT ? _findChild (aCT, sSegment)
                                                                                         : null;
      if (aMatch == null)
        throw new IllegalArgumentException ("Element '" + aSoFar + "' has no child element '" + sSegment + "'");
      aCur = aMatch.element ();
      nMin = aMatch.minOccurs ();
      nMax = aMatch.maxOccurs ();
      aSoFar.append ('/').append (sSegment);
    }
    return new XsdFragment (sPath, aCur, nMin, nMax, aSegments.size () > 1 && isGlobal (aCur));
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
      if (aElement.getType () instanceof final XsdComplexTypeView aCT &&
          (aCT.getContentModel () != null || aCT.getAttributes ().isNotEmpty ()))
        ret.add (new XsdFragment (aElement.getName ().local (), aElement, 1, 1, false));
    return ret;
  }
}
