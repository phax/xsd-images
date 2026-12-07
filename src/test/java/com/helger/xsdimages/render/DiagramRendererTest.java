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
import static org.junit.Assert.assertTrue;

import java.awt.image.BufferedImage;

import org.junit.Test;

import com.helger.xml.microdom.IMicroElement;
import com.helger.xsdimages.diagram.DiagramBuilder;
import com.helger.xsdimages.diagram.DiagramNode;
import com.helger.xsdimages.diagram.EDiagramVariant;
import com.helger.xsdimages.render.png.PngDiagramWriter;
import com.helger.xsdimages.render.svg.SvgDiagramWriter;
import com.helger.xsdimages.schema.FragmentLocator;
import com.helger.xsdimages.schema.TestSchemas;

/**
 * Test class for class {@link DiagramRenderer}, with the PNG and SVG output of all variants.
 *
 * @author Philip Helger
 */
public final class DiagramRendererTest
{
  private static final FragmentLocator LOCATOR = new FragmentLocator (TestSchemas.compileMain ());

  @Test
  public void testRenderAllVariants ()
  {
    final DiagramRenderer aRenderer = new DiagramRenderer (new DiagramStyle (DiagramStyle.DEFAULT_BACKGROUND));
    final PngDiagramWriter aPngWriter = new PngDiagramWriter (aRenderer);
    final SvgDiagramWriter aSvgWriter = new SvgDiagramWriter (aRenderer);
    for (final EDiagramVariant eVariant : EDiagramVariant.values ())
      for (final String sPath : new String [] { "Order", "Folder", "Order/Line/Quantity" })
      {
        final DiagramNode aRoot = new DiagramBuilder (LOCATOR, eVariant.getOptions (3)).build (LOCATOR.locate (sPath));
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
}
