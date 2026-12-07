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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.awt.image.BufferedImage;

import org.jspecify.annotations.NonNull;
import org.junit.Test;

import com.helger.collection.commons.ICommonsList;
import com.helger.phoxtrot.xsd.EXsdCompositor;
import com.helger.phoxtrot.xsd.XsdConstants;

/**
 * Test class for class {@link DiagramBuilder}, and rendering of the built trees.
 *
 * @author Philip Helger
 */
public final class DiagramBuilderTest
{
  private static final FragmentLocator LOCATOR = new FragmentLocator (TestSchemas.compileMain ());

  @NonNull
  private static DiagramNode _build (@NonNull final String sPath, @NonNull final DiagramOptions aOptions)
  {
    return new DiagramBuilder (LOCATOR, aOptions).build (LOCATOR.locate (sPath));
  }

  @NonNull
  private static DiagramNode _find (@NonNull final DiagramNode aRoot,
                                    @NonNull final ENodeKind eKind,
                                    @NonNull final String sLabel)
  {
    final DiagramNode ret = TestSchemas.findRecursive (aRoot, eKind, sLabel);
    assertNotNull (eKind + " '" + sLabel + "' not found", ret);
    return ret;
  }

  @Test
  public void testCollapsed ()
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
  public void testExpanded ()
  {
    final DiagramNode aRoot = _build ("Order", EDiagramVariant.EXPANDED.getOptions (2));
    final DiagramNode aFlags = _find (aRoot, ENodeKind.ELEMENT, "Flags");
    assertTrue (aFlags.hasChildren ());
    // Anonymous type: frame without label
    final DiagramNode aFrame = aFlags.getAllChildren ().getFirstOrNull ();
    assertEquals ("", aFrame.getLabel ());
    assertEquals (EXsdCompositor.ALL, _find (aFrame, ENodeKind.COMPOSITOR, "all").getCompositor ());

    // Imported element is expanded too
    assertNotNull (TestSchemas.findRecursive (_find (aRoot, ENodeKind.ELEMENT, "Address"), ENodeKind.ELEMENT, "City"));
  }

  @Test
  public void testRecursion ()
  {
    final DiagramNode aRoot = _build ("Folder", EDiagramVariant.EXPANDED.getOptions (50));
    final DiagramNode aSub = _find (aRoot, ENodeKind.ELEMENT, "SubFolder");
    assertTrue (aSub.isRecursive ());
    assertFalse (aSub.hasChildren ());
    assertEquals ("0..5", aSub.getOccurrenceLabel ());
  }

  @Test
  public void testAttributes ()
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
  public void testTypeInfo ()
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

  @Test
  public void testRenderAllVariants ()
  {
    final DiagramRenderer aRenderer = new DiagramRenderer (new DiagramStyle (DiagramStyle.DEFAULT_BACKGROUND));
    for (final EDiagramVariant eVariant : EDiagramVariant.values ())
      for (final String sPath : new String [] { "Order", "Folder", "Order/Line/Quantity" })
      {
        final DiagramNode aRoot = _build (sPath, eVariant.getOptions (3));
        final BufferedImage aImage = aRenderer.render (aRoot, 1.5f);
        assertTrue (aImage.getWidth () > 50);
        assertTrue (aImage.getHeight () > 30);
        // The background colour is used at the corner
        assertEquals (DiagramStyle.DEFAULT_BACKGROUND.getRGB (), aImage.getRGB (0, 0));
      }
  }
}
