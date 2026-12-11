package painter.core;

/** A client's wish for a wave, paid extra when met at the end of the wave. */
public sealed interface Commission {

  String description();

  /** How far along the wish is, 0 to 1. */
  double progress(PaintGrid grid);

  default boolean met(PaintGrid grid) {
    return this.progress(grid) >= 1;
  }

  int reward();

  /** At least {@code min} of the floor in a colour that contains {@code primary}. */
  record ColorShare(Paint primary, double min, int reward) implements Commission {
    public String description() {
      return Math.round(this.min * 100) + "% " + this.primary.label.toLowerCase() + " (mixes count)";
    }

    public double progress(PaintGrid grid) {
      return Math.min(1, grid.share(this.primary) / this.min);
    }
  }

  /** Every corner of the arena (a quarter of its width and height) covered to {@code min}. */
  record Corners(double min, int reward) implements Commission {
    public String description() {
      return "All four corners " + Math.round(this.min * 100) + "% painted";
    }

    public double progress(PaintGrid grid) {
      double q = 0.25;
      double worst = Math.min(Math.min(grid.coverage(0, 0, q, q), grid.coverage(1 - q, 0, 1, q)),
          Math.min(grid.coverage(0, 1 - q, q, 1), grid.coverage(1 - q, 1 - q, 1, 1)));
      return Math.min(1, worst / this.min);
    }
  }

  /** No rival paint left on the floor. */
  record NoRivalPaint(int reward) implements Commission {
    public String description() {
      return "Leave no rival paint";
    }

    public double progress(PaintGrid grid) {
      return grid.enemyCells() == 0 ? 1 : Math.max(0, 1 - grid.enemyShare() * 20);
    }
  }

  /** At least {@code min} of the floor in exactly the mixed colour {@code mix}. */
  record Mixed(Paint mix, double min, int reward) implements Commission {
    public String description() {
      return Math.round(this.min * 100) + "% pure " + this.mix.label.toLowerCase();
    }

    public double progress(PaintGrid grid) {
      return Math.min(1, grid.shareExact(this.mix) / this.min);
    }
  }
}
