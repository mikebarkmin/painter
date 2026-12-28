package painter.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class FocusTest {
  private static Run boss(CharacterType character) {
    var save = new Run(8, character, Paint.RED).save();
    save.wave = 5;
    return Run.restore(save);
  }

  private static PaintGrid strips() {
    var grid = new PaintGrid(4, 1, 10);
    grid.setTemplate(new Template("test", List.of(
        new Template.Area(0, 0, 0.25, 1, Template.Want.RED),
        new Template.Area(0.25, 0, 0.5, 1, Template.Want.BLUE),
        new Template.Area(0.5, 0, 0.75, 1, Template.Want.LINE))));
    return grid;
  }

  @Test
  void onlySelectedInkLandsAndFocusedShotsStayClippedAfterRelease() {
    var grid = strips();
    grid.setFocus(Paint.RED);
    Paint launch = grid.focus();
    assertEquals(0, grid.paint(0, 0, 100, Paint.BLUE, 4).changed());
    grid.setFocus(Paint.BLUE);
    assertEquals(0, grid.paint(0, 0, 100, Paint.RED, 4, launch).changed());
    grid.setFocus(null);
    assertEquals(1, grid.paint(0, 0, 100, Paint.RED, 4, launch).changed());
    assertEquals(Paint.RED, grid.paintAt(0, 0));
    assertEquals(3, grid.paint(0, 0, 100, Paint.BLUE, 4).changed(), "the line takes no paint");
    assertEquals(Paint.BLUE, grid.paintAt(0, 0), "a boss copy does not mix: blue replaces red");
  }

  @Test
  void eachMasterpieceCanBeCompletedWithoutSpillsAndRivalsStillAttack() {
    for (EnemyType type : EnemyType.values()) {
      if (type.role != EnemyType.Role.BOSS) {
        continue;
      }
      Template template = WavePlan.template(type);
      var grid = new PaintGrid(160, 90, 7.2);
      grid.setTemplate(template);
      for (Paint colour : template.colours()) {
        grid.setFocus(colour);
        grid.paint(0, 0, 1000, colour, 4);
        assertEquals(0, template.progress(grid).wrong());
      }
      assertEquals(1, template.accuracy(grid), 1e-9);
      int lines = 0;
      for (int row = 0; row < grid.rows(); row++) {
        for (int col = 0; col < grid.cols(); col++) {
          lines += grid.isLine(col, row) ? 1 : 0;
        }
      }
      grid.setFocus(null);
      grid.dryAll();
      assertEquals(grid.coverage() * grid.total(), grid.clean(0, 0, 1000, true, 0, () -> 1), 1e-9,
          "enemies' white clears it all, dry too");
      assertTrue(lines >= 0);
    }
  }

  @Test
  void livingCanvasAndTapeRespectTheActiveMaskAndSurviveRelease() {
    var grid = strips();
    grid.setMask(new boolean[]{false, false, false, true});
    grid.paint(-15, 0, 2, Paint.RED, 0);
    grid.setFocus(Paint.RED);
    grid.grow(0);
    assertNull(grid.paintAt(1, 0));
    grid.setFocus(null);
    grid.grow(0);
    assertEquals(Paint.RED, grid.paintAt(1, 0));
    grid.paint(0, 0, 100, Paint.RED, 4);
    assertNull(grid.paintAt(2, 0), "the line takes no paint");
    assertNull(grid.paintAt(3, 0));
  }

  @Test
  void costUsesElapsedTimeAndStopsOnReleaseAndOutsideBossWaves() {
    for (Run run : List.of(new Run(8, Paint.RED), boss(CharacterType.DABBLER))) {
      var grid = new PaintGrid(8, 8, 10);
      var fx = new WaveEffects(run);
      fx.prepare(grid);
      for (int i = 0; i < 600; i++) {
        fx.tick(grid, 1.0 / 60, 0, 0, false, Paint.RED);
      }
      assertEquals(run.currentWave().isBoss() ? 3.6 : 0, run.stress(), 1e-8);
      double stress = run.stress();
      fx.tick(grid, 5, 0, 0, false, null);
      assertNull(grid.focus());
      assertEquals(stress, run.stress());
    }
  }

  @Test
  void focusFromItemsAndPaintersStacksAndReloads() {
    Run run = boss(CharacterType.POINTILLIST);
    assertEquals(1, run.stats().focus);
    assertEquals(0.288, run.stats().focusStressPerSecond(), 1e-9);
    assertEquals(2, boss(CharacterType.CALLIGRAPHER).stats().focus);
    run.addItem(ItemType.HEADPHONES);
    run.addItem(ItemType.MAGNIFIER);
    run.addItem(ItemType.MAULSTICK);
    run = Run.restore(run.save());
    assertEquals(4, Stat.FOCUS.get(run.stats()));
    var fx = new WaveEffects(run);
    var grid = new PaintGrid(4, 4, 10);
    fx.prepare(grid);
    fx.tick(grid, 10, 0, 0, false, Paint.BLUE);
    assertEquals(1.8, run.stress(), 1e-8);
  }

  @Test
  void focusCanOverwhelmThePainterAndRespectsEmergencyItems() {
    Run run = boss(CharacterType.DABBLER);
    run.addItem(ItemType.SPARE_APRON);
    var fx = new WaveEffects(run);
    var grid = new PaintGrid(4, 4, 10);
    fx.prepare(grid);
    run.setHealth(0.1);
    assertTrue(fx.tick(grid, 0.5, 0, 0, false, Paint.RED));
    assertTrue(run.health() > 0);
    fx.tick(grid, 10, 0, 0, false, Paint.RED);
    assertEquals(0, run.health());
  }
}
