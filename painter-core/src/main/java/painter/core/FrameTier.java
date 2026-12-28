package painter.core;

/** The frame a finished wave's painting gets: the better the wave, the finer the frame. */
public enum FrameTier {
  WOOD, SILVER, GOLD, ORNATE;

  public String label() {
    return Lang.t("frame." + this.id());
  }

  /** From how far the score beat the target. */
  public static FrameTier of(double score, double target) {
    double margin = score - target;
    if (margin >= 0.22) {
      return ORNATE;
    }
    if (margin >= 0.12) {
      return GOLD;
    }
    if (margin >= 0.05) {
      return SILVER;
    }
    return WOOD;
  }

  /** The next finer frame (ornate stays ornate). */
  public FrameTier finer() {
    return values()[Math.min(values().length - 1, this.ordinal() + 1)];
  }

  public String id() {
    return this.name().toLowerCase();
  }
}
