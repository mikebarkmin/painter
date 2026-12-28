package painter.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** A copy is made of regions between lines that take no paint; white clears paint. */
class RegionTest {

  /** Left half red, right half white, a line down the middle. */
  private static final Template HALF = new Template("test", List.of(
      new Template.Area(0, 0, 0.5, 1, Template.Want.RED),
      new Template.Area(0.48, 0, 0.52, 1, Template.Want.LINE)));

  private static PaintGrid grid() {
    PaintGrid g = new PaintGrid(40, 20, 10);
    g.setTemplate(HALF);
    return g;
  }

  /** Paints the first {@code share} of the red region's cells, column by column. */
  private static void paintRed(PaintGrid g, double share) {
    int[] map = HALF.regionMap(g);
    int want = (int) Math.ceil(share * java.util.Arrays.stream(map).filter(r -> r == 0).count()), n = 0;
    for (int col = 0; col < g.cols() && n < want; col++) {
      for (int row = 0; row < g.rows() && n < want; row++) {
        if (map[row * g.cols() + col] == 0) {
          g.paint(g.centerX(col), g.centerY(row), 1, Paint.RED, 5);
          n++;
        }
      }
    }
  }

  @Test
  void onlyColouredAreasAreRegions() {
    PaintGrid g = grid();
    assertEquals(1, g.regions(), "white floor and the line are not regions");
    int[] map = HALF.regionMap(g);
    assertEquals(0, map[0], "top left is red");
    assertEquals(-1, map[19], "the line covers the red area's edge");
    assertEquals(-1, map[39], "top right is white");
    assertEquals(0, new PaintGrid(40, 20, 10).regions(), "no template, no regions");
  }

  @Test
  void aRegionIsFinishedOnceMostOfItIsRightButNeverLocks() {
    PaintGrid g = grid();
    paintRed(g, 0.8);
    assertEquals(java.util.Set.of(), g.finishedRegions(), "80% is not enough");
    paintRed(g, PaintGrid.DONE_AT);
    assertEquals(java.util.Set.of(0), g.finishedRegions());
    // still open: enemies can clean it and other colours paint over it
    double x = g.centerX(5), y = g.centerY(5);
    g.paint(x, y, 30, Paint.BLUE, 5);
    assertEquals(Paint.BLUE, g.paintAt(5, 5));
    assertEquals(java.util.Set.of(), g.finishedRegions(), "undone again");
  }

  @Test
  void theCopysLinesTakeNoPaint() {
    PaintGrid g = grid();
    assertTrue(g.isLine(19, 5) && g.isLine(20, 5));
    assertFalse(g.isLine(10, 5));
    double x = g.centerX(19), y = g.centerY(5);
    g.paint(x, y, 25, Paint.RED, 5);
    assertNull(g.paintAt(19, 5), "no paint on the line");
    assertNull(g.paintAt(20, 5));
    assertEquals(Paint.RED, g.paintAt(17, 5), "beside the line it lands");
    assertFalse(new PaintGrid(40, 20, 10).isLine(19, 5), "no copy, no lines");
  }

  @Test
  void everyShapeOfABossPictureIsOutlined() {
    for (EnemyType boss : EnemyType.values()) {
      if (boss.role != EnemyType.Role.BOSS) {
        continue;
      }
      Template copy = WavePlan.template(boss);
      PaintGrid g = new PaintGrid(160, 90, 7.2);
      g.setTemplate(copy);
      int lines = 0;
      for (int row = 1; row < g.rows() - 1; row++) {
        for (int col = 1; col < g.cols() - 1; col++) {
          lines += g.isLine(col, row) ? 1 : 0;
          // two cells side by side that want different things are never both open: a line parts them
          if (!g.isLine(col, row) && !g.isLine(col + 1, row)) {
            assertEquals(copy.wantAt(g, col, row), copy.wantAt(g, col + 1, row), boss + " at " + col + ", " + row);
          }
          if (!g.isLine(col, row) && !g.isLine(col, row + 1)) {
            assertEquals(copy.wantAt(g, col, row), copy.wantAt(g, col, row + 1), boss + " at " + col + ", " + row);
          }
        }
      }
      assertTrue(lines > 0, boss + " has outlines");
      assertEquals(copy.colours(), WavePlan.template(boss).colours());
    }
  }

