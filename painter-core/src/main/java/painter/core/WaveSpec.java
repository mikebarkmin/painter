package painter.core;

import java.util.List;

/**
 * One wave: how long it lasts, what share of the floor must be painted at its end (or, on a boss
 * wave, how accurate the copy of the {@link #template()} must be), who comes,
 * and the colours the painter has to paint with, in the order red, blue, yellow.
 */
public record WaveSpec(int number, double duration, double target, Template template,
    List<Spawn> spawns, double healthScale, List<Paint> colours) {

  public WaveSpec {
    colours = List.copyOf(colours);
    if (colours.isEmpty()) {
      throw new IllegalArgumentException("a wave needs a colour");
    }
  }

  /** {@code type} comes every {@code every} seconds once {@code from} seconds have passed, at most {@code max} at a time. */
  public record Spawn(EnemyType type, double every, double from, int max) {}

  /** Keep the boss entrance and all first spawn times. Repeat ordinary spawns 20% faster. */
  WaveSpec withHourglass() {
    List<Spawn> faster = this.spawns.stream().map(s -> s.type().role == EnemyType.Role.BOSS ? s
        : new Spawn(s.type(), s.every() / 1.2, s.from(), s.max())).toList();
    return new WaveSpec(this.number, this.duration + 10, this.target, this.template,
        faster, this.healthScale, this.colours);
  }

  public boolean isBoss() {
    return this.template != null;
  }

  /**
   * Whether enemies still come. Once a boss falls its escort flees and nothing more comes: the rest
   * of the wave is for finishing the copy in peace.
   */
  public boolean keepsSpawning(boolean bossDown) {
    return !(this.isBoss() && bossDown);
  }

  /** The boss of a boss wave, or null. */
  public EnemyType boss() {
    return this.spawns.stream().map(Spawn::type).filter(t -> t.role == EnemyType.Role.BOSS).findFirst().orElse(null);
  }

  /** The score the wave is judged by: coverage, or the copy's accuracy on a boss wave. */
  public double score(PaintGrid grid) {
    return this.isBoss() ? this.template.accuracy(grid) : grid.coverage();
  }
}
