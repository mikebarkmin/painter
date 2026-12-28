package painter.core;

/**
 * How a wave went, for the reward and the painting's frame.
 *
 * @param commission the drops a met commission pays, 0 when there was none or it was not met
 */
public record WaveResult(double score, double target, int drops, int commission) {

  public WaveResult(double score, double target, int drops) {
    this(score, target, drops, 0);
  }

  public boolean passed() {
    return this.score >= this.target;
  }

  /** One paint drop per point above the target. */
  public int overshootBonus() {
    return (int) Math.max(0, Math.round((this.score - this.target) * 100));
  }

  /** Whether a commission was met: it pays, and the frame is one finer. */
  public boolean commissionMet() {
    return this.commission > 0 && this.passed();
  }

  public int reward() {
    return this.drops + this.overshootBonus() + (this.commissionMet() ? this.commission : 0);
  }

  public FrameTier frame() {
    FrameTier frame = FrameTier.of(this.score, this.target);
    return this.commissionMet() ? frame.finer() : frame;
  }
}