  @Test
  void whiteLeavesTheFloorBare() {
    PaintGrid g = new PaintGrid(40, 20, 10);
    g.paint(g.centerX(5), g.centerY(5), 15, Paint.RED, 5);
    g.dryAll();
    double before = g.coverage();
    g.paint(g.centerX(5), g.centerY(5), 15, Paint.WHITE, 5);
    assertNull(g.paintAt(5, 5), "dry paint goes too");
    assertTrue(g.coverage() < before);
    g.paint(g.centerX(20), g.centerY(10), 15, Paint.WHITE, 5);
    assertEquals(0, g.coverage(), 1e-9, "white on bare floor stays bare");
  }

  @Test
  void focusedWhiteKeepsToTheWhiteOfTheCopy() {
    PaintGrid g = grid();
    g.paint(0, 0, 400, Paint.BLUE, 5);
    g.setFocus(Paint.WHITE);
    g.paint(0, 0, 400, Paint.WHITE, 5);
    assertNull(g.paintAt(30, 5), "the white half is cleared");
    assertEquals(Paint.BLUE, g.paintAt(5, 5), "the red region keeps its paint");
  }

  @Test
  void aBossCopyNeverMixes() {
    PaintGrid g = grid();
    g.paint(g.centerX(5), g.centerY(5), 1, Paint.YELLOW, 5);
    g.paint(g.centerX(5), g.centerY(5), 1, Paint.BLUE, 5);
    assertEquals(Paint.BLUE, g.paintAt(5, 5), "blue over yellow stays blue");
    PaintGrid plain = new PaintGrid(40, 20, 10);
    plain.paint(plain.centerX(5), plain.centerY(5), 1, Paint.YELLOW, 5);
    plain.paint(plain.centerX(5), plain.centerY(5), 1, Paint.BLUE, 5);
    assertEquals(Paint.GREEN, plain.paintAt(5, 5), "ordinary waves still mix");
  }

  @Test
  void freshPaintFlowsWithinItsRegionUntilItDries() {
    PaintGrid g = grid();
    g.paint(g.centerX(5), g.centerY(10), 1, Paint.RED, 1.2);
    for (int t = 0; t < 120; t++) {
      g.tick(1.0 / 60);
    }
    // each step dries the paint a step and the new cell starts a step less wet: two cells each way
    assertEquals(Paint.RED, g.paintAt(3, 10));
    assertEquals(Paint.RED, g.paintAt(7, 10));
    assertEquals(Paint.RED, g.paintAt(5, 8));
    assertNull(g.paintAt(2, 10), "dry before it got further");
    assertNull(g.paintAt(8, 10));
    // wrong colours and the white floor do not flow
    g.paint(g.centerX(30), g.centerY(10), 1, Paint.RED, 1.2);
    g.paint(g.centerX(5), g.centerY(2), 1, Paint.BLUE, 1.2);
    for (int t = 0; t < 120; t++) {
      g.tick(1.0 / 60);
    }
    assertNull(g.paintAt(31, 10), "no flow outside the region");
    assertNull(g.paintAt(6, 2), "blue does not belong in the red region");
  }

  @Test
  void cellsRememberHowTheyWerePainted() {
    PaintGrid g = new PaintGrid(40, 20, 10);
    g.paint(g.centerX(5), g.centerY(5), 1, Paint.RED, 5, null, Technique.BRUSHWORK, 135);
    assertEquals(Technique.BRUSHWORK, g.techniqueAt(5, 5));
    assertEquals(135, g.angleAt(5, 5), 1.5);
    g.paint(g.centerX(5), g.centerY(5), 1, Paint.BLUE, 5);
    assertNull(g.techniqueAt(5, 5), "plain paint over it");
    // flowing paint keeps the stroke's look
    PaintGrid copy = grid();
    copy.paint(copy.centerX(5), copy.centerY(10), 1, Paint.RED, 1.2, null, Technique.SPRAYING, 90);
    for (int t = 0; t < 60; t++) {
      copy.tick(1.0 / 60);
    }
    assertEquals(Technique.SPRAYING, copy.techniqueAt(6, 10));
  }

  @Test
  void ordinaryWavesHaveNoRegions() {
    PaintGrid g = new PaintGrid(40, 20, 10);
    g.paint(0, 0, 200, Paint.RED, 5);
    assertEquals(java.util.Set.of(), g.finishedRegions());
    assertFalse(g.isLine(0, 0));
    assertNull(g.paintAt(-1, 0));
  }
}
