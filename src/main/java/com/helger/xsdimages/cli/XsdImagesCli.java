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

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.CommonsHashSet;
import com.helger.collection.commons.CommonsLinkedHashSet;
import com.helger.collection.commons.ICommonsList;
import com.helger.collection.commons.ICommonsOrderedSet;
import com.helger.collection.commons.ICommonsSet;
import com.helger.phoxtrot.xpath.context.EXsdVersion;
import com.helger.phoxtrot.xsd.XsdCompileOptions;
import com.helger.phoxtrot.xsd.XsdFileAccess;
import com.helger.phoxtrot.xsd.XsdInvalidException;
import com.helger.phoxtrot.xsd.XsdSchema;
import com.helger.phoxtrot.xsd.XsdSchemaView;
import com.helger.phoxtrot.xsd.XsdUnsupportedException;
import com.helger.xsdimages.ControlCharHelper;
import com.helger.xsdimages.XsdImagesVersion;
import com.helger.xsdimages.diagram.DiagramBuilder;
import com.helger.xsdimages.diagram.DiagramNode;
import com.helger.xsdimages.diagram.DiagramTooLargeException;
import com.helger.xsdimages.diagram.EDiagramVariant;
import com.helger.xsdimages.render.DiagramRenderer;
import com.helger.xsdimages.render.DiagramStyle;
import com.helger.xsdimages.render.EImageFormat;
import com.helger.xsdimages.render.png.PngDiagramWriter;
import com.helger.xsdimages.render.svg.SvgDiagramWriter;
import com.helger.xsdimages.schema.FragmentLocator;
import com.helger.xsdimages.schema.XsdFragment;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;
import picocli.CommandLine;

/**
 * Command line client: renders PNG or SVG diagrams of XML Schema element fragments.
 *
 * @author Philip Helger
 */
@Command (name = "xsd-images",
          mixinStandardHelpOptions = true,
          versionProvider = XsdImagesCli.VersionProvider.class,
          sortOptions = false,
          description = "Render PNG or SVG diagrams of XML Schema element and type fragments. The first XSD file is the entry document, " +
                        "xs:import and xs:include are followed for local files.")
@NotThreadSafe
public final class XsdImagesCli implements Callable <Integer>
{
  /** Exit code: success */
  public static final int EXIT_OK = 0;
  /** Exit code: the schema is invalid or an element path was not found */
  public static final int EXIT_FAILURE = 1;
  /** Exit code: invalid command line */
  public static final int EXIT_USAGE = CommandLine.ExitCode.USAGE;
  /** Exit code: technical error (I/O, unreadable input, a PNG image too large) */
  public static final int EXIT_ERROR = 3;

  /** The default number of element levels of the expanded variants. */
  public static final int DEFAULT_DEPTH = 3;
  /** The default scale factor. */
  public static final float DEFAULT_SCALE = 2f;

  /**
   * Provides the version for <code>--version</code>.
   */
  public static final class VersionProvider implements CommandLine.IVersionProvider
  {
    /** Create a new version provider. Called by picocli. */
    public VersionProvider ()
    {}

    @NonNull
    public String [] getVersion ()
    {
      return new String [] { "xsd-images " + XsdImagesVersion.BUILD_VERSION };
    }
  }

  @Spec
  CommandSpec m_aSpec;

  @Parameters (arity = "1..*", paramLabel = "XSD", description = "The XML Schema files; the first is the entry document.")
  List <File> m_aXsdFiles;

  @Option (names = { "-e", "--element" },
           paramLabel = "PATH",
           description = "Element path of a fragment to render, e.g. 'Invoice' or 'Invoice/Delivery/Address'. " +
                         "A name is a local name or '{namespace}local'. Repeatable.")
  List <String> m_aElementPaths = new CommonsArrayList <> ();

  @Option (names = { "-t", "--type" },
           paramLabel = "PATH",
           description = "Path of a fragment that starts with a named complex type, e.g. 'AddressType' or " +
                         "'AddressType/Street'. File names get the prefix '" +
                         XsdFragment.TYPE_FILE_NAME_PREFIX +
                         "'. Repeatable.")
  List <String> m_aTypePaths = new CommonsArrayList <> ();

