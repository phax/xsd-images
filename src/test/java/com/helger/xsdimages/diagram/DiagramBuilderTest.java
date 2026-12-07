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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.junit.Test;

import com.helger.collection.commons.ICommonsList;
import com.helger.phoxtrot.xsd.EXsdCompositor;
import com.helger.phoxtrot.xsd.XsdConstants;
import com.helger.xsdimages.schema.FragmentLocator;
import com.helger.xsdimages.schema.TestSchemas;

/**
 * Test class for class {@link DiagramBuilder}.
 *
 * @author Philip Helger
 */
public final class DiagramBuilderTest
{
  private static final FragmentLocator LOCATOR = new FragmentLocator (TestSchemas.compileMain ());

  @NonNull
  private static DiagramNode _build (@NonNull final String sPath,
                                     @NonNull final DiagramOptions aOptions) throws DiagramTooLargeException
  {
    return new DiagramBuilder (LOCATOR, aOptions).build (LOCATOR.locate (sPath));
  }

  @NonNull
  private static DiagramNode _buildType (@NonNull final String sPath,
                                         @NonNull final DiagramOptions aOptions) throws DiagramTooLargeException
  {
    return new DiagramBuilder (LOCATOR, aOptions).build (LOCATOR.locateType (sPath));
  }

  @Nullable
  private static DiagramNode _findRecursive (@NonNull final DiagramNode aNode,
                                             @NonNull final ENodeKind eKind,
                                             @NonNull final String sLabel)
  {
    if (aNode.getKind () == eKind && aNode.getLabel ().equals (sLabel))
      return aNode;
    for (final DiagramNode aChild : aNode.getAllChildren ())
    {
      final DiagramNode ret = _findRecursive (aChild, eKind, sLabel);
      if (ret != null)
        return ret;
    }
    return null;
  }

  @NonNull
  private static DiagramNode _find (@NonNull final DiagramNode aRoot,
                                    @NonNull final ENodeKind eKind,
                                    @NonNull final String sLabel)
  {
    final DiagramNode ret = _findRecursive (aRoot, eKind, sLabel);
    assertNotNull (eKind + " '" + sLabel + "' not found", ret);
    return ret;
  }

  @Test
  public void testCollapsed () throws DiagramTooLargeException
  {
    final DiagramNode aRoot = _build ("Order", EDiagramVariant.COLLAPSED.getOptions (3));
    assertEquals (ENodeKind.ELEMENT, aRoot.getKind ());
    assertFalse (aRoot.isReference ());
    assertTrue (aRoot.isExpandable ());

    final ICommonsList <DiagramNode> aFrames = aRoot.getAllChildren ();
    assertEquals (1, aFrames.size ());
    final DiagramNode aFrame = aFrames.getFirstOrNull ();
    assertEquals (ENodeKind.TYPE_FRAME, aFrame.getKind ());
    assertEquals ("OrderType", aFrame.getLabel ());

    // Attributes collapsed
    final DiagramNode aAttrs = aFrame.getAllChildren ().getFirstOrNull ();
    assertEquals (ENodeKind.ATTRIBUTES, aAttrs.getKind ());
    assertTrue (aAttrs.getAllAttributeRows ().isEmpty ());

    // Reference to a global element, optional and repeating
    final DiagramNode aNote = _find (aRoot, ENodeKind.ELEMENT, "Note");
    assertTrue (aNote.isReference ());
    assertTrue (aNote.isOptional ());
    assertTrue (aNote.isRepeating ());
    assertTrue (aNote.isSimpleContent ());
    assertFalse (aNote.isExpandable ());
    assertEquals ("0..∞", aNote.getOccurrenceLabel ());

    // Local element, mandatory
    final DiagramNode aCode = _find (aRoot, ENodeKind.ELEMENT, "Code");
    assertFalse (aCode.isReference ());
    assertFalse (aCode.isOptional ());
    assertNull (aCode.getOccurrenceLabel ());
    assertTrue (aCode.getAllInfoLines ().isEmpty ());

    // The choice with its occurrence
    final DiagramNode aChoice = _find (aRoot, ENodeKind.COMPOSITOR, "choice");
    assertEquals (EXsdCompositor.CHOICE, aChoice.getCompositor ());
    assertEquals (1, aChoice.getMinOccurs ());
    assertEquals (XsdConstants.UNBOUNDED, aChoice.getMaxOccurs ());
    assertEquals ("1..∞", aChoice.getOccurrenceLabel ());

    // Children are collapsed at depth 1
    final DiagramNode aFlags = _find (aRoot, ENodeKind.ELEMENT, "Flags");
    assertTrue (aFlags.isExpandable ());
    assertFalse (aFlags.hasChildren ());
    final DiagramNode aAddress = _find (aRoot, ENodeKind.ELEMENT, "Address");
    assertTrue (aAddress.isReference ());
    assertFalse (aAddress.hasChildren ());

    // Wildcard
    final DiagramNode aAny = _find (aRoot, ENodeKind.WILDCARD, "any ##local");
    assertTrue (aAny.isOptional ());
  }

