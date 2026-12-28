package painter.core;

/**
 * The ways of putting paint down. Every tool works with one; the painter's skill in it (a stat,
 * 1 at the start) makes those tools hit harder and paint more.
 */
public enum Technique {
  SPRAYING, SPLASHING, BRUSHWORK, SPREADING, DABBING;

  public String label() {
    return Lang.t("technique." + this.name().toLowerCase());
  }
}
