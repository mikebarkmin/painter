package painter.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import org.junit.jupiter.api.Test;

class RulesTest {

  @Test
  void aPerfectCopyOfTheTemplateIsFullyAccurate() {
    PaintGrid grid = new PaintGrid(96, 54, 10);
    Template t = Template.gridMaster();
    assertTrue(t.accuracy(grid) > 0.2 && t.accuracy(grid) < 0.4, "the bare areas are right already");
    for (int row = 0; row < grid.rows(); row++) {
      for (int col = 0; col < grid.cols(); col++) {
        Template.Want w = t.wantAt((col + 0.5) / grid.cols(), (row + 0.5) / grid.rows());
        if (w.paint != null) {
          grid.paint(grid.centerX(col), grid.centerY(row), 1, w.paint, 1);
        }
      }
    }
    assertEquals(1.0, t.accuracy(grid), 1e-9);
  }

  @Test
  void commissionsMeasureTheFloor() {
    PaintGrid grid = new PaintGrid(40, 40, 10);
    var share = new Commission.ColorShare(Paint.BLUE, 0.1, 10);
    assertEquals(0, share.progress(grid));
    grid.paint(0, 0, 300, Paint.BLUE, 1);
    assertTrue(share.met(grid));
    var corners = new Commission.Corners(0.5, 10);
    assertFalse(corners.met(new PaintGrid(40, 40, 10)));
    assertTrue(corners.met(grid));
    var none = new Commission.NoRivalPaint(10);
    assertTrue(none.met(grid));
    grid.paintEnemy(0, 0, 30, 1, true);
    assertFalse(none.met(grid));
  }

  @Test
  void equalToolsMergeIntoTheNextTier() {
    Run run = new Run(1, Paint.RED);
    run.addTool(new Tool(ToolType.SPRAY, Paint.RED, 1));
    assertEquals(1, run.tools().size());
    assertEquals(2, run.tools().get(0).tier());
    for (int i = 0; i < 5; i++) {
      run.addTool(new Tool(ToolType.values()[i], Paint.BLUE, 1));
    }
    assertEquals(6, run.tools().size());
    assertFalse(run.canTake(new Tool(ToolType.ROLLER, Paint.YELLOW, 1)));
    assertTrue(run.canTake(new Tool(ToolType.ROLLER, Paint.BLUE, 1)), "merges");
    assertEquals(Paint.BLUE, run.mainColor());
    assertEquals(0.25, run.colorBonus(Paint.BLUE));
  }

  @Test
  void itemsChangeStatsAndHealth() {
    Run run = new Run(1, Paint.RED);
    double health = run.health();
    run.addItem(ItemType.BERET);
    assertEquals(health + 5, run.health());
    run.addItem(ItemType.QUICK_DRY);
    assertEquals(3, run.stats().dryTime, 1e-9);
  }

  @Test
  void theShopSellsWhatIsAffordable() {
    Run run = new Run(7, Paint.YELLOW);
    run.shop().restock(1, run.random());
    assertEquals(4, run.shop().offers().stream().filter(o -> o != null).count());
    assertFalse(run.shop().buy(0, run), "no money yet");
    run.earn(1000);
    assertTrue(run.shop().buy(0, run));
    assertNull(run.shop().offer(0));
    run.shop().toggleLock(1);
    Offer kept = run.shop().offer(1);
    int money = run.money();
    assertTrue(run.shop().reroll(run));
    assertEquals(money - run.shop().rerollCost(1) + 2, run.money(), "the second reroll costs two more");
    assertSame(kept, run.shop().offer(1));
  }

  @Test
  void wavesGetHarderAndBossesComeEveryFifth() {
    Random rnd = new Random(3);
    WaveSpec one = WavePlan.wave(1, rnd), nine = WavePlan.wave(9, rnd), five = WavePlan.wave(5, rnd);
    assertTrue(nine.target() > one.target());
    assertFalse(one.isBoss());
    assertTrue(five.isBoss());
    assertEquals(EnemyType.GRID_MASTER, five.spawns().get(0).type());
    assertNotNull(nine.commission(), "commissions always come from wave 6");
  }

  @Test
  void rewardsAndFrames() {
    WaveResult r = new WaveResult(0.55, 0.4, true, 12, 20);
    assertTrue(r.passed());
    assertEquals(15, r.overshootBonus());
    assertEquals(47, r.reward());
    assertEquals(FrameTier.ORNATE, r.frame());
    assertEquals(FrameTier.WOOD, new WaveResult(0.41, 0.4, false, 0, 0).frame());
  }

  @Test
  void finishingAWaveMovesOnAndPays() {
    Run run = new Run(2, Paint.BLUE);
    int paid = run.finishWave(new WaveResult(0.5, 0.3, false, 0, 10));
    assertEquals(30, paid);
    assertEquals(2, run.wave());
    assertEquals(30, run.money());
    assertEquals(2, run.currentWave().number());
  }
}
