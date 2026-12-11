package painter.core;

import java.util.List;

/**
 * One wave: how long it lasts, what share of the floor must be painted at its end (or, on a boss
 * wave, how accurate the copy of the {@link #template()} must be), the client's wish and who comes.
 */
public record WaveSpec(int number, double duration, double target, Commission commission, Template template,
    List<Spawn> spawns, double healthScale) {

  /** {@code type} comes every {@code every} seconds once {@code from} seconds have passed, at most {@code max} at a time. */
  public record Spawn(EnemyType type, double every, double from, int max) {}

  public boolean isBoss() {
    return this.template != null;
  }

  /** The score the wave is judged by: coverage, or the copy's accuracy on a boss wave. */
  public double score(PaintGrid grid) {
    return this.isBoss() ? this.template.accuracy(grid) : grid.coverage();
  }
}
