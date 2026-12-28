package painter.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class StudioTest {
  private static PaintGrid copy(Template template, Paint skip) {
    PaintGrid grid = new PaintGrid(160, 90, 7.2);
    for (int y = 0; y < grid.rows(); y++) {
      for (int x = 0; x < grid.cols(); x++) {
        Paint ink = template.wantAt(grid, x, y).paint;
        if (ink != null && ink != skip) {
          grid.paint(grid.centerX(x), grid.centerY(y), 1, ink, 4);
        }
      }
    }
    return grid;
  }

  @Test
  void everyPuristCanFinishAndResumeEveryBoss() {
    for (Curator curator : Curator.values()) {
      for (Paint ink : Paint.PRIMARIES) {
        Run run = new Run(42, CharacterType.PURIST, ink, curator);
        while (!run.isWon()) {
          WaveSpec w = run.currentWave();
          if (w.isBoss()) {
            assertEquals(List.of(ink), w.template().colours());
            PaintGrid perfect = copy(w.template(), null);
            assertEquals(1, w.score(perfect), 1e-9);
            assertEquals(1, Run.restore(run.save()).currentWave().score(perfect), 1e-9);
          }
          assertEquals(List.of(ink), w.colours());
          run.finishWave(new WaveResult(1, w.target(), 0));
        }
      }
    }
  }

  @Test
  void whiteIsWorthAQuarterAndTheSeaAloneCannotBeatTheQueen() {
    for (int n = 5; n <= 20; n += 5) {
      WaveSpec wave = WavePlan.wave(n, new Random(2));
      assertEquals(0.25, wave.score(new PaintGrid(160, 90, 7.2)), 1e-9);
      assertEquals(1, wave.score(copy(wave.template(), null)), 1e-9);
    }
    Template queen = Template.dotQueen();
    assertTrue(queen.accuracy(copy(queen, Paint.YELLOW)) < 0.55);
  }

  @Test
  void aBossWavePaintsInTheColoursOfItsCopy() {
    Run run = new Run(2, CharacterType.DABBLER, Paint.BLUE);
    WaveResult pass = new WaveResult(1, 0.5, 0);
    for (int i = 0; i < 4; i++) {
      run.finishWave(pass);
    }
    assertEquals(run.currentWave().template().colours(), run.waveColours());
    assertEquals(1, run.tools().size(), "no loans: every tool paints every colour");
  }

  @Test
  void nozzleAndWheelUseTheSelectedColourAndRespectCooldowns() {
    Run run = new Run(42, CharacterType.DABBLER, Paint.RED);
    run.addItem(ItemType.FINE_NOZZLE);
    run.addItem(ItemType.COLOUR_WHEEL);
    WaveEffects fx = new WaveEffects(Run.restore(run.save()));
    assertEquals(1, fx.range(null));
    assertEquals(1, fx.spread(null));
    assertEquals(1.15, fx.range(Paint.RED));
    assertEquals(0.65, fx.spread(Paint.RED));
    assertFalse(fx.changeColour(Paint.RED, Paint.RED, 0));
    assertTrue(fx.changeColour(Paint.RED, Paint.BLUE, 0));
    assertEquals(1.25, fx.rate(1.99));
    assertEquals(1, fx.rate(2));
    assertFalse(fx.changeColour(Paint.BLUE, Paint.RED, 4));
    assertTrue(fx.changeColour(Paint.RED, Paint.BLUE, 5));
  }

  @Test
  void blotOnlyRecentWetPlayerInkAndWaitEightSeconds() {
    Run run = new Run(42, CharacterType.DABBLER, Paint.RED);
    run.addItem(ItemType.BLOTTING_PAPER);
    WaveEffects fx = new WaveEffects(run);
    PaintGrid grid = new PaintGrid(11, 1, 10);
    grid.paint(0, 0, 1, Paint.RED, 4);
    grid.tick(1.1);
    grid.paint(10, 0, 1, Paint.BLUE, 4);
    grid.paint(20, 0, 1, Paint.RED, 0);
    assertTrue(fx.blot(grid, 0, 0, 2));
    assertEquals(Paint.RED, grid.paintAt(5, 0));
    assertEquals(Paint.RED, grid.paintAt(7, 0));
    assertNull(grid.paintAt(6, 0));
    grid.paint(10, 0, 1, Paint.BLUE, 4);
    assertFalse(fx.blot(grid, 0, 0, 9.99));
    grid.tick(8);
    assertFalse(fx.blot(grid, 0, 0, 10));
    grid.paint(-20, 0, 1, Paint.BLUE, 4);
    assertTrue(fx.blot(grid, 0, 0, 10));
  }

  @Test
  void fanDriesOnlyNearbyInkWhileMoving() {
    Run run = new Run(42, CharacterType.DABBLER, Paint.RED);
    run.addItem(ItemType.STUDIO_FAN);
    WaveEffects fx = new WaveEffects(run);
    PaintGrid grid = new PaintGrid(31, 1, 10);
    grid.paint(0, 0, 200, Paint.RED, 2.2);
    fx.tick(grid, 1, 0, 0, false);
    assertTrue(grid.isWet(15, 0));
    fx.tick(grid, 1, 0, 0, true);
    assertFalse(grid.isWet(15, 0));
    assertTrue(grid.isWet(0, 0));
  }

  @Test
  void apronTriggersOnceAtEightyPercentAndResetsNextWave() {
    Run run = new Run(42, CharacterType.DABBLER, Paint.RED);
    run.addItem(ItemType.SPARE_APRON);
    WaveEffects fx = new WaveEffects(run);
    double max = run.stats().maxHealth;
    assertFalse(fx.hit(0.7 * max));
    assertTrue(fx.hit(0.1 * max + 1e-6));
    assertEquals(0.6, run.stressShare(), 1e-6);
    assertFalse(fx.hit(0.2 * max));
    assertTrue(new WaveEffects(run).hit(1));
  }

  @Test
  void oneOffEffectsDoNotRepeatOrOfferThePuristAWheel() {
    Run run = new Run(42, CharacterType.PURIST, Paint.YELLOW);
    for (ItemType item : ItemType.values()) {
      if (item.hasWaveEffect() && item.rarity != Rarity.LEGENDARY && item != ItemType.COLOUR_WHEEL) {
        run.addItem(item);
      }
    }
    Shop shop = Run.restore(run.save()).shop();
    Random rnd = new Random(1);
    for (int i = 0; i < 1000; i++) {
      if (shop.draw(20, rnd) instanceof Offer.ItemOffer offer) {
        assertFalse(offer.item().hasWaveEffect() && offer.item().rarity != Rarity.LEGENDARY);
      }
    }
  }
}
