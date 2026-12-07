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

import java.io.File;
import java.io.IOException;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.Immutable;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.xml.microdom.IMicroDocument;
import com.helger.xml.microdom.serialize.MicroWriter;
import com.helger.xsdimages.diagram.DiagramNode;
import com.helger.xsdimages.render.DiagramGeometry;
import com.helger.xsdimages.render.DiagramRenderer;

/**
 * Renders diagrams as SVG documents, at their natural size, and writes them as SVG files.
 *
 * @author Philip Helger
 */
@Immutable
public final class SvgDiagramWriter
{
  private final DiagramRenderer m_aRenderer;

  /**
   * Constructor.
   *
   * @param aRenderer
   *        The renderer to lay out and draw with. May not be <code>null</code>.
   */
  public SvgDiagramWriter (@NonNull final DiagramRenderer aRenderer)
  {
    ValueEnforcer.notNull (aRenderer, "Renderer");
    m_aRenderer = aRenderer;
  }

  /**
   * Lay out and draw a diagram as SVG document.
   *
   * @param aRoot
   *        The root node. May not be <code>null</code>.
   * @return The SVG document. Never <code>null</code>.
   */
  @NonNull
  public IMicroDocument render (@NonNull final DiagramNode aRoot)
  {
    ValueEnforcer.notNull (aRoot, "Root");
    final DiagramGeometry aGeo = m_aRenderer.layout (aRoot);
    final SvgCanvas aCanvas = new SvgCanvas (m_aRenderer.getStyle (),
                                             aGeo.getImageWidth (),
                                             aGeo.getImageHeight (),
                                             aGeo.getMargin ());
    m_aRenderer.draw (aGeo, aCanvas);
    return aCanvas.getDocument ();
  }

  /**
   * Lay out and draw a diagram and write it as SVG file in UTF-8.
   *
   * @param aRoot
   *        The root node. May not be <code>null</code>.
   * @param aFile
   *        The SVG file to write. May not be <code>null</code>.
   * @throws IOException
   *         if writing fails
   */
  public void write (@NonNull final DiagramNode aRoot, @NonNull final File aFile) throws IOException
  {
    ValueEnforcer.notNull (aFile, "File");
    final IMicroDocument aDoc = render (aRoot);
    if (MicroWriter.writeToFile (aDoc, aFile).isFailure ())
      throw new IOException ("Failed to write the SVG file '" + aFile + "'");
  }
}
