package painter.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Something done in a run that unlocks a painter. A win with a painter is an achievement too
 * ({@link CharacterType#winAchievement()}); it unlocks that painter's item.
 */
public enum Achievement {
  CLIENT,
  FIRST_BOSS,
  HALF_FLOOR,
  UNSCATHED,
  FINE_LINES,
  TRIO;

  public String id() {
    return this.name().toLowerCase(java.util.Locale.ROOT);
  }

  public String label() {
    return Lang.t("achievement." + this.id());
  }

  /** What to do for it. */
  public String text() {
    return Lang.t("achievement." + this.id() + ".text");
  }

  /** The painter it unlocks. */
  public CharacterType unlocks() {
    for (CharacterType c : CharacterType.values()) {
      if (c.unlock == this) {
        return c;
      }
    }
    throw new IllegalStateException(this + " unlocks nobody");
  }

  static List<Achievement> afterWave(CharacterType painter, int number, WaveResult result,
      boolean hurt, int paintersAtTen) {
    List<Achievement> earned = new ArrayList<>();
    if (!result.passed()) {
      return earned;
    }
    boolean boss = WavePlan.isBoss(number);
    if (painter == CharacterType.DABBLER && number >= 3 && result.commissionMet()) {
      earned.add(CLIENT);
    }
    if (boss) {
      earned.add(FIRST_BOSS);
    }
    if (painter == CharacterType.MURALIST && !boss && result.score() >= 0.5) {
      earned.add(HALF_FLOOR);
    }
    if (painter == CharacterType.POINTILLIST && number >= 3 && !hurt) {
      earned.add(UNSCATHED);
    }
    if (painter == CharacterType.CALLIGRAPHER && number == 10) {
      earned.add(FINE_LINES);
    }
    if (paintersAtTen >= 3) {
      earned.add(TRIO);
    }
    return earned;
  }
}
