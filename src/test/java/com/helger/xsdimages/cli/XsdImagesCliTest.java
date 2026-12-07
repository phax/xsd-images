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
package com.helger.xsdimages.cli;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.util.Arrays;
import javax.imageio.ImageIO;

import org.jspecify.annotations.NonNull;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.helger.xml.microdom.IMicroDocument;
import com.helger.xml.microdom.serialize.MicroReader;
import com.helger.xsdimages.ControlCharHelper;
import com.helger.xsdimages.schema.TestSchemas;

import picocli.CommandLine;

/**
 * Test class for class {@link XsdImagesCli}, run in-process.
 *
 * @author Philip Helger
 */
public final class XsdImagesCliTest
{
  @Rule
  public final TemporaryFolder m_aTmp = new TemporaryFolder ();

  private int _run (@NonNull final String... aArgs)
  {
    return _run (new StringWriter (), aArgs);
  }

  private int _run (@NonNull final StringWriter aErr, @NonNull final String... aArgs)
  {
    final CommandLine aCmd = XsdImagesCli.createCommandLine ();
    aCmd.setOut (new PrintWriter (new StringWriter ()));
    aCmd.setErr (new PrintWriter (aErr, true));
    return aCmd.execute (aArgs);
  }

  private static boolean _containsControlChar (@NonNull final String s)
  {
    for (final char c : s.toCharArray ())
      if (c != '\n' && c != '\r' && c != '\t' && ControlCharHelper.isControlChar (c))
        return true;
    return false;
  }

  @Test
  public void testDefaultVariants () throws IOException
  {
    final File aDir = m_aTmp.newFolder ();
    assertEquals (XsdImagesCli.EXIT_OK,
                  _run (TestSchemas.MAIN_XSD.toString (), "-e", "Order", "-e", "Order/Line", "-o", aDir.getPath ()));
    final String [] aNames = aDir.list ();
    assertNotNull (aNames);
    Arrays.sort (aNames);
    assertEquals ("[Order-attributes.png, Order-collapsed.png, Order-expanded.png, Order-types.png, " +
                  "Order.Line-attributes.png, Order.Line-collapsed.png, Order.Line-expanded.png, Order.Line-types.png]",
                  Arrays.toString (aNames));
    final BufferedImage aImage = ImageIO.read (new File (aDir, "Order-collapsed.png"));
    assertNotNull (aImage);
    assertTrue (aImage.getWidth () > 100);
  }

  @Test
  public void testAllWithVariant () throws IOException
  {
    final File aDir = m_aTmp.newFolder ();
    assertEquals (XsdImagesCli.EXIT_OK,
                  _run (TestSchemas.MAIN_XSD.toString (),
                        "--all",
                        "--variant",
                        "full",
                        "--depth",
                        "5",
                        "--scale",
                        "1",
                        "--background",
                        "E8F5E9",
                        "-o",
                        aDir.getPath ()));
    final String [] aNames = aDir.list ();
    assertNotNull (aNames);
    Arrays.sort (aNames);
    assertEquals ("[Address-full.png, Folder-full.png, Misc-full.png, Order-full.png]", Arrays.toString (aNames));
    final BufferedImage aImage = ImageIO.read (new File (aDir, "Folder-full.png"));
    assertEquals (0xE8F5E9, aImage.getRGB (0, 0) & 0xFFFFFF);
  }

  @Test
  public void testFormats () throws IOException
  {
    final File aDir = m_aTmp.newFolder ();
    assertEquals (XsdImagesCli.EXIT_OK,
                  _run (TestSchemas.MAIN_XSD.toString (),
                        "-e",
                        "Folder",
                        "-e",
                        "Folder",
                        "--variant",
                        "collapsed",
                        "--format",
                        "svg,png",
                        "-o",
                        aDir.getPath ()));
    final String [] aNames = aDir.list ();
    assertNotNull (aNames);
    Arrays.sort (aNames);
    assertEquals ("[Folder-collapsed-2.png, Folder-collapsed-2.svg, Folder-collapsed.png, Folder-collapsed.svg]",
                  Arrays.toString (aNames));
    final IMicroDocument aDoc = MicroReader.readMicroXML (new File (aDir, "Folder-collapsed.svg"));
    assertNotNull (aDoc);
    assertEquals ("svg", aDoc.getDocumentElement ().getTagName ());
  }

  @Test
  public void testTypes () throws IOException
  {
    final File aDir = m_aTmp.newFolder ();
    assertEquals (XsdImagesCli.EXIT_OK,
                  _run (TestSchemas.MAIN_XSD.toString (),
                        "--all-types",
                        "-t",
                        "LineType/Quantity",
                        "-e",
                        "Folder",
                        "--variant",
                        "collapsed",
                        "-o",
                        aDir.getPath ()));
    final String [] aNames = aDir.list ();
    assertNotNull (aNames);
    Arrays.sort (aNames);
    assertEquals ("[Folder-collapsed.png, type.AmountType-collapsed.png, type.BaseType-collapsed.png, " +
                  "type.FolderType-collapsed.png, type.LineType-collapsed.png, type.LineType.Quantity-collapsed.png, " +
                  "type.MiscType-collapsed.png, type.OrderType-collapsed.png, type.TextType-collapsed.png]",
                  Arrays.toString (aNames));
  }

