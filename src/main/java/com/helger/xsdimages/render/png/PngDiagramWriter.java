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
package com.helger.xsdimages.render.png;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.Immutable;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.xsdimages.diagram.DiagramNode;
import com.helger.xsdimages.diagram.DiagramTooLargeException;
import com.helger.xsdimages.render.DiagramGeometry;
import com.helger.xsdimages.render.DiagramRenderer;
import com.helger.xsdimages.render.DiagramStyle;

/**
 * Renders diagrams as raster images and writes them as PNG files.
 *
 * @author Philip Helger
 */
@Immutable
public final class PngDiagramWriter
{
  /** The bytes per pixel of the image in memory (RGB packed into an int). */
  private static final int BYTES_PER_PIXEL = 4;

  private final DiagramRenderer m_aRenderer;
  private final long m_nMaxPixels;

  /**
   * Constructor with the maximum image size from {@link #getDefaultMaxPixels()}.
   *
   * @param aRenderer
   *        The renderer to lay out and draw with. May not be <code>null</code>.
   */
  public PngDiagramWriter (@NonNull final DiagramRenderer aRenderer)
  {
    this (aRenderer, getDefaultMaxPixels ());
  }

  /**
   * Constructor.
   *
   * @param aRenderer
   *        The renderer to lay out and draw with. May not be <code>null</code>.
   * @param nMaxPixels
   *        The maximum number of pixels of an image (width &times; height). Must be &gt; 0.
   */
  public PngDiagramWriter (@NonNull final DiagramRenderer aRenderer, final long nMaxPixels)
  {
    ValueEnforcer.notNull (aRenderer, "Renderer");
    ValueEnforcer.isGT0 (nMaxPixels, "MaxPixels");
    m_aRenderer = aRenderer;
    m_nMaxPixels = nMaxPixels;
  }

  /**
   * @return The default maximum number of pixels of an image: the image may take at most half of
   *         the maximum heap, and its pixels must fit into one Java array.
   */
  public static long getDefaultMaxPixels ()
  {
    return Math.min (Runtime.getRuntime ().maxMemory () / 2 / BYTES_PER_PIXEL, Integer.MAX_VALUE - 8);
  }

  /**
   * Lay out and draw a diagram as raster image.
   *
   * @param aRoot
   *        The root node. May not be <code>null</code>.
   * @param fScale
   *        The scale factor, e.g. 2 for high resolution images. Must be &gt; 0.
   * @return The image. Never <code>null</code>.
   * @throws DiagramTooLargeException
   *         if the image would have more than the maximum number of pixels
   */
  @NonNull
  public BufferedImage render (@NonNull final DiagramNode aRoot, final float fScale) throws DiagramTooLargeException
  {
    ValueEnforcer.notNull (aRoot, "Root");
    ValueEnforcer.isTrue (fScale > 0, "Scale must be positive");
    final DiagramGeometry aGeo = m_aRenderer.layout (aRoot);
    final long nWidth = (long) Math.ceil (aGeo.getImageWidth () * fScale);
    final long nHeight = (long) Math.ceil (aGeo.getImageHeight () * fScale);
    // Checked before allocating, so that a huge diagram fails cleanly instead of running out of memory
    if (nWidth * nHeight > m_nMaxPixels)
      throw new DiagramTooLargeException ("The image would be " +
                                          nWidth +
                                          " x " +
                                          nHeight +
                                          " pixels, more than the maximum of " +
                                          m_nMaxPixels +
                                          " pixels - use SVG, a lower depth or a lower scale");
    final BufferedImage ret = new BufferedImage ((int) nWidth, (int) nHeight, BufferedImage.TYPE_INT_RGB);
    final Graphics2D g = ret.createGraphics ();
    try
    {
      DiagramStyle.applyRenderingHints (g);
      g.setColor (m_aRenderer.getStyle ().getBackground ());
      g.fillRect (0, 0, ret.getWidth (), ret.getHeight ());
      g.scale (fScale, fScale);
      g.translate (aGeo.getMargin (), aGeo.getMargin ());
      m_aRenderer.draw (aGeo, new Graphics2DCanvas (g));
    }
    finally
    {
      g.dispose ();
    }
    return ret;
  }

  /**
   * Lay out and draw a diagram and write it as PNG file.
   *
   * @param aRoot
   *        The root node. May not be <code>null</code>.
   * @param fScale
   *        The scale factor. Must be &gt; 0.
   * @param aFile
   *        The PNG file to write. May not be <code>null</code>.
   * @throws DiagramTooLargeException
   *         if the image would have more than the maximum number of pixels; nothing is written
   * @throws IOException
   *         if writing fails
   */
  public void write (@NonNull final DiagramNode aRoot, final float fScale, @NonNull final File aFile) throws IOException
  {
    ValueEnforcer.notNull (aFile, "File");
    final BufferedImage aImage = render (aRoot, fScale);
    if (!ImageIO.write (aImage, "png", aFile))
      throw new IOException ("No PNG writer available");
  }
}
