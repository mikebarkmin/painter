package painter.game;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openpatch.scratch.save.SaveData;
import painter.core.CharacterType;
import painter.core.ItemType;
import painter.core.Paint;
import painter.core.Palette;
import painter.core.Run;
import painter.core.WaveResult;

class ProfileTest {
  private static final String ROOT = "scratch4j.saveDataRoot";
  private String previous;

  @BeforeEach
  void isolate(@TempDir Path temp) {
    previous = System.setProperty(ROOT, temp.toString());
  }

  @AfterEach
  void restore() {
    if (previous == null) {
      System.clearProperty(ROOT);
    } else {
      System.setProperty(ROOT, previous);
    }
  }

  @Test
  void paintingDefaultsToMouseAndRemembersBothChoices() {
    Settings settings = Settings.load();
    assertFalse(settings.autoPaint());
    settings.setAutoPaint(true);
    settings.save();
    Settings reloaded = Settings.load();
    assertTrue(reloaded.autoPaint());
    reloaded.setAutoPaint(false);
    reloaded.save();
    assertFalse(Settings.load().autoPaint());
  }

  @Test
  void offeredGearDoesNotCountAndCarriedGearSurvivesReload() {
    Profile profile = Profile.load();
    Run run = new Run(42, Paint.RED);
    profile.applyLocks(run);
    run.finishWave(new WaveResult(.5, .2, 200));
    profile.seeRun(run);
    assertTrue(run.shop().reroll(run));
    profile.seeRun(run);
    assertEquals(Set.of("painter:dabbler", "tool:spray"), Profile.load().progress().seen());
    run.addItem(ItemType.BERET);
    profile.seeRun(run);
    assertTrue(Profile.load().progress().hasSeen("item:beret"));
    assertEquals(9, Profile.load().progress().lockedTools().size());
  }

  @Test
  void waveSevenAnnouncesOneNewToolAndPersistsIt() {
    Profile profile = Profile.load();
    Run run = new Run(42, Paint.RED);
    profile.applyLocks(run);
    WaveResult pass = new WaveResult(.8, .3, 10);
    while (run.wave() < 7) {
      run.finishWave(pass);
    }
    profile.afterWave(run, pass, true);
    assertEquals(1, profile.takeFresh().size());
    profile = Profile.load();
    assertTrue(profile.progress().hasRewardTool(CharacterType.DABBLER));
    profile.afterWave(run, pass, true);
    assertTrue(profile.takeFresh().isEmpty());
  }

  @Test
  void unversionedSaveRetainsEarlierRewards() throws Exception {
    Profile.Data data = new Profile.Data();
    data.earned = new String[] {"first_boss", "wave_10"};
    new SaveData<>("painter.game", "profile", Profile.Data.class).save(data);
    Profile.load().save();
    var progress = Profile.load().progress();
    assertTrue(progress.isUnlocked(CharacterType.SKETCHER));
    assertTrue(progress.isUnlocked(Palette.SEASIDE));
    assertTrue(progress.lockedTools().isEmpty());
  }
}
