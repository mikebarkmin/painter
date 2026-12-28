package painter.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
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
  void equalToolsMergeIntoTheNextTier() {
    Run run = new Run(1, Paint.RED);
    run.addTool(new Tool(ToolType.SPRAY, 1));
    assertEquals(1, run.tools().size());
    assertEquals(2, run.tools().get(0).tier());
    for (ToolType t : new ToolType[] {ToolType.ROLLER, ToolType.BRUSH, ToolType.BLOWPIPE, ToolType.CHARCOAL,
        ToolType.SPONGE}) {
      run.addTool(new Tool(t, 1));
    }
    assertEquals(6, run.tools().size());
    assertFalse(run.canTake(new Tool(ToolType.BALLOON, 1)));
    assertTrue(run.canTake(new Tool(ToolType.ROLLER, 1)), "merges");
  }

  @Test
  void itemsChangeStatsAndHealth() {
    Run run = new Run(1, Paint.RED);
    double health = run.health();
    run.addItem(ItemType.BERET);
    assertEquals(health + 3, run.health());
    run.addItem(ItemType.QUICK_DRY);
    assertEquals(new Stats().dryTime * WavePlan.wetScale(run.wave()) * 0.75, run.stats().dryTime, 1e-9);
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
    assertEquals(five.boss(), five.spawns().get(0).type());
    assertTrue(five.boss() == EnemyType.GRID_MASTER || five.boss() == EnemyType.STAMP_BARON);
    assertNull(one.boss());
  }

  @Test
  void aBossBringsOnlyASmallEscortThatLeavesWhenItFalls() {
    for (int n : new int[] {5, 10, 15, 20}) {
      WaveSpec boss = WavePlan.wave(n, new Random(n)), before = WavePlan.wave(n - 1, new Random(n));
      assertEquals(2, boss.spawns().size(), "wave " + n + ": the boss and its mops");
      WaveSpec.Spawn escort = boss.spawns().get(1);
      assertEquals(EnemyType.MOP, escort.type());
      WaveSpec.Spawn mops = before.spawns().get(0);
      assertTrue(escort.max() < mops.max() && escort.every() > mops.every(), "fewer mops, and slower");
      assertTrue(boss.keepsSpawning(false));
      assertFalse(boss.keepsSpawning(true), "the boss fell: the rest is for the copy");
      assertTrue(before.keepsSpawning(true));
    }
  }

  @Test
  void rewardsAndFrames() {
    WaveResult r = new WaveResult(0.55, 0.4, 20);
    assertTrue(r.passed());
    assertEquals(15, r.overshootBonus());
    assertEquals(35, r.reward(), "drops and a drop per point above the goal");
    assertEquals(FrameTier.GOLD, r.frame());
    assertEquals(FrameTier.WOOD, new WaveResult(0.41, 0.4, 0).frame());
    assertEquals(FrameTier.ORNATE, new WaveResult(0.65, 0.4, 0).frame());
  }

  @Test
  void finishingAWaveMovesOnAndPays() {
    Run run = new Run(2, Paint.BLUE);
    int paid = run.finishWave(new WaveResult(0.5, 0.3, 10));
    assertEquals(30, paid);
    assertEquals(2, run.wave());
    assertEquals(30, run.money());
    assertEquals(2, run.currentWave().number());
  }

  @Test
  void everyToolPaintsTheColourPickedOrTheyShareTheWavesColours() {
    Run run = twoColours();
    assertEquals(java.util.List.of(Paint.RED, Paint.BLUE), run.waveColours());
    for (int slot = 0; slot < 4; slot++) {
      assertEquals(Paint.BLUE, run.colourFor(slot, Paint.BLUE), "a colour picked: every tool paints it");
    }
    assertEquals(java.util.List.of(Paint.RED, Paint.BLUE, Paint.RED),
        java.util.stream.IntStream.range(0, 3).mapToObj(i -> run.colourFor(i, null)).toList(),
        "every colour at once: shared out round the ring");
  }

  /** A run whose wave paints in red and blue. */
  private static Run twoColours() {
    for (long seed = 0; ; seed++) {
      Run run = new Run(seed, CharacterType.DABBLER, Paint.RED);
      run.finishWave(new WaveResult(1, 0.3, 10));
      run.finishWave(new WaveResult(1, 0.3, 10));
      if (run.waveColours().equals(java.util.List.of(Paint.RED, Paint.BLUE))) {
        return run;
      }
    }
  }

  @Test
  void theWheelGoesRoundTheWavesColours() {
    Run run = twoColours();
    assertEquals(Paint.BLUE, run.turnPick(Paint.RED, 1));
    assertEquals(Paint.WHITE, run.turnPick(Paint.BLUE, 1), "white comes after the colours");
    assertEquals(Paint.RED, run.turnPick(Paint.WHITE, 1));
    assertEquals(Paint.WHITE, run.turnPick(Paint.RED, -1), "back from the first: white");
    assertEquals(Paint.RED, run.turnPick(Paint.YELLOW, 0), "a colour not carried counts as the first");
  }

  @Test
  void aMergeGoesOnWhileItMeetsAnEqualTool() {
    Run run = new Run(1, CharacterType.DABBLER, Paint.RED); // a red spray can I
    run.addTool(new Tool(ToolType.SPRAY, 1));
    assertEquals(java.util.List.of(new Tool(ToolType.SPRAY, 2)), run.tools());
    run.addTool(new Tool(ToolType.BRUSH, 1));
    run.addTool(new Tool(ToolType.SPRAY, 1));
    run.addTool(new Tool(ToolType.SPRAY, 1)); // I + I = II, and II + II = III
    assertEquals(java.util.List.of(new Tool(ToolType.SPRAY, 3), new Tool(ToolType.BRUSH, 1)),
        run.tools());
    run.addTool(new Tool(ToolType.SPRAY, 2));
    assertEquals(3, run.tools().size(), "another tier does not merge");
  }

  @Test
  void aSavedRunGoesOnAsIfItHadNeverStopped() {
    Run run = new Run(7, CharacterType.PURIST, Paint.BLUE);
    run.earn(500);
    for (int w = 0; w < 6; w++) {
      run.finishWave(new WaveResult(1, 0.3, 10));
    }
    run.shop().buy(0, run);
    run.shop().toggleLock(2);
    run.shop().reroll(run);
    run.addItem(ItemType.BERET);
    run.setHealth(9);

    Run back = Run.restore(run.save());
    assertEquals(run.wave(), back.wave());
    assertEquals(run.money(), back.money());
    assertEquals(run.health(), back.health(), 1e-9);
    assertEquals(run.tools(), back.tools());
    assertEquals(run.items(), back.items());
    assertEquals(run.character(), back.character());
    assertEquals(run.currentWave(), back.currentWave(), "the same wave, commission and all");
    assertEquals(run.shop().offers(), back.shop().offers());
    assertTrue(back.shop().isLocked(2));
    assertEquals(run.shop().rerollCost(run.wave()), back.shop().rerollCost(back.wave()));
    assertEquals(run.stats().maxHealth, back.stats().maxHealth, 1e-9);

    // both go on the same: the next reroll and the wave after
    run.shop().reroll(run);
    back.shop().reroll(back);
    assertEquals(run.shop().offers(), back.shop().offers());
    run.finishWave(new WaveResult(1, 0.3, 10));
    back.finishWave(new WaveResult(1, 0.3, 10));
    assertEquals(run.currentWave(), back.currentWave());
    assertEquals(java.util.List.of(Paint.BLUE), back.waveColours(), "the Purist still paints only blue");
    assertEquals(run.palette(), back.palette());
  }

  @Test
  void theFirstMasterpieceNeedsAllThreePrimaries() {
    assertEquals(java.util.List.of(Paint.RED, Paint.BLUE, Paint.YELLOW), Template.gridMaster().colours());
  }

  @Test
  void toolsCanBeArrangedAndKeepTheirOrderInASave() {
    Run run = new Run(1, CharacterType.DABBLER, Paint.RED);
    run.addTool(new Tool(ToolType.BRUSH, 1));
    run.addTool(new Tool(ToolType.PIPETTE, 1));
    run.swapTools(0, 2);
    assertEquals(ToolType.PIPETTE, run.tools().get(0).type());
    assertEquals(ToolType.SPRAY, run.tools().get(2).type());
    run.swapTools(0, 7); // no such slot: nothing happens
    assertEquals(run.tools(), Run.restore(run.save()).tools());
  }

  @Test
  void everyItemHasAGainAndAPrice() {
    for (ItemType item : ItemType.values()) {
      assertTrue(item.hasWaveEffect() || item.modifiers().stream().anyMatch(Modifier::isGood), item + " makes something better");
      assertFalse(item.costs().isBlank(), item + " makes something worse");
    }
  }

  @Test
  void itemsChangeTheNumbersBothWays() {
    Run run = new Run(1, CharacterType.DABBLER, Paint.RED);
    double health = run.stats().maxHealth, damage = run.stats().damage;
    run.addItem(ItemType.TURPENTINE);
    assertEquals(damage * 1.2, run.stats().damage, 1e-9);
    assertEquals(health - 1, run.stats().maxHealth, 1e-9);
    run.addItem(ItemType.DANCING_SHOES);
    run.addItem(ItemType.QUICK_DRY);
    assertEquals(0.1, run.stats().dodge, 1e-9);
    assertEquals(new Stats().dryTime * WavePlan.wetScale(run.wave()) * 0.75, run.stats().dryTime, 1e-9,
        "dries a quarter faster");
    assertTrue(Stat.DRY_TIME.isGood(-0.25), "a shorter dry time is better");
    // downsides add up, but never to nothing
    for (int i = 0; i < 30; i++) {
      run.addItem(ItemType.PAINT_POT);
    }
    assertEquals(60, run.stats().speed, 1e-9);
  }

  @Test
  void dodgingHasACap() {
    Stats s = new Stats();
    s.dodge = 2;
    assertTrue(s.dodges(0.59));
    assertFalse(s.dodges(0.61));
  }

  @Test
  void luckBringsRareOffersOftener() {
    Shop shop = new Shop();
    int plain = 0, lucky = 0;
    Random a = new Random(5), b = new Random(5);
    for (int i = 0; i < 4000; i++) {
      if (shop.draw(8, a, 0) instanceof Offer.ItemOffer o && o.item().rarity != Rarity.COMMON) {
        plain++;
      }
      if (shop.draw(8, b, 40) instanceof Offer.ItemOffer o && o.item().rarity != Rarity.COMMON) {
        lucky++;
      }
    }
    assertTrue(lucky > plain * 1.15, plain + " rare offers without luck, " + lucky + " with");
  }

  @Test
  void eachRunHasFourDistinctBossesAndMasterpieces() {
    Random rnd = new Random(1);
    java.util.Set<EnemyType> bosses = new java.util.HashSet<>();
    java.util.Set<String> copies = new java.util.HashSet<>();
    for (int n = 5; n <= WavePlan.WAVES; n += 5) {
      WaveSpec w = WavePlan.wave(n, rnd);
      bosses.add(w.boss());
      copies.add(w.template().id());
      assertEquals(java.util.List.of(Paint.RED, Paint.BLUE, Paint.YELLOW), w.template().colours(), "wave " + n);
      // an empty floor is right only where the copy is white: never enough
      assertTrue(w.template().accuracy(new PaintGrid(160, 90, 7.2)) < w.target(), "wave " + n);
    }
    assertEquals(4, bosses.size());
    assertEquals(4, copies.size());
  }

  @Test
  void ovalsAreRound() {
    Template.Area o = Template.Area.oval(0.5, 0.5, 0.2, 0.3, Template.Want.RED);
    assertTrue(o.contains(0.5, 0.5));
    assertTrue(o.contains(0.69, 0.5));
    assertFalse(o.contains(0.68, 0.78), "the corner of its box is outside");
    assertEquals(Template.Want.RED, Template.critic().wantAt(0.5, 0.5), "the bull's eye");
    assertEquals(Template.Want.BARE, Template.critic().wantAt(0.05, 0.5));
  }

  @Test
  void skillInATechniqueStrengthensItsTools() {
    Run run = new Run(1, CharacterType.DABBLER, Paint.RED);
    Tool spray = new Tool(ToolType.SPRAY, 1), brush = new Tool(ToolType.BRUSH, 1);
    double sprayDamage = spray.damage(run.stats()), sprayArea = Math.pow(spray.splash(run.stats()), 2);
    double brushDamage = brush.damage(run.stats());
    run.addItem(ItemType.NOZZLE_SET); // +25% spraying, -10% brushwork
    assertEquals(sprayDamage * 1.25, spray.damage(run.stats()), 1e-9);
    assertEquals(sprayArea * 1.25, Math.pow(spray.splash(run.stats()), 2), 1e-9, "paints a quarter more");
    assertEquals(brushDamage * 0.9, brush.damage(run.stats()), 1e-9);
    assertEquals("+25% Spraying", Stat.SPRAYING.describe(0.25).replace("Sprühen", "Spraying"));
  }

  @Test
  void everyTechniqueHasToolsAndEveryRarityToo() {
    for (Technique t : Technique.values()) {
      assertTrue(java.util.Arrays.stream(ToolType.values()).anyMatch(x -> x.technique == t), t.name());
    }
    for (Rarity r : new Rarity[] {Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE}) {
      assertTrue(java.util.Arrays.stream(ToolType.values()).anyMatch(x -> x.rarity == r), r.name());
    }
  }

  @Test
  void stencilTapeKeepsTheWhiteOfACopyClean() {
    Template t = Template.gridMaster();
    PaintGrid grid = new PaintGrid(160, 90, 7.2);
    boolean[] mask = t.bareMask(grid);
    int bare = -1;
    for (int i = 0; i < mask.length && bare < 0; i++) {
      if (mask[i]) {
        bare = i;
      }
    }
    int col = bare % grid.cols(), row = bare / grid.cols();
    grid.paint(grid.centerX(col), grid.centerY(row), 1, Paint.RED, 1);
    assertTrue(t.isWrong(grid, col, row), "paint on white is a mistake");
    grid.clean(grid.centerX(col), grid.centerY(row), 1, true, 0, () -> 1);
    grid.setMask(mask);
    grid.paint(grid.centerX(col), grid.centerY(row), 1, Paint.RED, 1);
    assertEquals(null, grid.paintAt(col, row), "taped off");
    assertFalse(t.isWrong(grid, col, row));
  }

  @Test
  void aLegendaryItemComesLateAndOnlyOnce() {
    assertEquals(0, Rarity.LEGENDARY.weight(7, 0));
    assertTrue(Rarity.LEGENDARY.weight(8, 0) > 0);
    Run run = new Run(1, CharacterType.DABBLER, Paint.RED);
    run.addItem(ItemType.STENCIL_TAPE);
    assertEquals(1, run.stats().masking);
    Random rnd = new Random(3);
    boolean before = false;
    Shop fresh = new Run(1, CharacterType.DABBLER, Paint.RED).shop();
    for (int i = 0; i < 2000; i++) {
      assertFalse(run.shop().draw(20, rnd, 100) instanceof Offer.ItemOffer o && o.item() == ItemType.STENCIL_TAPE);
      before |= fresh.draw(20, rnd, 100) instanceof Offer.ItemOffer o && o.item() == ItemType.STENCIL_TAPE;
    }
    assertTrue(before, "offered to a run without it");
  }

  @Test
  void rareToolsComeOftenerLaterAndWithLuck() {
    Shop shop = new Shop();
    int early = 0, late = 0;
    Random a = new Random(9), b = new Random(9);
    for (int i = 0; i < 6000; i++) {
      if (shop.draw(1, a, 0) instanceof Offer.ToolOffer o && o.tool().type().rarity == Rarity.RARE) {
        early++;
      }
      if (shop.draw(15, b, 30) instanceof Offer.ToolOffer o && o.tool().type().rarity == Rarity.RARE) {
        late++;
      }
    }
    assertTrue(late > early * 2, early + " rare tools at wave 1, " + late + " at wave 15 with luck");
  }

  @Test
  void hotWaxSetsAtOnce() {
    Stats s = new Stats();
    assertTrue(new Tool(ToolType.ENCAUSTIC_IRON, 1).dryTime(s) < 0.1);
    assertEquals(s.dryTime, new Tool(ToolType.ROLLER, 1).dryTime(s), 1e-9);
    assertTrue(ToolType.SILVERPOINT.pierces());
    assertEquals(5, ToolType.FIRE_EXTINGUISHER.drops());
  }

  @Test
  void colourChangesNothingButTheLook() {
    Stats s = new Stats();
    Tool pen = new Tool(ToolType.MULTI_PEN, 1);
    assertEquals(ToolType.MULTI_PEN.damage * s.skill(Technique.BRUSHWORK), pen.damage(s), 1e-9);
    Run red = new Run(1, CharacterType.PURIST, Paint.RED), blue = new Run(1, CharacterType.PURIST, Paint.BLUE);
    Tool brush = red.tools().get(0);
    assertEquals(brush, blue.tools().get(0), "tools have no colour");
    assertEquals(brush.damage(red.stats()), brush.damage(blue.stats()), 1e-9);
    assertEquals(brush.splash(red.stats()), brush.splash(blue.stats()), 1e-9);
    assertEquals(brush.dryTime(red.stats()), brush.dryTime(blue.stats()), 1e-9);
  }

  @Test
  void wavesBringTheirColours() {
    for (long seed = 0; seed < 40; seed++) {
      Run run = new Run(seed, CharacterType.DABBLER, Paint.RED);
      while (!run.isWon()) {
        WaveSpec w = run.currentWave();
        java.util.List<Paint> colours = run.waveColours();
        if (w.isBoss()) {
          assertEquals(w.template().colours(), colours, "a boss wave: the copy's colours");
        } else if (w.number() <= 2) {
          assertEquals(1, colours.size());
        } else if (w.number() <= 4) {
          assertEquals(2, colours.size());
        } else {
          assertTrue(colours.size() >= 2, "a theme: two colours, or all three");
        }
        run.finishWave(new WaveResult(1, w.target(), 0));
      }
    }
  }

  @Test
  void olderSavesStillLoadAndKeepTheirLook() {
    Run run = new Run(9, CharacterType.DABBLER, Paint.RED);
    Run.Saved s = run.save();
    s.tools = new String[] {"spray red 2", "brush blue 1"};
    s.offers = new String[] {"tool roller yellow 1 20", "", "item beret 14", ""};
    s.palette = "";
    Run back = Run.restore(s);
    assertEquals(java.util.List.of(new Tool(ToolType.SPRAY, 2), new Tool(ToolType.BRUSH, 1)), back.tools());
    assertEquals(new Offer.ToolOffer(new Tool(ToolType.ROLLER, 1), 20), back.shop().offers().get(0));
    assertEquals(Palette.ofSeed(9), back.palette(), "the palette it had: from the seed");
  }

  @Test
  void palettesUnlockOneByOne() {
    Progress p = new Progress();
    assertEquals(java.util.Set.of(Palette.MATISSE), p.unlockedPalettes());
    var before = p.unlockedPalettes();
    p.afterWave(CharacterType.DABBLER, 10, new WaveResult(0.8, 0.5, 0), true);
    assertEquals(java.util.List.of(Palette.AUTUMN), p.unlockedSince(before));
    assertFalse(p.afterStar(2));
    assertTrue(p.afterStar(3));
    assertTrue(p.isUnlocked(Palette.FRESCO));
    assertFalse(p.isUnlocked(Palette.JEWEL));
    p.afterWin(CharacterType.SPRAYER);
    assertFalse(p.isUnlocked(Palette.JEWEL));
    p.afterWin(CharacterType.DABBLER);
    p.afterWin(CharacterType.MURALIST);
    assertTrue(p.isUnlocked(Palette.JEWEL));
    assertFalse(p.isUnlocked(Palette.SEASIDE));
    for (Palette pal : Palette.values()) {
      assertFalse(pal.label().isBlank());
      assertEquals(pal.unlock == null, pal.unlockText().isEmpty());
    }
  }

  @Test
  void achievementsUnlockPaintersAndAWinUnlocksTheirItem() {
    Progress p = new Progress();
    for (CharacterType c : CharacterType.values()) {
      assertEquals(c.unlock == null, p.isUnlocked(c), c.name());
      assertFalse(p.isUnlocked(c.winItem), "a win item waits for its win");
      assertEquals(c, CharacterType.unlockingItem(c.winItem));
    }
    assertEquals(CharacterType.values().length, p.lockedItems().size());
    // a boss wave passed: the calligrapher
    assertEquals(java.util.List.of(Achievement.FIRST_BOSS), p.afterWave(CharacterType.DABBLER, 5, new WaveResult(0.6, 0.5, 0), true));
    assertTrue(p.isUnlocked(CharacterType.CALLIGRAPHER));
    assertTrue(p.afterWave(CharacterType.DABBLER, 5, new WaveResult(0.6, 0.5, 0), true).isEmpty(), "only once");
    // A single wave no longer grants three painters.
    assertEquals(java.util.List.of(Achievement.HALF_FLOOR),
        p.afterWave(CharacterType.MURALIST, 9, new WaveResult(0.55, 0.3, 0), false));
    // nothing for a lost wave
    assertTrue(new Progress().afterWave(CharacterType.POINTILLIST, 9, new WaveResult(0.2, 0.3, 0), false).isEmpty());
    assertTrue(p.afterWin(CharacterType.PURIST));
    assertTrue(p.isUnlocked(ItemType.GOLDEN_RATIO));
    assertFalse(p.afterWin(CharacterType.PURIST));
  }

  @Test
  void theShopNeverOffersALockedItem() {
    Run run = new Run(1, CharacterType.DABBLER, Paint.RED);
    run.lockItems(new Progress().lockedItems());
    Random rnd = new Random(9);
    for (int i = 0; i < 3000; i++) {
      Offer o = run.shop().draw(15, rnd, 50);
      assertFalse(o instanceof Offer.ItemOffer io && CharacterType.unlockingItem(io.item()) != null, o.toString());
    }
  }

  @Test
  void everyPainterHasBaseStatsOfTheirOwn() {
    java.util.Set<java.util.List<Modifier>> seen = new java.util.HashSet<>();
    for (CharacterType c : CharacterType.values()) {
      assertFalse(c.base().isEmpty(), c.name());
      assertTrue(seen.add(c.base()), c.name() + " has the same base stats as another");
      Run run = new Run(1, c, Paint.BLUE);
      assertTrue(run.stats().maxHealth > 0);
    }
  }

  @Test
  void aStricterCuratorAsksMoreAndSendsMore() {
    for (int n : new int[] {1, 5, 12}) {
      WaveSpec easy = WavePlan.wave(n, new Random(1), Curator.JUNIOR);
      WaveSpec hard = WavePlan.wave(n, new Random(1), Curator.DIRECTOR);
      assertTrue(hard.target() > easy.target(), "wave " + n);
      assertTrue(hard.healthScale() > easy.healthScale());
      assertTrue(hard.spawns().get(hard.spawns().size() - 1).every() < easy.spawns().get(easy.spawns().size() - 1).every());
    }
    assertEquals(WavePlan.wave(4, new Random(2)).target(), WavePlan.wave(4, new Random(2), Curator.JUNIOR).target());
  }

  @Test
  void eachCuratorUnlocksTheNextAndASaveKeepsTheCurator() {
    Progress p = new Progress();
    assertTrue(p.isUnlocked(Curator.JUNIOR));
    assertFalse(p.isUnlocked(Curator.CURATOR));
    assertTrue(p.accepted(Curator.JUNIOR));
    assertTrue(p.isUnlocked(Curator.CURATOR));
    assertFalse(p.isUnlocked(Curator.DIRECTOR));
    assertFalse(p.accepted(Curator.JUNIOR), "only once");
    Run run = new Run(3, CharacterType.SPRAYER, Paint.RED, Curator.DIRECTOR);
    Run back = Run.restore(run.save());
    assertEquals(Curator.DIRECTOR, back.curator());
    assertEquals(run.currentWave().target(), back.currentWave().target(), 1e-9);
    Run.Saved old = run.save();
    old.curator = "";
    assertEquals(Curator.JUNIOR, Run.restore(old).curator(), "a save from before curators");
  }

  @Test
  void stressFillsUpAndADeepBreathLetsItGo() {
    Run run = new Run(1, CharacterType.DABBLER, Paint.RED);
    double max = run.stats().maxHealth;
    assertEquals(0, run.stress(), 1e-9, "calm at the start");
    double calm = run.breathChance();
    run.setHealth(max * 0.1);
    assertEquals(0.9, run.stressShare(), 1e-9);
    assertTrue(run.breathChance() > 2 * calm, "breaths come oftener when stressed");
    run.breathe();
    assertEquals(0.9 - Run.BREATH, run.stressShare(), 1e-9);
    run.breathe();
    run.breathe();
    assertEquals(0, run.stress(), 1e-9, "never below calm");
  }

  @Test
  void moreKindsOfCleanerJoinOverTheWaves() {
    java.util.function.IntFunction<java.util.Set<EnemyType>> kinds = n -> {
      java.util.Set<EnemyType> k = java.util.EnumSet.noneOf(EnemyType.class);
      WavePlan.wave(n, new java.util.Random(1)).spawns().forEach(sp -> k.add(sp.type()));
      return k;
    };
    assertEquals(java.util.Set.of(EnemyType.MOP), kinds.apply(1));
    assertEquals(java.util.Set.of(EnemyType.MOP), kinds.apply(2));
    // never more than one new kind in a wave, and each comes alone in its first wave
    for (int n = 2; n <= 19; n++) {
      if (WavePlan.isBoss(n)) {
        continue;
      }
      java.util.Set<EnemyType> fresh = kinds.apply(n);
      fresh.removeAll(kinds.apply(WavePlan.isBoss(n - 1) ? n - 2 : n - 1));
      assertTrue(fresh.size() <= 1, "wave " + n + " brings " + fresh);
      for (WaveSpec.Spawn sp : WavePlan.wave(n, new java.util.Random(1)).spawns()) {
        if (fresh.contains(sp.type())) {
          assertEquals(1, sp.max(), sp.type() + " comes alone at first");
        }
      }
    }
    assertTrue(kinds.apply(4).contains(EnemyType.FEATHER_DUSTER));
    assertFalse(kinds.apply(15 - 1).contains(EnemyType.VACUUM));
    assertTrue(kinds.apply(16).contains(EnemyType.VACUUM));
    assertTrue(WavePlan.wetScale(1) > WavePlan.wetScale(3));
    assertEquals(1, WavePlan.wetScale(6), 1e-9);
    for (EnemyType e : java.util.List.of(EnemyType.FEATHER_DUSTER, EnemyType.SPRAY_BOTTLE, EnemyType.SOAP_BUBBLE,
        EnemyType.VACUUM)) {
      assertEquals(EnemyType.Role.CLEANER, e.role);
      assertFalse(e.strong, e + " only lifts wet paint");
    }
  }

  @Test
  void anEndlessRunGoesOnPastTheLastWaveEverHarder() {
    Run run = new Run(7, Paint.RED);
    while (run.wave() <= WavePlan.WAVES) {
      assertFalse(run.isFinished());
      run.finishWave(new WaveResult(1, 0.5, 0));
    }
    assertTrue(run.isWon());
    assertTrue(run.isFinished(), "a won run ends unless it goes on");
    run.continueEndless();
    assertTrue(run.isEndless());
    assertFalse(run.isFinished());
    assertEquals(WavePlan.WAVES + 1, run.currentWave().number());
    run.finishWave(new WaveResult(1, 0.5, 0));
    assertTrue(run.isWon(), "an endless run stays won");
    assertEquals(WavePlan.WAVES + 2, run.currentWave().number());
    Run back = Run.restore(run.save());
    assertTrue(back.isEndless(), "endless mode is kept in the save");
    // ever harder: tougher cleaners and a higher goal, wave after wave
    WaveSpec last = WavePlan.wave(19, new Random(3)), on = WavePlan.wave(29, new Random(3));
    WaveSpec further = WavePlan.wave(39, new Random(3));
    assertTrue(on.healthScale() > last.healthScale() * 2);
    assertTrue(on.target() > last.target());
    assertTrue(further.target() > on.target());
    assertTrue(WavePlan.wave(25, new Random(3)).isBoss());
  }

  @Test
  void theSameSeedGivesTheSameRunWhateverHappensInBetween() {
    long seed = SeedCode.parse("PAINTER");
    assertEquals(seed, SeedCode.parse(" painter "), "a word is a seed, whatever its case");
    assertEquals(seed, SeedCode.parse(SeedCode.format(seed)), "a code stands for its seed");
    assertEquals(seed, SeedCode.parse(SeedCode.format(seed).toLowerCase().replace("-", " ")));
    assertTrue(SeedCode.format(seed).matches("[0-9A-Z]{4}-[0-9A-Z]{4}-[0-9A-Z]{5}"));
    Run a = new Run(seed, Paint.RED), b = new Run(seed, Paint.RED);
    b.earn(500);
    b.shop().reroll(b); // a reroll more in one of them
    b.shop().reroll(b);
    for (int i = 0; i < 6; i++) {
      assertEquals(a.currentWave().spawns(), b.currentWave().spawns());
      assertEquals(a.currentWave().colours(), b.currentWave().colours());
      a.finishWave(new WaveResult(1, 0.5, 0));
      b.finishWave(new WaveResult(1, 0.5, 0));
      assertEquals(a.shop().offers(), b.shop().offers(), "the shop of wave " + a.wave());
    }
  }

  @Test
  void anItemOnOfferShowsWhatItDoesForEachTool() {
    Run run = new Run(5, Paint.RED);
    Stats now = run.stats();
    Tool spray = new Tool(ToolType.SPRAY, 1), brush = new Tool(ToolType.BRUSH, 1);
    Tool.Change forBrush = brush.change(now, run.statsWith(ItemType.SABLE_BRUSH));
    Tool.Change forSpray = spray.change(now, run.statsWith(ItemType.SABLE_BRUSH));
    assertTrue(forBrush.damage() > 0.2 && forBrush.paint() > 0, "a sable brush helps a brush");
    assertTrue(forSpray.damage() < 0 && forSpray.paint() < 0, "and costs a spray can");
    Tool.Change longer = spray.change(now, run.statsWith(ItemType.LONG_HANDLE));
    assertEquals(0.25, longer.range(), 1e-9);
    assertTrue(longer.damage() < 0, "it shoots slower");
    assertFalse(spray.change(now, run.statsWith(ItemType.CLOVER)).matters(), "luck does nothing for a tool");
    assertEquals(now.damage, run.stats().damage, "looking changes nothing");
  }

  @Test
  void luckBringsOffersThatSuitWhatThePainterCarries() {
    Run run = new Run(9, Paint.RED); // the dabbler starts with a spray can
    ToolType carried = run.tools().get(0).type();
    assertEquals(2, run.of(carried), "one carried: two merge");
    assertTrue(run.of(ItemType.NOZZLE_SET) > 0, "more spraying suits a spray can");
    assertTrue(run.of(ItemType.SABLE_BRUSH) < 0, "less spraying does not");
    int[] plain = count(run, 0), lucky = count(run, 40);
    assertTrue(lucky[0] > plain[0] * 1.4, "the carried tool comes oftener: " + plain[0] + " -> " + lucky[0]);
    assertTrue(lucky[1] > plain[1] * 1.3, "items that help come oftener: " + plain[1] + " -> " + lucky[1]);
    assertTrue(lucky[2] < plain[2] * 0.8, "items that hurt come seldomer: " + plain[2] + " -> " + lucky[2]);
  }

  /** Offers drawn with {@code luck}: the carried tool, nozzle sets, sable brushes. */
  private static int[] count(Run run, double luck) {
    Random rnd = new Random(1);
    ToolType carried = run.tools().get(0).type();
    int[] n = new int[3];
    for (int i = 0; i < 20000; i++) {
      Offer o = run.shop().draw(5, rnd, luck);
      if (o instanceof Offer.ToolOffer t && t.tool().type() == carried) {
        n[0]++;
      } else if (o instanceof Offer.ItemOffer it && it.item() == ItemType.NOZZLE_SET) {
        n[1]++;
      } else if (o instanceof Offer.ItemOffer it && it.item() == ItemType.SABLE_BRUSH) {
        n[2]++;
      }
    }
    return n;
  }

  @Test
  void commissionsAskForTheWavesColours() {
    for (int n = 1; n <= 19; n++) {
      if (WavePlan.isBoss(n)) {
        continue;
      }
      for (long seed = 0; seed < 30; seed++) {
        WaveSpec w = WavePlan.wave(n, new Random(seed));
        Commission c = Commission.plan(n, w.colours(), w.target(), new Random(seed));
        if (w.colours().size() == 1) {
          assertTrue(c instanceof Commission.Share || c instanceof Commission.Hunt, "one colour: " + c);
        }
        if (c instanceof Commission.Mix m) {
          assertTrue(w.colours().stream().filter(p -> (p.mask & m.colour().mask) != 0).count() == 2,
              "a mix of two of the wave's colours: " + c);
        } else {
          assertTrue(w.colours().contains(c.colour()), "in a colour of the wave: " + c);
        }
        assertTrue(c.reward() > 0);
      }
    }
    Run run = new Run(3, Paint.RED);
    assertNotNull(run.commission());
    assertEquals(run.commission(), Run.restore(run.save()).commission(), "the same job after a reload");
  }

  @Test
  void aMetCommissionPaysAndFramesFiner() {
    PaintGrid grid = new PaintGrid(10, 10, 10);
    grid.paint(-25, 0, 26, Paint.RED, 1);
    grid.paint(25, 0, 26, Paint.BLUE, 1);
    java.util.function.ToIntFunction<Paint> none = p -> 0;
    assertTrue(new Commission.Share(Paint.RED, 0.2, 10).met(grid, none));
    assertFalse(new Commission.Share(Paint.RED, 0.6, 10).met(grid, none));
    assertTrue(new Commission.Balance(List.of(Paint.RED, Paint.BLUE), 0.2, 10).met(grid, none));
    assertFalse(new Commission.Balance(List.of(Paint.RED, Paint.YELLOW), 0.2, 10).met(grid, none));
    assertFalse(new Commission.Mix(Paint.PURPLE, 0.05, 10).met(grid, none));
    grid.paint(0, 0, 20, Paint.BLUE, 1); // blue over red in the middle: purple
    assertTrue(new Commission.Mix(Paint.PURPLE, 0.05, 10).met(grid, none));
    Commission hunt = new Commission.Hunt(Paint.YELLOW, 4, 10);
    assertEquals(0.5, hunt.progress(grid, p -> p == Paint.YELLOW ? 2 : 9), 1e-9);
    WaveResult met = new WaveResult(0.30, 0.25, 5, 20), plain = new WaveResult(0.30, 0.25, 5);
    assertEquals(plain.reward() + 20, met.reward());
    assertEquals(plain.frame().finer(), met.frame());
    assertEquals(5, new WaveResult(0.20, 0.25, 5, 20).reward(), "a lost wave pays no commission");
  }

  @Test
  void stubbornPaintNeverHoldsAll() {
    Run run = new Run(1, CharacterType.FRESCO_PAINTER, Paint.RED);
    run.addItem(ItemType.THICK_PIGMENT);
    run.addItem(ItemType.LINSEED_OIL);
    run.addItem(ItemType.LIME_PLASTER);
    assertEquals(Stats.MAX_CLEAN_RESIST, run.stats().cleanResist, 1e-9);
  }

  @Test
  void stressItemsFitTheLowerLimit() {
    // no single item more than doubles the stress resistance of a painter who starts with 12
    for (ItemType item : ItemType.values()) {
      for (Modifier m : item.modifiers()) {
        if (m.stat() == Stat.HEALTH) {
          assertTrue(Math.abs(m.amount()) <= new Stats().maxHealth * 0.75, item + " " + m.amount());
        }
        if (m.stat() == Stat.REGEN) {
          assertTrue(m.amount() * 40 <= new Stats().maxHealth * 0.5, item + " calms half the bar in a wave");
        }
      }
    }
  }

  @Test
  void aPainterOfOneColourIsNotSoldMixes() {
    Run run = new Run(4, CharacterType.PURIST, Paint.BLUE);
    Random rnd = new Random(2);
    for (int i = 0; i < 3000; i++) {
      if (run.shop().draw(9, rnd, 0) instanceof Offer.ItemOffer o) {
        assertNotEquals(ItemType.COLOR_THEORY, o.item());
        assertNotEquals(ItemType.PRUSSIAN_BLUE, o.item());
      }
    }
  }
}
