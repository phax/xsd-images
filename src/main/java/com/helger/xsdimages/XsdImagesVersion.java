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

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

import com.helger.annotation.concurrent.Immutable;

/**
 * The version of this project, read from the Maven filtered <code>xsd-images-version.properties</code>.
 *
 * @author Philip Helger
 */
@Immutable
public final class XsdImagesVersion
{
  /** The fallback if the properties file is missing (e.g. when running from an IDE without filtering). */
  private static final String UNKNOWN = "undefined";

  /** The project version, e.g. <code>1.0.0-SNAPSHOT</code>. */
  public static final String BUILD_VERSION;
  /** The build timestamp. */
  public static final String BUILD_TIMESTAMP;

  static
  {
    final Properties aProps = new Properties ();
    try (final InputStream aIS = XsdImagesVersion.class.getResourceAsStream ("/xsd-images-version.properties"))
    {
      if (aIS != null)
        aProps.load (aIS);
    }
    catch (final IOException ex)
    {
      throw new UncheckedIOException ("Failed to read the version properties", ex);
    }
    BUILD_VERSION = aProps.getProperty ("version", UNKNOWN);
    BUILD_TIMESTAMP = aProps.getProperty ("timestamp", UNKNOWN);
  }

  private XsdImagesVersion ()
  {}
}
