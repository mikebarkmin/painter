package painter.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class BossTest {
  private static PaintGrid floor() {
    return new PaintGrid(160, 90, 7.2);
  }

  @Test
  void runsDrawFromTheRightPairsAndReloadTheSameMasterpiece() {
    List<EnumSet<EnemyType>> pools = List.of(
        EnumSet.of(EnemyType.GRID_MASTER, EnemyType.STAMP_BARON),
        EnumSet.of(EnemyType.DOT_QUEEN, EnemyType.TIDE_KEEPER),
        EnumSet.of(EnemyType.SMUDGER, EnemyType.BLOOM_THIEF),
        EnumSet.of(EnemyType.CRITIC));
    var seen = EnumSet.noneOf(EnemyType.class);
    for (int seed = 0; seed < 16; seed++) {
      Run run = new Run(seed, Paint.BLUE);
      while (!run.isWon()) {
        WaveSpec w = run.currentWave();
        if (w.isBoss()) {
          assertTrue(pools.get(w.number() / 5 - 1).contains(w.boss()));
          seen.add(w.boss());
          Run back = Run.restore(run.save());
          assertEquals(w.boss(), back.currentWave().boss());
          assertEquals(w.template().areas(), back.currentWave().template().areas());
          assertEquals(1, w.spawns().stream().filter(s -> s.type().role == EnemyType.Role.BOSS).count());
          assertEquals(75, w.duration());
        }
        run.finishWave(new WaveResult(1, w.target(), 0));
      }
    }
    assertEquals(7, seen.size());
  }

  @Test
  void everyTemplateScoresCorrectlyInFullColourAndForEveryPurist() {
    for (EnemyType boss : EnemyType.values()) {
      if (boss.role != EnemyType.Role.BOSS) {
        continue;
      }
      Template original = WavePlan.template(boss);
      assertEquals(boss.id(), original.id());
      assertEquals(List.of(Paint.RED, Paint.BLUE, Paint.YELLOW), original.colours());
      checkCopy(original);
      for (Paint ink : Paint.PRIMARIES) {
        Template mono = original.monochrome(ink);
        assertEquals(List.of(ink), mono.colours());
        assertArrayEquals(original.bareMask(floor()), mono.bareMask(floor()));
        checkCopy(mono);
      }
    }
  }

  private static void checkCopy(Template template) {
    PaintGrid grid = floor();
    assertEquals(0.25, template.accuracy(grid), 1e-9);
    for (int y = 0; y < grid.rows(); y++) {
      for (int x = 0; x < grid.cols(); x++) {
        Paint p = template.wantAt(grid, x, y).paint;
        if (p != null) {
          grid.paint(grid.centerX(x), grid.centerY(y), 1, p, 4);
        }
      }
    }
    assertEquals(1, template.accuracy(grid), 1e-9, template.id());
  }

  @Test
  void twoPrintedBlocksMatchTheirWarningsEvenOnDryPaint() {
    PaintGrid grid = floor();
    grid.paint(0, 0, 1000, Paint.RED, 0);
    var marks = BossAttack.plan(EnemyType.STAMP_BARON, grid, 230, -55, 0, 1).marks();
    assertEquals(2, marks.size());
    assertTrue(marks.get(1).covers(-230, 55));
    grid.paint(0, 0, 2000, Paint.RED, 1);
    grid.dryAll();
    for (var mark : marks) {
      grid.strike(mark, 0, () -> 1);
    }
    // a white stamp clears dry paint under it and nothing else
    for (int y = 0; y < grid.rows(); y++) {
      for (int x = 0; x < grid.cols(); x++) {
        double cx = grid.centerX(x), cy = grid.centerY(y);
        assertEquals(marks.get(0).covers(cx, cy) || marks.get(1).covers(cx, cy),
            grid.get(x, y) == PaintGrid.EMPTY);
      }
    }
  }

  @Test
  void tideLeavesDryPaintAndAGapWithinOneSecondsWalk() {
    for (int turn = 0; turn < 2; turn++) {
      for (double px : new double[] {-556, 0, 556}) {
        PaintGrid grid = floor();
        var marks = BossAttack.plan(EnemyType.TIDE_KEEPER, grid, px, 0, turn, 1).marks();
        assertTrue(marks.stream().anyMatch(m -> m.covers(px, 0)));
        boolean gap = false;
        for (double x = Math.max(-540, px - 120); x <= Math.min(540, px + 120); x += 8) {
          double testX = x;
          if (marks.stream().noneMatch(m -> m.covers(testX, m.y()))) {
            gap = true;
          }
        }
        assertTrue(gap);
        grid.paint(px, 0, 14, Paint.BLUE, 4);
        grid.paint(px, 72, 14, Paint.RED, 0);
        marks.forEach(m -> grid.strike(m, 0, () -> 1));
        assertEquals(PaintGrid.EMPTY, grid.at(px, 0));
        assertEquals(Paint.RED.mask, grid.at(px, 72));
      }
    }
  }

  @Test
  void bloomLeavesTheCentreSafeUntilTheLastBeatAndRespectsResistance() {
    PaintGrid grid = floor();
    grid.paint(0, 0, 300, Paint.YELLOW, 0);
    var marks = BossAttack.plan(EnemyType.BLOOM_THIEF, grid, 0, 0, 0, 1).marks();
    assertEquals(7, marks.size());
    for (var petal : marks.subList(0, 6)) {
      assertFalse(petal.covers(0, 0));
      grid.strike(petal, 0, () -> 1);
      assertEquals(PaintGrid.EMPTY, grid.at(petal.x(), petal.y()));
    }
    var centre = marks.get(6);
    assertTrue(centre.delay() - marks.get(0).delay() > 0.8);
    grid.strike(centre, 1, () -> 0.5);
    assertEquals(Paint.YELLOW.mask, grid.at(0, 0));
    grid.strike(centre, 0, () -> 1);
    assertEquals(PaintGrid.EMPTY, grid.at(0, 0));
  }

  @Test
  void warningsDoNotShortenOrOverlapTheNextAttackAtLowHealth() {
    for (var boss : List.of(EnemyType.STAMP_BARON, EnemyType.TIDE_KEEPER, EnemyType.BLOOM_THIEF)) {
      var slow = BossAttack.plan(boss, floor(), 0, 0, 0, 1);
      var fast = BossAttack.plan(boss, floor(), 0, 0, 0, 0);
      assertTrue(slow.cooldown() > fast.cooldown());
      assertEquals(slow.marks(), fast.marks());
      double previous = 0.9;
      for (var m : fast.marks()) {
        assertTrue(m.delay() >= previous && m.delay() < fast.cooldown());
        previous = m.delay();
      }
    }
  }
}
