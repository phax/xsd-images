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
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.Immutable;
import com.helger.phoxtrot.xpath.context.EXsdVersion;
import com.helger.phoxtrot.xsd.XsdCompileOptions;
import com.helger.phoxtrot.xsd.XsdFileAccess;
import com.helger.phoxtrot.xsd.XsdSchema;
import com.helger.phoxtrot.xsd.XsdSchemaView;

/**
 * Access to the test schemas of <code>src/test/resources/xsd</code>.
 *
 * @author Philip Helger
 */
@Immutable
final class TestSchemas
{
  /** The entry document; imports <code>other.xsd</code>. */
  static final Path MAIN_XSD = Path.of ("src/test/resources/xsd/main.xsd");

  private TestSchemas ()
  {}

  @NonNull
  static XsdSchemaView compileMain ()
  {
    try
    {
      return XsdSchema.compileFiles (List.of (MAIN_XSD),
                                     EXsdVersion.V10,
                                     new XsdCompileOptions ().setFileAccess (XsdFileAccess.LOCAL_FILES))
                      .getView ();
    }
    catch (final IOException ex)
    {
      throw new UncheckedIOException (ex);
    }
  }

  /**
   * Find the first node with the provided kind and label, depth first.
   *
   * @param aNode
   *        The node to start at.
   * @param eKind
   *        The kind to search.
   * @param sLabel
   *        The label to search.
   * @return The node or <code>null</code>.
   */
  @Nullable
  static DiagramNode findRecursive (@NonNull final DiagramNode aNode,
                                    @NonNull final ENodeKind eKind,
                                    @NonNull final String sLabel)
  {
    if (aNode.getKind () == eKind && aNode.getLabel ().equals (sLabel))
      return aNode;
    for (final DiagramNode aChild : aNode.getAllChildren ())
    {
      final DiagramNode ret = findRecursive (aChild, eKind, sLabel);
      if (ret != null)
        return ret;
    }
    return null;
  }
}