  @Test
  public void testTooLargeSkipped () throws IOException
  {
    final File aDir = m_aTmp.newFolder ();
    // Each PNG is larger than 1000 pixels and is skipped; the SVGs are written nevertheless
    assertEquals (XsdImagesCli.EXIT_ERROR,
                  _run (TestSchemas.MAIN_XSD.toString (),
                        "-e",
                        "Order",
                        "-e",
                        "Folder",
                        "--variant",
                        "collapsed",
                        "--format",
                        "png,svg",
                        "--max-pixels",
                        "1000",
                        "-o",
                        aDir.getPath ()));
    final String [] aNames = aDir.list ();
    assertNotNull (aNames);
    Arrays.sort (aNames);
    assertEquals ("[Folder-collapsed.svg, Order-collapsed.svg]", Arrays.toString (aNames));
  }

  @Test
  public void testXsd11 () throws IOException
  {
    final String sXsd = "src/test/resources/xsd/xsd11.xsd";
    final File aDir = m_aTmp.newFolder ();
    // A repeating element in xs:all is only allowed in XSD 1.1
    assertEquals (XsdImagesCli.EXIT_FAILURE, _run (sXsd, "-e", "Bag", "-o", aDir.getPath ()));
    assertEquals (XsdImagesCli.EXIT_OK, _run (sXsd, "-e", "Bag", "--xsd-version", "1.1", "-o", aDir.getPath ()));
    assertTrue (new File (aDir, "Bag-collapsed.png").isFile ());
  }

  @Test
  public void testMaxNodes () throws IOException
  {
    final File aDir = m_aTmp.newFolder ();
    final StringWriter aErr = new StringWriter ();
    // Order has far more than 5 nodes and is skipped in both formats; the exit code reports it
    assertEquals (XsdImagesCli.EXIT_ERROR,
                  _run (aErr,
                        TestSchemas.MAIN_XSD.toString (),
                        "-e",
                        "Order",
                        "--variant",
                        "full",
                        "--format",
                        "png,svg",
                        "--max-nodes",
                        "5",
                        "-o",
                        aDir.getPath ()));
    final String [] aNames = aDir.list ();
    assertNotNull (aNames);
    assertEquals (0, aNames.length);
    assertTrue (aErr.toString (), aErr.toString ().contains ("more than 5 nodes"));
    assertTrue (aErr.toString (), aErr.toString ().contains ("2 image(s) were too large"));
  }

  @Test
  public void testControlChars () throws IOException
  {
    final File aDir = m_aTmp.newFolder ();
    // Valid values with control characters: shown escaped in the diagram
    assertEquals (XsdImagesCli.EXIT_OK,
                  _run ("src/test/resources/xsd/controlchars.xsd",
                        "-e",
                        "Root",
                        "--variant",
                        "full",
                        "--format",
                        "svg",
                        "-o",
                        aDir.getPath ()));
    final String sSvg = Files.readString (new File (aDir, "Root-full.svg").toPath ());
    assertFalse (_containsControlChar (sSvg));
    assertTrue (sSvg.contains ("default: \\u001b[31mred"));
    assertTrue (sSvg.contains ("fixed: \\u001b]0;title\\u0007"));

    // An error message that contains a value from the schema
    final StringWriter aErr = new StringWriter ();
    assertEquals (XsdImagesCli.EXIT_FAILURE,
                  _run (aErr, "src/test/resources/xsd/controlchars-invalid.xsd", "-e", "Broken", "-o", aDir.getPath ()));
    assertTrue (aErr.toString (), aErr.toString ().contains ("\\u001b[31mnot-a-number"));
    assertFalse (_containsControlChar (aErr.toString ()));
  }

  @Test
  public void testErrors () throws IOException
  {
    final String sXsd = TestSchemas.MAIN_XSD.toString ();
    final String sDir = m_aTmp.newFolder ().getPath ();
    assertEquals (XsdImagesCli.EXIT_USAGE, _run ());
    assertEquals (XsdImagesCli.EXIT_USAGE, _run (sXsd, "-o", sDir));
    assertEquals (XsdImagesCli.EXIT_USAGE, _run (sXsd, "-e", "Order", "--variant", "nope", "-o", sDir));
    assertEquals (XsdImagesCli.EXIT_USAGE, _run (sXsd, "-e", "Order", "--format", "gif", "-o", sDir));
    assertEquals (XsdImagesCli.EXIT_USAGE, _run (sXsd, "-e", "Order", "--depth", "0", "-o", sDir));
    assertEquals (XsdImagesCli.EXIT_USAGE, _run (sXsd, "-e", "Order", "--max-pixels", "0", "-o", sDir));
    assertEquals (XsdImagesCli.EXIT_USAGE, _run (sXsd, "-e", "Order", "--max-nodes", "0", "-o", sDir));
    assertEquals (XsdImagesCli.EXIT_USAGE, _run (sXsd, "-e", "Order", "--background", "blue", "-o", sDir));
    assertEquals (XsdImagesCli.EXIT_USAGE, _run (sXsd, "-e", "Order", "--xsd-version", "2.0", "-o", sDir));
    assertEquals (XsdImagesCli.EXIT_FAILURE, _run (sXsd, "-e", "Order/Unknown", "-o", sDir));
    assertEquals (XsdImagesCli.EXIT_FAILURE, _run (sXsd, "-t", "CodeType", "-o", sDir));
    assertEquals (XsdImagesCli.EXIT_ERROR, _run ("does-not-exist.xsd", "-e", "Order", "-o", sDir));
  }
}
