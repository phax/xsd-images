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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import com.helger.collection.commons.ICommonsList;
import com.helger.phoxtrot.xsd.XsdConstants;

/**
 * Test class for class {@link FragmentLocator}.
 *
 * @author Philip Helger
 */
public final class FragmentLocatorTest
{
  private static final FragmentLocator LOCATOR = new FragmentLocator (TestSchemas.compileMain ());

  @Test
  public void testGlobal ()
  {
    final XsdFragment aFragment = LOCATOR.locate ("Order");
    assertEquals ("Order", aFragment.element ().getName ().local ());
    assertEquals (1, aFragment.minOccurs ());
    assertEquals (1, aFragment.maxOccurs ());
    assertFalse (aFragment.reference ());
    assertEquals ("Order", aFragment.getFileNameBase ());
  }

  @Test
  public void testLocalPath ()
  {
    // Line is in a choice, Quantity has an anonymous simple type
    final XsdFragment aFragment = LOCATOR.locate ("Order/Line/Quantity");
    assertEquals ("Quantity", aFragment.element ().getName ().local ());
    assertFalse (aFragment.reference ());
    assertEquals ("Order.Line.Quantity", aFragment.getFileNameBase ());

    // The child of the base type of an extension
    assertEquals ("ID", LOCATOR.locate ("Order/ID").element ().getName ().local ());
  }

  @Test
  public void testReferencePath ()
  {
    final XsdFragment aNote = LOCATOR.locate ("/Order/Note/");
    assertTrue (aNote.reference ());
    assertEquals (0, aNote.minOccurs ());
    assertEquals (XsdConstants.UNBOUNDED, aNote.maxOccurs ());

    final XsdFragment aAddress = LOCATOR.locate ("Order/{urn:test:other}Address");
    assertTrue (aAddress.reference ());
    assertEquals ("urn:test:other", aAddress.element ().getName ().space ());
    assertEquals ("Order.Address", aAddress.getFileNameBase ());
  }

  @Test
  public void testClarkNotation ()
  {
    assertEquals ("Address", LOCATOR.locate ("{urn:test:other}Address").element ().getName ().local ());
  }

  @Test
  public void testErrors ()
  {
    for (final String sPath : new String [] { "", "/", "Unknown", "Order/Unknown", "Note/Anything", "{urn:wrong}Order" })
      try
      {
        LOCATOR.locate (sPath);
        fail ("Path '" + sPath + "' should not be found");
      }
      catch (final IllegalArgumentException ex)
      {
        // expected
      }
  }

  @Test
  public void testType ()
  {
    final XsdFragment aType = LOCATOR.locateType ("LineType");
    assertNull (aType.element ());
    assertEquals ("LineType", aType.type ().getName ().local ());
    assertTrue (aType.typePath ());
    assertEquals ("type.LineType", aType.getFileNameBase ());
    assertEquals ("FolderType", LOCATOR.locateType ("{urn:test:main}FolderType").type ().getName ().local ());

    // A child element of a type: an element fragment
    final XsdFragment aQuantity = LOCATOR.locateType ("LineType/Quantity");
    assertNull (aQuantity.type ());
    assertEquals ("Quantity", aQuantity.element ().getName ().local ());
    assertEquals ("type.LineType.Quantity", aQuantity.getFileNameBase ());

    // The child of the base type of an extension, and a reference
    assertEquals ("ID", LOCATOR.locateType ("OrderType/ID").element ().getName ().local ());
    final XsdFragment aNote = LOCATOR.locateType ("OrderType/Note");
    assertTrue (aNote.reference ());
    assertEquals (XsdConstants.UNBOUNDED, aNote.maxOccurs ());
  }

  @Test
  public void testTypeErrors ()
  {
    // CodeType is a simple type, Order an element, xs:string a built-in type
    for (final String sPath : new String [] { "", "Unknown", "CodeType", "Order", "string", "LineType/Unknown" })
      try
      {
        LOCATOR.locateType (sPath);
        fail ("Type path '" + sPath + "' should not be found");
      }
      catch (final IllegalArgumentException ex)
      {
        // expected
      }
  }

  @Test
  public void testAllGlobalTypeFragments ()
  {
    // CodeType is a simple type and is skipped, the anonymous type of Address has no name
    final ICommonsList <XsdFragment> aFragments = LOCATOR.getAllGlobalTypeFragments ();
    assertEquals ("[type.AmountType, type.BaseType, type.FolderType, type.LineType, type.MiscType, type.OrderType, type.TextType]",
                  aFragments.getAllMapped (XsdFragment::getFileNameBase).toString ());
  }

  @Test
  public void testAllGlobalFragments ()
  {
    // Note has a simple type and is skipped
    final ICommonsList <XsdFragment> aFragments = LOCATOR.getAllGlobalFragments ();
    assertEquals ("[Address, Folder, Misc, Order]",
                  aFragments.getAllMapped (x -> x.element ().getName ().local ()).getSortedInline (String::compareTo).toString ());
  }
}
