package painter.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PaintGridTest {

  PaintGrid grid = new PaintGrid(100, 50, 10); // 1000 x 500 stage pixels

  @Test
  void worldCoordinatesHaveTheOriginInTheMiddleAndYUp() {
    assertEquals(50, this.grid.col(1));
    assertEquals(49, this.grid.col(-1));
    assertEquals(0, this.grid.row(249));
    assertEquals(49, this.grid.row(-249));
    assertEquals(5, this.grid.centerX(50));
    assertEquals(245, this.grid.centerY(0));
  }

  @Test
  void paintingCoversADiscAndCountsCoverage() {
    PaintGrid.Stroke s = this.grid.paint(0, 0, 50, Paint.RED, 4);
    assertTrue(s.covered() > 70 && s.covered() < 90, "about pi * 5^2 cells: " + s.covered());
    assertEquals(s.covered() / 5000.0, this.grid.coverage(), 1e-9);
    assertEquals(Paint.RED, this.grid.paintAt(50, 25));
    assertTrue(this.grid.isWet(50, 25));
  }

  @Test
  void colorsMixAndMudCountsForNoColor() {
    this.grid.paint(0, 0, 20, Paint.RED, 4);
    PaintGrid.Stroke s = this.grid.paint(0, 0, 20, Paint.BLUE, 4);
    assertEquals(0, s.covered());
    assertTrue(s.mixed() > 0);
    assertEquals(Paint.PURPLE, this.grid.paintAt(50, 25));
    assertTrue(this.grid.share(Paint.RED) > 0);
    assertEquals(this.grid.share(Paint.RED), this.grid.share(Paint.BLUE), 1e-9);
    this.grid.paint(0, 0, 20, Paint.YELLOW, 4);
    assertEquals(Paint.MUD, this.grid.paintAt(50, 25));
    assertEquals(0, this.grid.share(Paint.RED));
    assertTrue(this.grid.coverage() > 0, "mud still covers");
  }

  @Test
  void paintingTheSameColourAgainChangesNothing() {
    this.grid.paint(0, 0, 20, Paint.RED, 4);
    this.grid.dryAll();
    PaintGrid.Stroke s = this.grid.paint(0, 0, 20, Paint.RED, 4);
    assertEquals(0, s.changed());
    assertFalse(this.grid.isWet(50, 25), "dry paint stays dry");
  }

  @Test
  void cleanersLiftOnlyWetPaintUnlessStrong() {
    this.grid.paint(-200, 0, 30, Paint.RED, 4);
    this.grid.paint(200, 0, 30, Paint.RED, 4);
    this.grid.tick(5); // the first two dry
    this.grid.paint(0, 0, 30, Paint.RED, 4);
    double before = this.grid.coverage();
    assertEquals(0, this.grid.clean(-200, 0, 30, false, 0, Math::random));
    assertTrue(this.grid.clean(0, 0, 30, false, 0, Math::random) > 0);
    assertTrue(this.grid.clean(200, 0, 30, true, 0, Math::random) > 0);
    assertTrue(this.grid.coverage() < before);
    assertEquals(Paint.RED, this.grid.paintAt(this.grid.col(-200), this.grid.row(0)));
  }

  @Test
  void thickPigmentResistsCleaning() {
    this.grid.paint(0, 0, 30, Paint.RED, 4);
    assertEquals(0, this.grid.clean(0, 0, 30, true, 1, () -> 0.5));
  }

  @Test
  void rivalsPaintOverWetPaintAndArePaintedOver() {
    this.grid.paint(0, 0, 30, Paint.RED, 4);
    this.grid.dryAll();
    assertEquals(0, this.grid.paintEnemy(0, 0, 30, 3, false), "dry paint resists");
    assertTrue(this.grid.paintEnemy(100, 0, 30, 3, false) > 0);
    assertTrue(this.grid.enemyShare() > 0);
    PaintGrid.Stroke s = this.grid.paint(100, 0, 30, Paint.BLUE, 4);
    assertTrue(s.overpainted() > 0);
    assertEquals(0, this.grid.enemyCells());
  }

  @Test
  void theListenerHearsChangesAndDrying() {
    List<String> log = new ArrayList<>();
    this.grid.setListener(new PaintGrid.Listener() {
      public void changed(int col, int row, byte before, byte after, boolean wet) {
        log.add("c" + after + (wet ? "w" : ""));
      }

      public void dried(int col, int row, byte value) {
        log.add("d" + value);
      }
    });
    this.grid.paint(5, 5, 1, Paint.YELLOW, 1);
    this.grid.tick(0.5);
    this.grid.tick(0.6);
    assertEquals(List.of("c4w", "d4"), log);
  }

  @Test
  void dominantColour() {
    assertNull(this.grid.dominant());
    this.grid.paint(0, 0, 40, Paint.BLUE, 4);
    this.grid.paint(200, 0, 20, Paint.RED, 4);
    assertEquals(Paint.BLUE, this.grid.dominant());
  }

  @Test
  void sharesAddUpToTheWholeFloorByColour() {
    PaintGrid grid = new PaintGrid(160, 90, 6);
    grid.paint(-200, 0, 60, Paint.RED, 1);
    grid.paint(200, 0, 60, Paint.BLUE, 1);
    grid.paintEnemy(0, 200, 40, 1, true);
    double[] s = grid.shares();
    double sum = 0;
    for (double v : s) {
      sum += v;
    }
    org.junit.jupiter.api.Assertions.assertEquals(1, sum, 1e-9);
    org.junit.jupiter.api.Assertions.assertEquals(grid.shareExact(Paint.RED), s[Paint.RED.mask], 1e-9);
    org.junit.jupiter.api.Assertions.assertEquals(grid.enemyShare(), s[8], 1e-9);
    org.junit.jupiter.api.Assertions.assertEquals(grid.coverage(), s[1] + s[2] + s[3] + s[4] + s[5] + s[6] + s[7], 1e-9);
  }
}
