package painter.core;

import static org.junit.jupiter.api.Assertions.*;
import static painter.core.ItemType.*;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class LegendaryTest {
  private static Run run(ItemType... items) {
    Run run = new Run(72, Paint.RED);
    for (ItemType item : items) {
      run.addItem(item);
    }
    return run;
  }

  private static void advance(Run run, int wave) {
    while (run.wave() < wave) {
      run.finishWave(new WaveResult(1, run.currentWave().target(), 100));
    }
  }

  private static boolean legendary(Offer offer) {
    return offer instanceof Offer.ItemOffer i && i.item().rarity == Rarity.LEGENDARY;
  }

  @Test
  void eightItemsShareOneWeightAndOnlyAppearFromWaveEight() {
    Shop shop = new Shop();
    Random rnd = new Random(7);
    var seen = java.util.EnumSet.noneOf(ItemType.class);
    int hits = 0, draws = 20000;
    for (int i = 0; i < draws; i++) {
      assertFalse(legendary(shop.draw(7, rnd)));
      Offer o = shop.draw(16, rnd);
      if (legendary(o)) {
        hits++;
        seen.add(((Offer.ItemOffer) o).item());
      }
    }
    assertEquals(8, seen.size());
    double weight = Rarity.LEGENDARY.weight(16, 0);
    double others = Arrays.stream(ItemType.values()).filter(i -> i.rarity != Rarity.LEGENDARY)
        .mapToDouble(i -> i.rarity.weight(16, 0)).sum();
    assertEquals(0.5 * weight / (weight + others), (double) hits / draws, 0.005);
  }

  @Test
  void bossRewardsRespectPuristAndHeldCardsEvenAcrossSaves() {
    for (int wave : new int[] {11, 16}) {
      Run run = new Run(123, CharacterType.PURIST, Paint.BLUE);
      advance(run, wave - 1);
      run.shop().restock(3, run.random());
      List<Offer> held = run.shop().offers();
      for (int i = 0; i < Shop.SLOTS; i++) {
        run.shop().toggleLock(i);
      }
      advance(run, wave);
      Run back = Run.restore(run.save());
      Shop shop = back.shop();
      assertTrue(shop.hasBonus());
      assertEquals(held, shop.offers().subList(0, 4));
      assertTrue(legendary(shop.offer(4)));
      assertTrue(shop.buy(4, back));
      assertFalse(shop.hasBonus());
      assertEquals(1, back.legendaryCount());
      assertEquals(held, shop.offers().subList(0, 4));
      for (int i = 0; i < 500; i++) {
        if (shop.draw(16, back.random()) instanceof Offer.ItemOffer o) {
          assertNotEquals(PRISMATIC_PALETTE, o.item());
          assertFalse(back.items().contains(o.item()));
        }
      }
    }
  }

  @Test
  void regularBossRewardsAndCapSurviveReload() {
    Run run = run(MAGIC_MIRROR);
    advance(run, 11);
    assertTrue(run.shop().offers().stream().anyMatch(LegendaryTest::legendary));
    run.addItem(MAGIC_MIRROR);
    run.addItem(STENCIL_TAPE);
    run.addItem(SUNFLOWER);
    assertEquals(List.of(MAGIC_MIRROR, STENCIL_TAPE), run.items());
    Run back = Run.restore(run.save());
    assertEquals(2, back.legendaryCount());
    assertFalse(back.shop().offers().stream().anyMatch(LegendaryTest::legendary));
    advance(back, 16);
    assertFalse(back.shop().offers().stream().anyMatch(LegendaryTest::legendary));
  }

  @Test
  void buyingTheSecondLegendaryReplacesOtherLegendaryOffersWithoutChargingForThem() {
    Run.Saved saved = run(STENCIL_TAPE).save();
    saved.wave = 11;
    saved.money = 500;
    saved.offers = new String[] {"item sunflower 120", "item magic_mirror 120", "", "item beret 24"};
    saved.locked = new boolean[] {false, true, false, true};
    Run run = Run.restore(saved);
    Shop shop = run.shop();
    assertTrue(shop.buy(0, run));
    assertEquals(380, run.money());
    assertEquals(2, run.legendaryCount());
    assertNull(shop.offer(0));
    assertNotNull(shop.offer(1));
    assertFalse(legendary(shop.offer(1)));
    assertFalse(shop.isLocked(1));
    assertNull(shop.offer(2));
    assertTrue(shop.isLocked(3));
    assertEquals(new Offer.ItemOffer(BERET, 24), shop.offer(3));
  }

  @Test
  void hourglassAppliesImmediatelyAndExactlyOnceAfterLoading() {
    Run run = run();
    advance(run, 10);
    WaveSpec base = run.currentWave();
    run.addItem(GOLDEN_HOURGLASS);
    for (Run r : List.of(run, Run.restore(run.save()))) {
      WaveSpec w = r.currentWave();
      assertEquals(85, w.duration());
      assertEquals(base.spawns().get(0), w.spawns().get(0));
      assertEquals(base.spawns().get(1).every() / 1.2, w.spawns().get(1).every(), 1e-9);
      advance(r, 11);
      assertEquals(72, r.currentWave().duration());
    }
  }

  @Test
  void prismaticMudScoresAndKeepsAllThreeMixEffects() {
    PaintGrid grid = new PaintGrid(5, 5, 1);
    grid.paint(0, 0, 1, Paint.MUD, 4);
    assertEquals(0, grid.share(Paint.BLUE));
    new WaveEffects(run(PRISMATIC_PALETTE)).prepare(grid);
    for (Paint p : Paint.PRIMARIES) {
      assertEquals(grid.coverage(), grid.share(p));
    }
    for (Paint mix : List.of(Paint.PURPLE, Paint.ORANGE, Paint.GREEN)) {
      assertTrue(grid.hasEffect(grid.at(0, 0), mix));
    }
    Template t = Template.gridMaster();
    assertFalse(t.isWrong(grid, 2, 2));
    assertTrue(t.accuracy(grid) > 0.25);
  }

  @Test
  void canvasGrowsOneCellAtATimeWithoutCrossingTape() {
    Run run = run(LIVING_CANVAS, STENCIL_TAPE);
    advance(run, 5);
    WaveEffects fx = new WaveEffects(run);
    PaintGrid grid = new PaintGrid(20, 10, 1);
    fx.prepare(grid);
    grid.paint(grid.centerX(5), grid.centerY(1), 0.1, Paint.RED, 4);
    grid.paint(grid.centerX(1), grid.centerY(1), 0.1, Paint.BLUE, 10);
    fx.tick(grid, 7, 0, 0, false);
    assertEquals(2, grid.coverage() * grid.total(), 1e-9);
    fx.tick(grid, 1, 0, 0, false);
    assertEquals(Paint.RED, grid.paintAt(5, 2));
    assertNull(grid.paintAt(5, 3));
    assertNull(grid.paintAt(6, 1));
    assertNull(grid.paintAt(1, 2));
    fx.tick(grid, 16, 0, 0, false); // long enough for the grown cells to dry, then one more pulse
    assertEquals(Paint.BLUE, grid.paintAt(1, 2));
    assertEquals(Paint.RED, grid.paintAt(5, 3));
  }

  @Test
  void sunflowerNeedsFriendlyPaint() {
    Run run = run(SUNFLOWER);
    run.setHealth(8);
    WaveEffects fx = new WaveEffects(run);
    PaintGrid grid = new PaintGrid(5, 5, 1);
    fx.tick(grid, 1, 0, 0, false);
    assertEquals(8, run.health());
    assertEquals(0.8 * run.stats().speed, fx.speed(PaintGrid.EMPTY));
    grid.paint(0, 0, 1, Paint.RED, 1);
    fx.tick(grid, 2, 0, 0, true);
    assertEquals(8.6, run.health(), 1e-9);
    assertEquals(1.25 * run.stats().speed, fx.speed(grid.at(0, 0)));
  }

  @Test
  void ghostSavesOnceAfterTheApronAndBlocksHitsForFiveSeconds() {
    Run run = run(SPARE_APRON, GHOST_PAINTER);
    WaveEffects fx = new WaveEffects(run);
    double max = run.stats().maxHealth;
    assertTrue(fx.hit(max));
    assertFalse(fx.ghost());
    assertTrue(fx.hit(max / 4));
    assertTrue(fx.ghost());
    assertFalse(fx.hit(max * 1.5));
    assertEquals(max / 2, run.health());
    fx.tick(new PaintGrid(1, 1, 1), 5, 0, 0, false);
    assertFalse(fx.ghost());
    assertFalse(fx.hit(max / 2));
    assertEquals(0, run.health());
  }

  @Test
  void reflectedShotsHaveHalfAreaAndDoNotAdvanceTheBrush() {
    WaveEffects fx = new WaveEffects(run(MASTERS_BRUSH, MAGIC_MIRROR));
    assertTrue(fx.mirrored());
    for (int i = 1; i <= 10; i++) {
      var stroke = fx.stroke(false);
      assertEquals(i % 5 == 0 ? 2 : 0.85, stroke.splash());
      assertEquals(i % 5 == 0 ? 2 : 1, stroke.damage());
      var r = WaveEffects.reflect(10, -5, 30, 8, 12);
      assertEquals(-10, r.x());
      assertEquals(5, r.y());
      assertEquals(210, r.angle());
      assertEquals(32, r.radius() * r.radius(), 1e-9);
      assertEquals(6, r.damage());
    }
  }
}
