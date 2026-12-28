package painter.game;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.openpatch.scratch.save.SaveData;
import painter.core.Achievement;
import painter.core.CharacterType;
import painter.core.Lang;
import painter.core.Progress;
import painter.core.Run;
import painter.core.WaveResult;

/**
 * What the player has done over all games, kept in its own save: the achievements earned and
 * everything met, for unlocking painters and items and for the collection. What was unlocked last
 * waits in {@link #fresh} until a screen has shown it.
 */
public final class Profile {

  /** The save file's content. Public fields: SaveData writes them as JSON. */
  public static class Data {
    public int version;
    public String[] earned = new String[0];
    public String[] seen = new String[0];
    /** The furthest wave an endless run reached. */
    public int deepest;
  }

  private final SaveData<Data> saves;
  private final Progress progress;
  /** Lines about what was just unlocked, for the next screen to show. */
  private final List<String> fresh = new ArrayList<>();
  private int deepest;

  private Profile(SaveData<Data> saves, Progress progress) {
    this.saves = saves;
    this.progress = progress;
  }

  public static Profile load() {
    SaveData<Data> saves = new SaveData<>("painter.game", "profile", Data.class);
    Data data;
    try {
      data = saves.loadOrDefault(Data::new);
    } catch (IOException e) {
      System.err.println("The profile could not be read, starting a new one: " + e.getMessage());
      data = new Data();
    }
    Profile profile = new Profile(saves, new Progress(List.of(data.earned), List.of(data.seen)));
    if (data.version == 0 && (data.earned.length > 0 || data.seen.length > 0 || data.deepest > 0)) {
      profile.progress.migrateOriginalProfile();
    }
    profile.deepest = data.deepest;
    return profile;
  }

  public Progress progress() {
    return this.progress;
  }

  /** Notes things met in the arena or the shop; saved with the next wave's end. */
  public void see(String... ids) {
    for (String id : ids) {
      this.progress.see(id);
    }
  }

  /** Only gear actually carried counts. A shop reroll cannot fill the collection. */
  public void seeRun(Run run) {
    boolean fresh = this.progress.see("painter:" + run.character().id);
    for (var tool : run.tools()) {
      fresh |= this.progress.see("tool:" + tool.type().id());
    }
    for (var item : run.items()) {
      fresh |= this.progress.see("item:" + item.id());
    }
    if (fresh) {
      this.save();
    }
  }

  /** A wave ended: notes what it earned and keeps it all. */
  public void afterWave(Run run, WaveResult result, boolean hurt) {
    CharacterType painter = run.character();
    boolean hadTool = this.progress.hasRewardTool(painter);
    var palettes = this.progress.unlockedPalettes();
    for (Achievement a : this.progress.afterWave(painter, run.wave(), result, hurt)) {
      this.fresh.add(Lang.t("unlock.painter", a.unlocks().label()));
    }
    if (!hadTool && this.progress.hasRewardTool(painter)) {
      run.shop().lockTools(this.progress.lockedTools());
      this.fresh.add(Lang.t("unlock.tool", painter.rewardTool().label()));
    }
    this.notePalettes(palettes);
    this.save();
  }

  public void afterStar(long distinctRuns) {
    var palettes = this.progress.unlockedPalettes();
    if (this.progress.afterStar(distinctRuns)) {
      this.notePalettes(palettes);
      this.save();
    }
  }

  private void notePalettes(java.util.Set<painter.core.Palette> before) {
    for (painter.core.Palette p : this.progress.unlockedSince(before)) {
      this.fresh.add(Lang.t("palette.unlocked", p.label()));
    }
  }

  /** A run was won: the painter's item comes into the shop, and the next curator wants to see more. */
  public void afterWin(CharacterType c, painter.core.Curator curator) {
    var palettes = this.progress.unlockedPalettes();
    if (this.progress.afterWin(c)) {
      this.fresh.add(Lang.t("unlock.item", c.winItem.label()));
    }
    if (this.progress.accepted(curator) && curator.ordinal() + 1 < painter.core.Curator.values().length) {
      painter.core.Curator next = painter.core.Curator.values()[curator.ordinal() + 1];
      this.fresh.add(Lang.t("unlock.curator", next.label()));
    }
    this.notePalettes(palettes);
    this.save();
  }

  /** An endless run ended at {@code wave}: keeps it if it went furthest. Returns the furthest yet. */
  public int afterEndless(int wave) {
    if (wave > this.deepest) {
      this.deepest = wave;
      this.save();
    }
    return this.deepest;
  }

  /** The tools and items a new or continued run must not be offered yet. */
  public void applyLocks(Run run) {
    run.lockItems(this.progress.lockedItems());
    run.shop().lockTools(this.progress.lockedTools());
  }

  /** What was unlocked since the last call, one line each. */
  public List<String> takeFresh() {
    List<String> lines = List.copyOf(this.fresh);
    this.fresh.clear();
    return lines;
  }

  public void save() {
    Data data = new Data();
    data.version = 1;
    data.earned = this.progress.earned().toArray(String[]::new);
    data.seen = this.progress.seen().toArray(String[]::new);
    data.deepest = this.deepest;
    try {
      this.saves.save(data);
    } catch (IOException e) {
      System.err.println("The profile could not be saved: " + e.getMessage());
    }
  }
}
