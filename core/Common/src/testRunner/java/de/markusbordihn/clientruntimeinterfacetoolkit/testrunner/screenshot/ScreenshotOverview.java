/*
 * Copyright 2026 Markus Bordihn
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
 * NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.screenshot;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.OverviewTile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestIdentity;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestOutcome;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.imageio.ImageIO;

public final class ScreenshotOverview {

  public static final String FILE_NAME = "overview.png";

  // A numbered screenshot always ends in "-NN.png", so these page names never meet a test's file.
  private static final Pattern PAGE_FILE = Pattern.compile("overview(-page\\d+)?\\.png");
  private static final String PAGE_FILE_FORMAT = "overview-page%d.png";
  private static final String PART_SEPARATOR = " · ";
  private static final String ELLIPSIS = "…";
  private static final String UNREADABLE_NOTICE = "Screenshot unreadable";

  private static final int TILES_PER_PAGE = 96;
  private static final int COLUMNS = 4;
  private static final int GAP = 12;
  private static final int TILE_WIDTH = 480;
  private static final int IMAGE_HEIGHT = 270;
  private static final int HEADER_HEIGHT = 48;
  private static final int TILE_HEIGHT = HEADER_HEIGHT + IMAGE_HEIGHT;
  private static final int ACCENT_WIDTH = 4;
  private static final int TEXT_LEFT = ACCENT_WIDTH + 10;
  private static final int TEXT_WIDTH = TILE_WIDTH - TEXT_LEFT - 10;
  private static final int TITLE_BASELINE = 21;
  private static final int SUBTITLE_BASELINE = 39;

  private static final Font TITLE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 16);
  private static final Font NAME_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 16);
  private static final Font SUBTITLE_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
  private static final Color PAGE_COLOR = new Color(0x181818);
  private static final Color HEADER_COLOR = new Color(0x101010);
  private static final Color IMAGE_BACKGROUND_COLOR = new Color(0x242424);
  private static final Color TITLE_COLOR = new Color(0xFFFFFF);
  private static final Color SUBTITLE_COLOR = new Color(0xB0B0B0);
  private static final Color PASS_COLOR = new Color(0x4CAF50);
  private static final Color FAIL_COLOR = new Color(0xE53935);
  private static final Color NEUTRAL_COLOR = new Color(0x808080);

  private static final System.Logger log = System.getLogger(ScreenshotOverview.class.getName());

  private static final Map<Path, ScreenshotOverview> OVERVIEWS_OF_RUN = new ConcurrentHashMap<>();
  private static final ExecutorService OVERVIEW_WRITER =
      Executors.newSingleThreadExecutor(ScreenshotOverview::overviewWriterThread);

  private final ScreenshotFiles screenshotFiles;
  private final List<OverviewTile> tiles = new ArrayList<>();
  private final Map<TestIdentity, TestOutcome> outcomes = new HashMap<>();

  private ScreenshotOverview(ScreenshotFiles screenshotFiles) {
    this.screenshotFiles = screenshotFiles;
  }

  static ScreenshotOverview of(ScreenshotFiles screenshotFiles) {
    return OVERVIEWS_OF_RUN.computeIfAbsent(
        screenshotFiles.directory(), directory -> new ScreenshotOverview(screenshotFiles));
  }

  private static Thread overviewWriterThread(Runnable body) {
    Thread writer = new Thread(body, "screenshot-overview-writer");
    writer.setDaemon(true);
    return writer;
  }

  private static void deletePages(Path folder) throws IOException {
    if (!Files.isDirectory(folder)) {
      return;
    }

    try (Stream<Path> files = Files.list(folder)) {
      for (Path file : files.toList()) {
        if (PAGE_FILE.matcher(file.getFileName().toString()).matches()) {
          Files.deleteIfExists(file);
        }
      }
    }
  }

  private static Path pageFile(Path folder, int pageIndex) {
    if (pageIndex == 0) {
      return folder.resolve(FILE_NAME);
    }

    return folder.resolve(String.format(Locale.ROOT, PAGE_FILE_FORMAT, pageIndex + 1));
  }

  private static BufferedImage renderPage(
      List<OverviewTile> tiles, Map<TestIdentity, TestOutcome> outcomes) {
    int columns = Math.min(COLUMNS, tiles.size());
    int rows = (tiles.size() + columns - 1) / columns;
    int width = GAP + columns * (TILE_WIDTH + GAP);
    int height = GAP + rows * (TILE_HEIGHT + GAP);
    BufferedImage page = new BufferedImage(width, height, BufferedImage.TYPE_3BYTE_BGR);
    Graphics2D graphics = page.createGraphics();
    try {
      graphics.setRenderingHint(
          RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      graphics.setColor(PAGE_COLOR);
      graphics.fillRect(0, 0, width, height);
      for (int i = 0; i < tiles.size(); i++) {
        OverviewTile tile = tiles.get(i);
        drawTile(
            graphics,
            tile,
            Optional.ofNullable(outcomes.get(tile.test())),
            GAP + (i % columns) * (TILE_WIDTH + GAP),
            GAP + (i / columns) * (TILE_HEIGHT + GAP));
      }
    } finally {
      graphics.dispose();
    }

    return page;
  }

  private static void drawTile(
      Graphics2D graphics, OverviewTile tile, Optional<TestOutcome> outcome, int left, int top) {
    graphics.setColor(HEADER_COLOR);
    graphics.fillRect(left, top, TILE_WIDTH, HEADER_HEIGHT);
    graphics.setColor(outcome.map(ScreenshotOverview::accentColor).orElse(NEUTRAL_COLOR));
    graphics.fillRect(left, top, ACCENT_WIDTH, HEADER_HEIGHT);
    drawTitle(graphics, tile.test(), left + TEXT_LEFT, top + TITLE_BASELINE);
    graphics.setFont(SUBTITLE_FONT);
    graphics.setColor(SUBTITLE_COLOR);
    graphics.drawString(
        fitted(graphics.getFontMetrics(), subtitle(tile, outcome), TEXT_WIDTH),
        left + TEXT_LEFT,
        top + SUBTITLE_BASELINE);
    graphics.setColor(IMAGE_BACKGROUND_COLOR);
    graphics.fillRect(left, top + HEADER_HEIGHT, TILE_WIDTH, IMAGE_HEIGHT);
    drawScreenshot(graphics, tile.file(), left, top + HEADER_HEIGHT);
  }

  private static Color accentColor(TestOutcome outcome) {
    return switch (outcome) {
      case PASS -> PASS_COLOR;
      case FAIL -> FAIL_COLOR;
      case SKIP -> NEUTRAL_COLOR;
    };
  }

  private static void drawTitle(Graphics2D graphics, TestIdentity test, int left, int baseline) {
    String boldPart = test.testClass().isBlank() ? test.title() : test.testClass();
    String regularPart = test.testClass().isBlank() ? "" : test.title();
    graphics.setColor(TITLE_COLOR);
    graphics.setFont(TITLE_FONT);
    FontMetrics boldMetrics = graphics.getFontMetrics();
    String fittedBoldPart = fitted(boldMetrics, boldPart, TEXT_WIDTH);
    graphics.drawString(fittedBoldPart, left, baseline);
    if (regularPart.isBlank() || !fittedBoldPart.equals(boldPart)) {
      return;
    }

    int boldWidth = boldMetrics.stringWidth(fittedBoldPart);
    graphics.setFont(NAME_FONT);
    graphics.drawString(
        fitted(graphics.getFontMetrics(), PART_SEPARATOR + regularPart, TEXT_WIDTH - boldWidth),
        left + boldWidth,
        baseline);
  }

  private static String subtitle(OverviewTile tile, Optional<TestOutcome> outcome) {
    return Stream.of(
            outcome.map(TestOutcome::name),
            tile.suiteName(),
            Optional.of(tile.file().getFileName().toString()))
        .flatMap(Optional::stream)
        .filter(part -> !part.isBlank())
        .reduce((first, second) -> first + PART_SEPARATOR + second)
        .orElse("");
  }

  private static String fitted(FontMetrics metrics, String text, int maximumWidth) {
    if (metrics.stringWidth(text) <= maximumWidth) {
      return text;
    }

    String shortened = text;
    while (!shortened.isEmpty() && metrics.stringWidth(shortened + ELLIPSIS) > maximumWidth) {
      shortened = shortened.substring(0, shortened.length() - 1);
    }

    return shortened + ELLIPSIS;
  }

  private static Optional<BufferedImage> readImage(Path file) {
    try {
      return Optional.ofNullable(ImageIO.read(file.toFile()));
    } catch (IOException e) {
      return Optional.empty();
    }
  }

  private static void drawScreenshot(Graphics2D graphics, Path file, int left, int top) {
    Optional<BufferedImage> readImage = readImage(file);
    if (readImage.isEmpty()) {
      graphics.setFont(SUBTITLE_FONT);
      graphics.setColor(SUBTITLE_COLOR);
      graphics.drawString(UNREADABLE_NOTICE, left + TEXT_LEFT, top + HEADER_HEIGHT);
      return;
    }

    BufferedImage image = readImage.get();
    double scale =
        Math.min((double) TILE_WIDTH / image.getWidth(), (double) IMAGE_HEIGHT / image.getHeight());
    int width = Math.max(1, (int) Math.round(image.getWidth() * scale));
    int height = Math.max(1, (int) Math.round(image.getHeight() * scale));
    graphics.setRenderingHint(
        RenderingHints.KEY_INTERPOLATION,
        scale >= 1.0
            ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
            : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    graphics.drawImage(
        shrunkInHalvesTowards(image, width, height),
        left + (TILE_WIDTH - width) / 2,
        top + (IMAGE_HEIGHT - height) / 2,
        width,
        height,
        null);
  }

  // RenderingHints.VALUE_INTERPOLATION_BILINEAR below half size skips pixels and breaks GUI lines.
  private static BufferedImage shrunkInHalvesTowards(BufferedImage image, int width, int height) {
    BufferedImage current = image;
    while (current.getWidth() / 2 >= width && current.getHeight() / 2 >= height) {
      BufferedImage half =
          new BufferedImage(
              current.getWidth() / 2, current.getHeight() / 2, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics = half.createGraphics();
      try {
        graphics.setRenderingHint(
            RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.drawImage(current, 0, 0, half.getWidth(), half.getHeight(), null);
      } finally {
        graphics.dispose();
      }
      current = half;
    }

    return current;
  }

  private static void write(
      Path folder, List<OverviewTile> tiles, Map<TestIdentity, TestOutcome> outcomes) {
    if (tiles.isEmpty()) {
      return;
    }

    try {
      deletePages(folder);
      Files.createDirectories(folder);
      for (int pageIndex = 0; pageIndex * TILES_PER_PAGE < tiles.size(); pageIndex++) {
        List<OverviewTile> pageTiles =
            tiles.subList(
                pageIndex * TILES_PER_PAGE,
                Math.min(tiles.size(), (pageIndex + 1) * TILES_PER_PAGE));
        ImageIO.write(renderPage(pageTiles, outcomes), "png", pageFile(folder, pageIndex).toFile());
      }
    } catch (IOException | RuntimeException | LinkageError | InternalError e) {
      // Graphics2D#drawString on a JDK without fonts throws an Error; never fail a test over it.
      log.log(
          System.Logger.Level.WARNING, "Unable to write the screenshot overview in " + folder, e);
    }
  }

  public synchronized void recordScreenshot(
      TestIdentity test, Optional<String> suiteName, Path file) {
    this.tiles.add(new OverviewTile(test, suiteName, file));
  }

  public synchronized void recordOutcome(TestIdentity test, TestOutcome outcome) {
    this.outcomes.put(test, outcome);
  }

  public CompletableFuture<Void> writeClassOverview(String testClass) {
    return CompletableFuture.runAsync(
        () ->
            this.writeTiles(
                this.screenshotFiles.folderOf(TestIdentity.ofClass(testClass)),
                tile -> tile.test().testClass().equals(testClass)),
        OVERVIEW_WRITER);
  }

  public void writeRunOverview() {
    CompletableFuture.runAsync(
            () -> this.writeTiles(this.screenshotFiles.directory(), tile -> true), OVERVIEW_WRITER)
        .join();
  }

  private void writeTiles(Path folder, Predicate<OverviewTile> included) {
    List<OverviewTile> includedTiles;
    Map<TestIdentity, TestOutcome> outcomesSnapshot;
    synchronized (this) {
      includedTiles =
          this.tiles.stream()
              .filter(included)
              .filter(tile -> Files.exists(tile.file()))
              .toList();
      outcomesSnapshot = Map.copyOf(this.outcomes);
    }
    write(folder, includedTiles, outcomesSnapshot);
  }
}
