package painter.core;

/** How a wave went, for the reward and the painting's frame. */
public record WaveResult(double score, double target, boolean commissionMet, int commissionReward, int drops) {

  public boolean passed() {
    return this.score >= this.target;
  }

  /** One paint drop per point above the target. */
  public int overshootBonus() {
    return (int) Math.max(0, Math.round((this.score - this.target) * 100));
  }

  public int reward() {
    return this.drops + this.overshootBonus() + (this.commissionMet ? this.commissionReward : 0);
  }

  public FrameTier frame() {
    return FrameTier.of(this.score, this.target, this.commissionMet);
  }
}
