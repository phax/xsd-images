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
package com.helger.xsdimages.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.awt.image.BufferedImage;

import org.junit.Test;

import com.helger.xml.microdom.IMicroElement;
import com.helger.xsdimages.diagram.DiagramBuilder;
import com.helger.xsdimages.diagram.DiagramNode;
import com.helger.xsdimages.diagram.EDiagramVariant;
import com.helger.xsdimages.render.png.DiagramTooLargeException;
import com.helger.xsdimages.render.png.PngDiagramWriter;
import com.helger.xsdimages.render.svg.SvgDiagramWriter;
import com.helger.xsdimages.schema.FragmentLocator;
import com.helger.xsdimages.schema.TestSchemas;
import com.helger.xsdimages.schema.XsdFragment;

/**
 * Test class for class {@link DiagramRenderer}, with the PNG and SVG output of all variants.
 *
 * @author Philip Helger
 */
public final class DiagramRendererTest
{
  private static final FragmentLocator LOCATOR = new FragmentLocator (TestSchemas.compileMain ());

  @Test
  public void testRenderAllVariants () throws DiagramTooLargeException
  {
    final DiagramRenderer aRenderer = new DiagramRenderer (new DiagramStyle (DiagramStyle.DEFAULT_BACKGROUND));
    final PngDiagramWriter aPngWriter = new PngDiagramWriter (aRenderer);
    final SvgDiagramWriter aSvgWriter = new SvgDiagramWriter (aRenderer);
    for (final EDiagramVariant eVariant : EDiagramVariant.values ())
      for (final XsdFragment aFragment : new XsdFragment [] { LOCATOR.locate ("Order"),
                                                              LOCATOR.locate ("Folder"),
                                                              LOCATOR.locate ("Order/Line/Quantity"),
                                                              LOCATOR.locateType ("OrderType"),
                                                              LOCATOR.locateType ("BaseType"),
                                                              LOCATOR.locate ("Misc"),
                                                              LOCATOR.locateType ("AmountType") })
      {
        final DiagramNode aRoot = new DiagramBuilder (LOCATOR, eVariant.getOptions (3)).build (aFragment);
        final DiagramGeometry aGeo = aRenderer.layout (aRoot);
        assertTrue (aGeo.getImageWidth () > 2 * aGeo.getMargin ());
        assertTrue (aGeo.getImageHeight () > 2 * aGeo.getMargin ());

        final BufferedImage aImage = aPngWriter.render (aRoot, 1.5f);
        assertEquals ((int) Math.ceil (aGeo.getImageWidth () * 1.5), aImage.getWidth ());
        assertEquals ((int) Math.ceil (aGeo.getImageHeight () * 1.5), aImage.getHeight ());
        // The background colour is used at the corner
        assertEquals (DiagramStyle.DEFAULT_BACKGROUND.getRGB (), aImage.getRGB (0, 0));

        // The SVG has the unscaled size
        final IMicroElement eSvg = aSvgWriter.render (aRoot).getDocumentElement ();
        assertEquals ("svg", eSvg.getTagName ());
        assertEquals (aGeo.getImageWidth (), Double.parseDouble (eSvg.getAttributeValue ("width")), 0.01);
        assertTrue (eSvg.getAllChildElements ().getLastOrNull ().getChildElementCount () > 3);
      }
  }

  @Test
  public void testTooLarge () throws DiagramTooLargeException
  {
    final DiagramRenderer aRenderer = new DiagramRenderer (new DiagramStyle (DiagramStyle.DEFAULT_BACKGROUND));
    final DiagramNode aRoot = new DiagramBuilder (LOCATOR, EDiagramVariant.FULL.getOptions (3)).build (LOCATOR.locate ("Order"));
    final DiagramGeometry aGeo = aRenderer.layout (aRoot);
    final long nPixels = (long) Math.ceil (aGeo.getImageWidth ()) * (long) Math.ceil (aGeo.getImageHeight ());

    // Exactly at the limit is fine
    assertNotNull (new PngDiagramWriter (aRenderer, nPixels).render (aRoot, 1f));
    try
    {
      new PngDiagramWriter (aRenderer, nPixels - 1).render (aRoot, 1f);
      fail ("Image should be too large");
    }
    catch (final DiagramTooLargeException ex)
    {
      assertTrue (ex.getMessage ().contains ("use SVG"));
    }
    // The default allows far more than a test diagram
    assertTrue (PngDiagramWriter.getDefaultMaxPixels () > nPixels);
  }
}