  @Option (names = { "-a", "--all" }, description = "Render every global element with child elements or attributes.")
  boolean m_bAll;

  @Option (names = "--all-types", description = "Render every named complex type with child elements or attributes.")
  boolean m_bAllTypes;

  @Option (names = "--variant",
           paramLabel = "VARIANT",
           split = ",",
           description = "Image variants: collapsed, expanded, attributes, types, full. " +
                         "Comma separated or repeatable. Default: collapsed,expanded,attributes,types.")
  List <String> m_aVariants = new CommonsArrayList <> ();

  @Option (names = { "-f", "--format" },
           paramLabel = "FORMAT",
           split = ",",
           description = "Image formats: png, svg. Comma separated or repeatable. Default: png.")
  List <String> m_aFormats = new CommonsArrayList <> ();

  @Option (names = { "-d", "--depth" },
           paramLabel = "N",
           description = "Number of element levels the expanded and full variants show expanded. Default: " +
                         DEFAULT_DEPTH +
                         ".")
  int m_nDepth = DEFAULT_DEPTH;

  @Option (names = { "-o", "--output-dir" },
           paramLabel = "DIR",
           description = "Directory to write the image files to; created if missing. Default: current directory.")
  File m_aOutputDir = new File (".");

  @Option (names = { "-s", "--scale" },
           paramLabel = "FACTOR",
           description = "Scale factor of the PNG images; SVG images have their natural size. Default: " +
                         DEFAULT_SCALE +
                         ".")
  float m_fScale = DEFAULT_SCALE;

  @Option (names = "--max-nodes",
           paramLabel = "N",
           description = "Maximum number of nodes (boxes) of one diagram; larger diagrams are skipped with an error. Default: " +
                         DiagramBuilder.DEFAULT_MAX_NODES +
                         ".")
  int m_nMaxNodes = DiagramBuilder.DEFAULT_MAX_NODES;

  @Option (names = "--max-pixels",
           paramLabel = "N",
           description = "Maximum number of pixels (width x height) of a PNG image; larger ones are skipped with an error. " +
                         "Default: as many as fit into half of the maximum Java heap.")
  long m_nMaxPixels = -1;

  @Option (names = "--background",
           paramLabel = "RRGGBB",
           description = "Background colour as hex RGB. Default: E6F0FA (light blue).")
  String m_sBackground = "E6F0FA";

  @Option (names = "--xsd-version", paramLabel = "VERSION", description = "XSD version: 1.0 or 1.1. Default: 1.0.")
  String m_sXsdVersion = "1.0";

  /** Constructor. Called by {@link #createCommandLine()}. */
  public XsdImagesCli ()
  {}

  /**
   * @return The message with control characters made visible: messages may contain values from the
   *         schema, which must not reach the terminal as escape sequences.
   */
  @NonNull
  private static String _safe (@Nullable final String sMessage)
  {
    return ControlCharHelper.getEscaped (String.valueOf (sMessage), true);
  }

  private int _usage (@NonNull final String sMessage)
  {
    m_aSpec.commandLine ().getErr ().println (_safe ("Error: " + sMessage));
    return EXIT_USAGE;
  }

  /**
   * @return The base name, with a numeric suffix if it was already used. The file extension is
   *         appended per format.
   */
  @NonNull
  private static String _getUniqueBaseName (@NonNull final ICommonsSet <String> aUsed, @NonNull final String sBase)
  {
    String ret = sBase;
    int n = 2;
    while (!aUsed.add (ret))
      ret = sBase + "-" + n++;
    return ret;
  }

