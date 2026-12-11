package painter.core;

/** The frame a finished wave's painting gets: the better the wave, the finer the frame. */
public enum FrameTier {
  WOOD("Wooden frame"), SILVER("Silver frame"), GOLD("Gold frame"), ORNATE("Ornate gold frame");

  public final String label;

  FrameTier(String label) {
    this.label = label;
  }

  /** From how far the score beat the target, plus a bonus for a met commission. */
  public static FrameTier of(double score, double target, boolean commissionMet) {
    double margin = score - target + (commissionMet ? 0.1 : 0);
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

  public String id() {
    return this.name().toLowerCase();
  }
}
