package painter.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * What the player has done across all runs: the achievements earned (which unlock painters and
 * items) and everything met so far (tools, items, enemies, painters played), by id as in
 * {@code tool:brush}, {@code item:beret}, {@code enemy:mop}, {@code painter:purist}.
 */
public final class Progress {

  private final Set<String> earned = new LinkedHashSet<>();
  private final Set<String> seen = new LinkedHashSet<>();

  public Progress() {}

  public Progress(Collection<String> earned, Collection<String> seen) {
    this.earned.addAll(earned);
    this.seen.addAll(seen);
  }

  public Set<String> earned() {
    return Set.copyOf(this.earned);
  }

  public Set<String> seen() {
    return Set.copyOf(this.seen);
  }

  public boolean has(String achievement) {
    return this.earned.contains(achievement);
  }

  public boolean has(Achievement achievement) {
    return this.has(achievement.id());
  }

  /** Notes something met; true when it is new. */
  public boolean see(String id) {
    return this.seen.add(id);
  }

  public boolean hasSeen(String id) {
    return this.seen.contains(id);
  }

  public boolean isUnlocked(CharacterType c) {
    return c.unlock == null || this.has(c.unlock);
  }

  public boolean isUnlocked(ItemType item) {
    CharacterType c = CharacterType.unlockingItem(item);
    return c == null || this.has(c.winAchievement());
  }

  /** The items the shop does not offer yet. */
  public Set<ItemType> lockedItems() {
    Set<ItemType> locked = EnumSet.noneOf(ItemType.class);
    for (ItemType i : ItemType.values()) {
      if (!this.isUnlocked(i)) {
        locked.add(i);
      }
    }
    return locked;
  }

  /** Earlier profiles had five starters and the full tool pool. Preserve those and all earned palettes. */
  public void migrateOriginalProfile() {
    this.earned.add(Achievement.CLIENT.id());
    this.earned.add(Achievement.FINE_LINES.id());
    if (this.has("wave_10")) {
      this.earned.add(Achievement.TRIO.id());
      this.earned.add(Palette.SEASIDE.unlock);
    }
    if (this.has("first_boss")) {
      this.earned.add(Palette.AUTUMN.unlock);
    }
    if (this.has("gallery_5")) {
      this.earned.add(Palette.FRESCO.unlock);
    }
    for (CharacterType c : CharacterType.values()) {
      this.earned.add("tool_" + c.id);
      if (this.has(c.winAchievement())) {
        this.earned.add(Palette.JEWEL.unlock);
      }
    }
  }

  public boolean hasRewardTool(CharacterType painter) {
    return this.has("tool_" + painter.id);
  }

  public Set<ToolType> lockedTools() {
    Set<ToolType> locked = EnumSet.noneOf(ToolType.class);
    for (CharacterType c : CharacterType.values()) {
      if (!this.hasRewardTool(c)) {
        locked.add(c.rewardTool());
      }
    }
    return locked;
  }

  /** Keep credit for each painter just once, even after reloading the same wave. */
  private int countPainters(String prefix) {
    int count = 0;
    for (CharacterType c : CharacterType.values()) {
      if (this.has(prefix + c.id)) {
        count++;
      }
    }
    return count;
  }

  public String goal(Achievement a) {
    return a == Achievement.TRIO && !this.has(a)
        ? a.text() + " (" + this.countPainters("ten_") + "/3)" : a.text();
  }

  public String goal(Palette palette) {
    return palette.unlockText() + switch (palette) {
      case SEASIDE -> " (" + this.countPainters("fifteen_") + "/2)";
      case JEWEL -> " (" + this.countPainters("win_") + "/3)";
      default -> "";
    };
  }

  /** Notes a finished wave; returns the achievements earned for the first time. */
  public List<Achievement> afterWave(CharacterType painter, int number, WaveResult result, boolean hurt) {
    if (!result.passed()) {
      return List.of();
    }
    if (number == 7) {
      this.earned.add("tool_" + painter.id);
    }
    if (number == 9) {
      this.earned.add("ten_" + painter.id);
    }
    if (number == 10) {
      this.earned.add(Palette.AUTUMN.unlock);
    }
    if (number == 15) {
      this.earned.add("fifteen_" + painter.id);
      if (this.countPainters("fifteen_") >= 2) {
        this.earned.add(Palette.SEASIDE.unlock);
      }
    }
    List<Achievement> fresh = new ArrayList<>();
    for (Achievement a : Achievement.afterWave(painter, number, result, hurt, this.countPainters("ten_"))) {
      if (this.earned.add(a.id())) {
        fresh.add(a);
      }
    }
    return fresh;
  }

  /** Notes a won run; true when it is the first win with this painter (and so unlocks their item). */
  public boolean afterWin(CharacterType c) {
    boolean fresh = this.earned.add(c.winAchievement());
    if (this.countPainters("win_") >= 3) {
      this.earned.add(Palette.JEWEL.unlock);
    }
    return fresh;
  }

  /**
   * Notes a run won with a curator: the gallery accepted it. True when it is the first time (and so
   * unlocks the next curator).
   */
  public boolean accepted(Curator curator) {
    return this.earned.add(curator.acceptedAchievement());
  }

  public boolean afterStar(long distinctRuns) {
    return distinctRuns >= 3 && this.earned.add(Palette.FRESCO.unlock);
  }

  public boolean isUnlocked(Palette palette) {
    return palette.unlock == null || this.has(palette.unlock);
  }

  /** The palettes a finished wave or run unlocked: those that were locked before. */
  public java.util.List<Palette> unlockedSince(Set<Palette> before) {
    return java.util.Arrays.stream(Palette.values()).filter(p -> !before.contains(p) && this.isUnlocked(p)).toList();
  }

  /** The palettes that can be chosen now. */
  public Set<Palette> unlockedPalettes() {
    Set<Palette> open = EnumSet.noneOf(Palette.class);
    for (Palette p : Palette.values()) {
      if (this.isUnlocked(p)) {
        open.add(p);
      }
    }
    return open;
  }

  public boolean isUnlocked(Curator curator) {
    return curator.previous() == null || this.has(curator.previous().acceptedAchievement());
  }
}