  public Integer call () throws IOException
  {
    final PrintWriter aOut = m_aSpec.commandLine ().getOut ();
    final PrintWriter aErr = m_aSpec.commandLine ().getErr ();

    // Check the command line
    if (m_aElementPaths.isEmpty () && m_aTypePaths.isEmpty () && !m_bAll && !m_bAllTypes)
      return Integer.valueOf (_usage ("Provide at least one --element, --type, --all or --all-types"));
    final ICommonsOrderedSet <EDiagramVariant> aVariants = new CommonsLinkedHashSet <> ();
    for (final String sVariant : m_aVariants)
    {
      final EDiagramVariant eVariant = EDiagramVariant.getFromIDOrNull (sVariant.trim ());
      if (eVariant == null)
        return Integer.valueOf (_usage ("Unknown variant '" + sVariant + "'"));
      aVariants.add (eVariant);
    }
    if (aVariants.isEmpty ())
      aVariants.addAll (EDiagramVariant.COLLAPSED, EDiagramVariant.EXPANDED, EDiagramVariant.ATTRIBUTES, EDiagramVariant.TYPES);
    final ICommonsOrderedSet <EImageFormat> aFormats = new CommonsLinkedHashSet <> ();
    for (final String sFormat : m_aFormats)
    {
      final EImageFormat eFormat = EImageFormat.getFromIDOrNull (sFormat.trim ());
      if (eFormat == null)
        return Integer.valueOf (_usage ("Unknown format '" + sFormat + "'"));
      aFormats.add (eFormat);
    }
    if (aFormats.isEmpty ())
      aFormats.add (EImageFormat.PNG);
    if (m_nDepth < 1)
      return Integer.valueOf (_usage ("The depth must be at least 1"));
    if (!(m_fScale > 0 && m_fScale <= 10))
      return Integer.valueOf (_usage ("The scale must be > 0 and <= 10"));
    if (m_nMaxNodes < 1)
      return Integer.valueOf (_usage ("The maximum number of nodes must be > 0"));
    if (m_nMaxPixels == 0 || m_nMaxPixels < -1)
      return Integer.valueOf (_usage ("The maximum number of pixels must be > 0"));
    final Color aBackground;
    if (!m_sBackground.matches ("[0-9a-fA-F]{6}"))
      return Integer.valueOf (_usage ("The background must be 6 hex digits, e.g. E6F0FA"));
    aBackground = new Color (Integer.parseInt (m_sBackground, 16));
    final EXsdVersion eXsdVersion = switch (m_sXsdVersion)
    {
      case "1.0" -> EXsdVersion.V10;
      case "1.1" -> EXsdVersion.V11;
      default -> null;
    };
    if (eXsdVersion == null)
      return Integer.valueOf (_usage ("The XSD version must be 1.0 or 1.1"));

    // Compile the schema, following imports and includes of local files
    final ICommonsList <Path> aPaths = new CommonsArrayList <> ();
    for (final File aFile : m_aXsdFiles)
    {
      if (!aFile.isFile ())
      {
        aErr.println (_safe ("Error: the XSD file '" + aFile + "' does not exist"));
        return Integer.valueOf (EXIT_ERROR);
      }
      aPaths.add (aFile.toPath ());
    }
    // The secure settings are set explicitly instead of relying on the phoxtrot defaults: local files
    // only, never the network, and no documentation (it is not shown anyway). External entities and
    // the external DTD cannot be configured here - phoxtrot never loads them.
    final XsdCompileOptions aCompileOptions = new XsdCompileOptions ().setFileAccess (XsdFileAccess.LOCAL_FILES)
                                                                      .setKeepDocumentation (false);
    final XsdSchema aSchema;
    try
    {
      aSchema = XsdSchema.compileFiles (aPaths, eXsdVersion, aCompileOptions);
    }
    catch (final XsdInvalidException | XsdUnsupportedException ex)
    {
      aErr.println (_safe ("Error: failed to compile the schema: " + ex.getMessage ()));
      return Integer.valueOf (EXIT_FAILURE);
    }
    final XsdSchemaView aView = aSchema.getView ();
    final ICommonsList <String> aUnresolved = aView.getAllUnresolved ();
    if (aUnresolved.isNotEmpty ())
      aErr.println (_safe ("Warning: unresolved schema components: " + aUnresolved));

    // Find the fragments
    final FragmentLocator aLocator = new FragmentLocator (aView);
    final ICommonsList <XsdFragment> aFragments = new CommonsArrayList <> ();
    if (m_bAll)
      aFragments.addAll (aLocator.getAllGlobalFragments ());
    if (m_bAllTypes)
      aFragments.addAll (aLocator.getAllGlobalTypeFragments ());
    try
    {
      for (final String sPath : m_aElementPaths)
        aFragments.add (aLocator.locate (sPath));
      for (final String sPath : m_aTypePaths)
        aFragments.add (aLocator.locateType (sPath));
    }
    catch (final IllegalArgumentException ex)
    {
      aErr.println (_safe ("Error: " + ex.getMessage ()));
      return Integer.valueOf (EXIT_FAILURE);
    }

    // Render
    Files.createDirectories (m_aOutputDir.toPath ());
    final DiagramRenderer aRenderer = new DiagramRenderer (new DiagramStyle (aBackground));
    final PngDiagramWriter aPngWriter = m_nMaxPixels > 0 ? new PngDiagramWriter (aRenderer, m_nMaxPixels)
                                                         : new PngDiagramWriter (aRenderer);
    final SvgDiagramWriter aSvgWriter = new SvgDiagramWriter (aRenderer);
    final ICommonsSet <String> aUsedNames = new CommonsHashSet <> ();
    int nSkipped = 0;
    for (final XsdFragment aFragment : aFragments)
      for (final EDiagramVariant eVariant : aVariants)
      {
        final String sBaseName = _getUniqueBaseName (aUsedNames,
                                                     aFragment.getFileNameBase () + "-" + eVariant.getID ());
        final DiagramNode aRoot;
        try
        {
          aRoot = new DiagramBuilder (aLocator, eVariant.getOptions (m_nDepth), m_nMaxNodes).build (aFragment);
        }
        catch (final DiagramTooLargeException ex)
        {
          // Skip all formats of this diagram, the others may well fit
          aErr.println (_safe ("Error: skipped " + sBaseName + ": " + ex.getMessage ()));
          nSkipped += aFormats.size ();
          continue;
        }
        for (final EImageFormat eFormat : aFormats)
        {
          final File aFile = new File (m_aOutputDir, sBaseName + "." + eFormat.getFileExtension ());
          try
          {
            switch (eFormat)
            {
              case PNG -> aPngWriter.write (aRoot, m_fScale, aFile);
              case SVG -> aSvgWriter.write (aRoot, aFile);
            }
            aOut.println ("Wrote " + aFile.getPath ());
          }
          catch (final DiagramTooLargeException ex)
          {
            // Skip this one image, the others may well fit
            aErr.println (_safe ("Error: skipped " + aFile.getPath () + ": " + ex.getMessage ()));
            nSkipped++;
          }
        }
      }
    aOut.flush ();
    if (nSkipped > 0)
    {
      aErr.println (_safe ("Error: " + nSkipped + " image(s) were too large and were not written"));
      return Integer.valueOf (EXIT_ERROR);
    }
    return Integer.valueOf (EXIT_OK);
  }

  /**
   * Create the picocli command line of this client. Used by {@link #main(String[])} and by tests
   * that run the client in-process.
   *
   * @return A new command line, with technical errors mapped to {@link #EXIT_ERROR}. Never
   *         <code>null</code>.
   */
  @NonNull
  public static CommandLine createCommandLine ()
  {
    final CommandLine ret = new CommandLine (new XsdImagesCli ());
    ret.setExecutionExceptionHandler ( (ex, aCmd, aParseResult) -> {
      aCmd.getErr ().println (_safe ("Error: " + ex.getMessage ()));
      return EXIT_ERROR;
    });
    return ret;
  }

  /**
   * Entry point of the command line tool. Exits the JVM with one of the <code>EXIT_*</code> codes.
   *
   * @param aArgs
   *        The command line arguments.
   */
  public static void main (final String [] aArgs)
  {
    // Rendering needs no display
    System.setProperty ("java.awt.headless", "true");
    System.exit (createCommandLine ().execute (aArgs));
  }
}