  @Test
  public void testExpanded () throws DiagramTooLargeException
  {
    final DiagramNode aRoot = _build ("Order", EDiagramVariant.EXPANDED.getOptions (2));
    final DiagramNode aFlags = _find (aRoot, ENodeKind.ELEMENT, "Flags");
    assertTrue (aFlags.hasChildren ());
    // Anonymous type: frame without label
    final DiagramNode aFrame = aFlags.getAllChildren ().getFirstOrNull ();
    assertEquals ("", aFrame.getLabel ());
    assertEquals (EXsdCompositor.ALL, _find (aFrame, ENodeKind.COMPOSITOR, "all").getCompositor ());

    // Imported element is expanded too
    assertNotNull (_findRecursive (_find (aRoot, ENodeKind.ELEMENT, "Address"), ENodeKind.ELEMENT, "City"));
  }

  @Test
  public void testRecursion () throws DiagramTooLargeException
  {
    final DiagramNode aRoot = _build ("Folder", EDiagramVariant.EXPANDED.getOptions (50));
    final DiagramNode aSub = _find (aRoot, ENodeKind.ELEMENT, "SubFolder");
    assertTrue (aSub.isRecursive ());
    assertFalse (aSub.hasChildren ());
    assertEquals ("0..5", aSub.getOccurrenceLabel ());
  }

  @Test
  public void testTypeRoot () throws DiagramTooLargeException
  {
    final DiagramNode aRoot = _buildType ("OrderType", EDiagramVariant.COLLAPSED.getOptions (3));
    assertEquals (ENodeKind.TYPE_FRAME, aRoot.getKind ());
    assertEquals ("OrderType", aRoot.getLabel ());
    final ICommonsList <DiagramNode> aChildren = aRoot.getAllChildren ();
    assertEquals (2, aChildren.size ());
    assertEquals (ENodeKind.ATTRIBUTES, aChildren.get (0).getKind ());
    assertEquals (ENodeKind.COMPOSITOR, aChildren.get (1).getKind ());
    // The child elements are the first element level: shown, but collapsed
    final DiagramNode aFlags = _find (aRoot, ENodeKind.ELEMENT, "Flags");
    assertTrue (aFlags.isExpandable ());
    assertFalse (aFlags.hasChildren ());

    // Recursion is detected from the root type on
    final DiagramNode aFolder = _buildType ("FolderType", EDiagramVariant.EXPANDED.getOptions (50));
    assertTrue (_find (aFolder, ENodeKind.ELEMENT, "SubFolder").isRecursive ());

    // Type info on the root frame
    final DiagramNode aTyped = _buildType ("OrderType", EDiagramVariant.TYPES.getOptions (3));
    assertEquals ("[extension of BaseType]", aTyped.getAllInfoLines ().toString ());
  }

  @Test
  public void testContentKinds () throws DiagramTooLargeException
  {
    final DiagramNode aRoot = _build ("Misc", EDiagramVariant.COLLAPSED.getOptions (3));

    // Reference to an abstract substitution group head
    final DiagramNode aAbstract = _find (aRoot, ENodeKind.ELEMENT, "AbstractItem");
    assertTrue (aAbstract.isAbstract ());
    assertTrue (aAbstract.isReference ());
    assertFalse (_find (aRoot, ENodeKind.ELEMENT, "Kind").isAbstract ());

    // Simple content with an attribute: text, and expandable because of the attribute
    final DiagramNode aAmount = _find (aRoot, ENodeKind.ELEMENT, "Amount");
    assertTrue (aAmount.isSimpleContent ());
    assertTrue (aAmount.isExpandable ());

    // Mixed content: text and child elements
    final DiagramNode aText = _find (aRoot, ENodeKind.ELEMENT, "Text");
    assertTrue (aText.isSimpleContent ());
    assertTrue (aText.isExpandable ());

    // Expanded without attributes: only the mixed type has a content model worth showing
    final DiagramNode aExpanded = _build ("Misc", EDiagramVariant.EXPANDED.getOptions (2));
    assertFalse (_find (aExpanded, ENodeKind.ELEMENT, "Amount").hasChildren ());
    assertNotNull (_findRecursive (_find (aExpanded, ENodeKind.ELEMENT, "Text"), ENodeKind.ELEMENT, "Bold"));

    // With attributes, the simple content type is expanded to list them
    final DiagramNode aFull = _build ("Misc", EDiagramVariant.FULL.getOptions (2));
    final DiagramNode aAttrs = _find (_find (aFull, ENodeKind.ELEMENT, "Amount"), ENodeKind.ATTRIBUTES, "attributes");
    assertEquals ("[currency]", aAttrs.getAllAttributeRows ().getAllMapped (DiagramNode.AttributeRow::name).toString ());
  }

