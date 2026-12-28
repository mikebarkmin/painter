package painter.core;

import static org.junit.jupiter.api.Assertions.*;
import static painter.core.CharacterType.*;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ProgressTest {
  private static final WaveResult PASS = new WaveResult(.5, .3, 0, 5);
  private static final WaveResult FAIL = new WaveResult(.5, .6, 0, 5);

  private static List<CharacterType> roster(Progress progress) {
    return Arrays.stream(CharacterType.values()).filter(progress::isUnlocked).toList();
  }

  private static void perfectRun(Progress progress, CharacterType painter) {
    assertTrue(progress.isUnlocked(painter));
    for (int wave = 1; wave <= WavePlan.WAVES; wave++) {
      boolean boss = WavePlan.isBoss(wave);
      progress.afterWave(painter, wave, new WaveResult(1, .5, 0, boss ? 0 : 5), false);
    }
    progress.afterWin(painter);
    progress.afterStar(1);
  }

  @Test
  void evenAPerfectFirstRunLeavesSomethingToEarn() {
    for (CharacterType starter : List.of(DABBLER, MURALIST, POINTILLIST)) {
      Progress p = new Progress();
      assertEquals(List.of(DABBLER, MURALIST, POINTILLIST), roster(p));
      assertEquals(17, ToolType.values().length - p.lockedTools().size());
      perfectRun(p, starter);
      assertEquals(5, roster(p).size());
      assertTrue(p.isUnlocked(CALLIGRAPHER));
      assertEquals(Set.of(Palette.MATISSE, Palette.AUTUMN), p.unlockedPalettes());
      assertEquals(8, p.lockedTools().size());
      assertTrue(p.hasRewardTool(starter));
    }
  }

  @Test
  void replayingOnePainterNeverCountsAsSeveral() {
    Progress p = new Progress();
    perfectRun(p, DABBLER);
    p = new Progress(p.earned(), p.seen());
    perfectRun(p, DABBLER);
    assertFalse(p.isUnlocked(Palette.SEASIDE));
    perfectRun(p, MURALIST);
    assertTrue(p.isUnlocked(Palette.SEASIDE));
    assertFalse(p.isUnlocked(SKETCHER));
    assertFalse(p.isUnlocked(Palette.JEWEL));
    perfectRun(p, POINTILLIST);
    assertTrue(p.isUnlocked(SKETCHER));
    assertTrue(p.isUnlocked(Palette.JEWEL));
    assertFalse(p.isUnlocked(PURIST));
    perfectRun(p, CALLIGRAPHER);
    assertEquals(List.of(CharacterType.values()), roster(p));
    for (CharacterType c : CharacterType.values()) {
      perfectRun(p, c);
    }
    assertTrue(p.lockedTools().isEmpty());
    assertTrue(p.lockedItems().isEmpty());
  }

  @Test
  void challengesRequireTheRightPainterAndASuccessfulWave() {
    Progress p = new Progress();
    for (int w = 1; w <= 20; w++) {
      for (CharacterType c : CharacterType.values()) {
        assertTrue(p.afterWave(c, w, FAIL, false).isEmpty());
      }
    }
    assertTrue(p.earned().isEmpty());
    assertTrue(p.afterWave(DABBLER, 2, PASS, false).isEmpty());
    assertTrue(p.afterWave(DABBLER, 3, new WaveResult(.6, .3, 0), false).isEmpty());
    assertTrue(p.afterWave(POINTILLIST, 3, PASS, true).isEmpty());
    assertEquals(List.of(Achievement.CLIENT), p.afterWave(DABBLER, 3, PASS, false));
    assertEquals(List.of(Achievement.UNSCATHED), p.afterWave(POINTILLIST, 3, PASS, false));
    assertEquals(List.of(Achievement.FIRST_BOSS), p.afterWave(MURALIST, 5, PASS, false));
    assertEquals(List.of(Achievement.HALF_FLOOR), p.afterWave(MURALIST, 6, PASS, false));
  }

  @Test
  void specialistToolsOnlyEnterThePoolAfterTheirMilestone() {
    Progress p = new Progress();
    Shop shop = new Shop();
    Random random = new Random(42);
    for (int wave : List.of(6, 7)) {
      p.afterWave(DABBLER, wave, PASS, true);
      shop.lockTools(p.lockedTools());
      Set<ToolType> seen = java.util.EnumSet.noneOf(ToolType.class);
      for (int i = 0; i < 2000; i++) {
        if (shop.draw(12, random) instanceof Offer.ToolOffer o) {
          seen.add(o.tool().type());
        }
      }
      assertEquals(wave == 7, seen.contains(DABBLER.rewardTool()));
      assertEquals(wave == 7 ? 18 : 17, seen.size());
      assertTrue(java.util.Collections.disjoint(seen, p.lockedTools()));
    }
  }

  @Test
  void legacyProfilesKeepTheirRosterToolsAndPalettes() {
    Progress p = new Progress(List.of("first_boss", "wave_10", "gallery_5", "win_purist"), List.of("item:beret"));
    p.migrateOriginalProfile();
    assertEquals(7, roster(p).size());
    assertTrue(p.isUnlocked(SKETCHER));
    assertTrue(p.isUnlocked(PURIST));
    assertTrue(p.isUnlocked(SPRAYER));
    assertTrue(p.isUnlocked(PURIST.winItem));
    assertTrue(p.lockedTools().isEmpty());
    assertTrue(p.hasSeen("item:beret"));
    assertEquals(Set.of(Palette.values()), p.unlockedPalettes());
  }
}
