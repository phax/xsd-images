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

import com.helger.annotation.concurrent.Immutable;
import com.helger.base.version.BuildVersionInfo;

/**
 * The version of this project, read from the Maven filtered <code>xsd-images-version.properties</code>.
 *
 * @author Philip Helger
 */
@Immutable
public final class XsdImagesVersion
{
  /** The project version, e.g. <code>1.0.0-SNAPSHOT</code>. */
  public static final String BUILD_VERSION;
  /** The build timestamp. */
  public static final String BUILD_TIMESTAMP;

  static
  {
    final BuildVersionInfo aInfo = BuildVersionInfo.readFromClassPath (XsdImagesVersion.class,
                                                                       "xsd-images-version.properties");
    BUILD_VERSION = aInfo.getVersion ();
    BUILD_TIMESTAMP = aInfo.getTimestamp ();
  }

  private XsdImagesVersion ()
  {}
}