  @Test
  public void testElementValueConstraints () throws DiagramTooLargeException
  {
    final DiagramNode aRoot = _build ("Misc", EDiagramVariant.TYPES.getOptions (3));
    assertEquals ("[type: xs:string, default: none, nillable]",
                  _find (aRoot, ENodeKind.ELEMENT, "Remark").getAllInfoLines ().toString ());
    assertEquals ("[type: xs:string, fixed: misc]", _find (aRoot, ENodeKind.ELEMENT, "Kind").getAllInfoLines ().toString ());
  }

  @Test
  public void testAttributes () throws DiagramTooLargeException
  {
    final DiagramNode aRoot = _build ("Order", EDiagramVariant.ATTRIBUTES.getOptions (3));
    final DiagramNode aAttrs = _find (aRoot, ENodeKind.ATTRIBUTES, "attributes");
    final ICommonsList <DiagramNode.AttributeRow> aRows = aAttrs.getAllAttributeRows ();
    assertEquals (2, aRows.size ());
    final DiagramNode.AttributeRow aVersion = aRows.findFirst (x -> x.name ().equals ("Version"));
    assertNotNull (aVersion);
    assertTrue (aVersion.required ());
    assertEquals ("xs:string", aVersion.typeName ());
    final DiagramNode.AttributeRow aLang = aRows.findFirst (x -> x.name ().equals ("Lang"));
    assertNotNull (aLang);
    assertFalse (aLang.required ());
    assertEquals ("default: de", aLang.valueConstraint ());
  }

  @Test
  public void testTypeInfo () throws DiagramTooLargeException
  {
    final DiagramNode aRoot = _build ("Order", EDiagramVariant.TYPES.getOptions (3));
    assertEquals ("[type: CodeType, base: xs:token, enum: A | B | C]",
                  _find (aRoot, ENodeKind.ELEMENT, "Code").getAllInfoLines ().toString ());
    assertEquals ("[extension of BaseType]", _find (aRoot, ENodeKind.TYPE_FRAME, "OrderType").getAllInfoLines ().toString ());
    assertEquals ("[processContents: lax]", _find (aRoot, ENodeKind.WILDCARD, "any ##local").getAllInfoLines ().toString ());

    final DiagramNode aQuantity = _build ("Order/Line/Quantity", EDiagramVariant.TYPES.getOptions (3));
    assertEquals ("[type: (anonymous), base: xs:decimal, totalDigits 10, fractionDigits 2]",
                  aQuantity.getAllInfoLines ().toString ());
  }

  private static int _countRecursive (@NonNull final DiagramNode aNode)
  {
    int ret = 1;
    for (final DiagramNode aChild : aNode.getAllChildren ())
      ret += _countRecursive (aChild);
    return ret;
  }

  @Test
  public void testMaxNodes () throws DiagramTooLargeException
  {
    final DiagramOptions aOptions = EDiagramVariant.FULL.getOptions (3);
    final int nNodes = _countRecursive (_build ("Order", aOptions));
    assertTrue (nNodes > 10);
    assertTrue (nNodes < DiagramBuilder.DEFAULT_MAX_NODES);

    // Exactly at the limit is fine, and the count starts again for every diagram
    final DiagramBuilder aBuilder = new DiagramBuilder (LOCATOR, aOptions, nNodes);
    assertEquals (nNodes, _countRecursive (aBuilder.build (LOCATOR.locate ("Order"))));
    assertEquals (nNodes, _countRecursive (aBuilder.build (LOCATOR.locate ("Order"))));
    try
    {
      new DiagramBuilder (LOCATOR, aOptions, nNodes - 1).build (LOCATOR.locate ("Order"));
      fail ("Diagram should be too large");
    }
    catch (final DiagramTooLargeException ex)
    {
      assertTrue (ex.getMessage ().contains ("" + (nNodes - 1)));
    }
  }
}
