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
package com.helger.xsdimages.render.svg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;

import org.junit.Test;

import com.helger.collection.commons.ICommonsList;
import com.helger.xml.microdom.IMicroElement;
import com.helger.xsdimages.render.DiagramStyle;

/**
 * Test class for class {@link SvgCanvas}.
 *
 * @author Philip Helger
 */
public final class SvgCanvasTest
{
  @Test
  public void testNumber ()
  {
    assertEquals ("0", SvgCanvas.getNumber (0));
    assertEquals ("0", SvgCanvas.getNumber (-0.001));
    assertEquals ("16", SvgCanvas.getNumber (16));
    assertEquals ("2.5", SvgCanvas.getNumber (2.5));
    assertEquals ("3.33", SvgCanvas.getNumber (10.0 / 3));
    assertEquals ("-1.25", SvgCanvas.getNumber (-1.25));
    assertEquals ("1200", SvgCanvas.getNumber (1200));
  }

  @Test
  public void testColor ()
  {
    assertEquals ("#000000", SvgCanvas.getColor (Color.BLACK));
    assertEquals ("#e6f0fa", SvgCanvas.getColor (DiagramStyle.DEFAULT_BACKGROUND));
  }

  @Test
  public void testDocument ()
  {
    final DiagramStyle aStyle = new DiagramStyle (DiagramStyle.DEFAULT_BACKGROUND);
    final SvgCanvas aCanvas = new SvgCanvas (aStyle, 100.5, 50, 16);
    aCanvas.fill (new Rectangle2D.Double (1, 2, 3, 4), Color.WHITE);
    aCanvas.draw (new Line2D.Double (0, 0, 10, 0),
                  Color.BLACK,
                  new BasicStroke (1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float [] { 3f, 2f }, 0f));
    final Font aFont = new Font (Font.SANS_SERIF, Font.BOLD, 12);
    aCanvas.drawText ("A & B", aFont, Color.BLACK, 5, 10);

    final IMicroElement eSvg = aCanvas.getDocument ().getDocumentElement ();
    assertEquals ("svg", eSvg.getTagName ());
    assertEquals (SvgCanvas.NS_SVG, eSvg.getNamespaceURI ());
    assertEquals ("0 0 100.5 50", eSvg.getAttributeValue ("viewBox"));
    final ICommonsList <IMicroElement> aChildren = eSvg.getAllChildElements ();
    assertEquals ("#e6f0fa", aChildren.get (0).getAttributeValue ("fill"));
    final IMicroElement eGroup = aChildren.get (1);
    assertEquals ("translate(16,16)", eGroup.getAttributeValue ("transform"));

    final ICommonsList <IMicroElement> aDrawn = eGroup.getAllChildElements ();
    assertEquals (3, aDrawn.size ());
    assertEquals ("M1 2 L4 2 L4 6 L1 6 L1 2 Z", aDrawn.get (0).getAttributeValue ("d"));
    assertEquals ("#ffffff", aDrawn.get (0).getAttributeValue ("fill"));

    final IMicroElement eLine = aDrawn.get (1);
    assertEquals ("M0 0 L10 0", eLine.getAttributeValue ("d"));
    assertEquals ("none", eLine.getAttributeValue ("fill"));
    assertEquals ("3 2", eLine.getAttributeValue ("stroke-dasharray"));
    assertNull (eLine.getAttributeValue ("stroke-width"));
    assertNull (eLine.getAttributeValue ("stroke-linecap"));

    final IMicroElement eText = aDrawn.get (2);
    assertEquals ("A & B", eText.getTextContent ());
    assertEquals ("bold", eText.getAttributeValue ("font-weight"));
    assertNull (eText.getAttributeValue ("font-style"));
    assertEquals (SvgCanvas.getNumber (aStyle.getTextWidth (aFont, "A & B")), eText.getAttributeValue ("textLength"));
  }
}
