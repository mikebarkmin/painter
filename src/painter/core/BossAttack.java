package painter.core;

import java.util.ArrayList;
import java.util.List;

/** A sequence of marks fixed at announcement time. Both the warning and impact use these bounds. */
public record BossAttack(List<Mark> marks, double cooldown, int stress) {
  /** WHITE: a stamp of white that clears wet and dry paint; WASH: lifts wet paint; ERASE: a round wipe. */
  public enum Effect { WHITE, WASH, ERASE }

  /** Times in seconds from the start of the sequence. Eraser marks are circles. */
  public record Mark(Effect effect, double x, double y, double width, double height, double delay) {
    public boolean covers(double px, double py) {
      double dx = Math.abs(px - this.x), dy = Math.abs(py - this.y);
      if (this.effect == Effect.ERASE) {
        return dx * dx + dy * dy <= this.width * this.width / 4;
      }
      return dx <= this.width / 2 && dy <= this.height / 2;
    }
  }

  public BossAttack {
    marks = List.copyOf(marks);
  }

  /** Losing health shortens the pause between attacks, never the warning itself. */
  public static BossAttack plan(EnemyType boss, PaintGrid grid, double x, double y, int turn, double healthShare) {
    double pace = 1 + 0.45 * (1 - healthShare);
    return switch (boss) {
      case STAMP_BARON -> new BossAttack(List.of(
          new Mark(Effect.WHITE, x, y, 132, 96, 1),
          new Mark(Effect.WHITE, -x, -y, 132, 96, 1.65)), 5 / pace, 3);
      case TIDE_KEEPER -> tide(grid, x, y, turn, pace);
      case BLOOM_THIEF -> bloom(x, y, turn, pace);
      default -> throw new IllegalArgumentException("No mark sequence for " + boss);
    };
  }

  /** Three successive breakers. Shift the opening towards the middle near either edge. */
  private static BossAttack tide(PaintGrid grid, double x, double y, int turn, double pace) {
    double hw = grid.width() / 2, hh = grid.height() / 2;
    int direction = turn % 2 == 0 ? 1 : -1;
    double gap = x + direction * 108;
    if (Math.abs(gap) > hw - 84) {
      gap = x - direction * 108;
    }
    double cy = Math.clamp(y, -hh + 108, hh - 108);
    List<Mark> marks = new ArrayList<>();
    for (int i = 0; i < 3; i++) {
      double row = cy + direction * (i - 1) * 72;
      double delay = 1.15 + i * 0.35;
      double left = hw + gap - 70, right = hw - gap - 70;
      if (left > 0) {
        marks.add(new Mark(Effect.WASH, -hw + left / 2, row, left, 72, delay));
      }
      if (right > 0) {
        marks.add(new Mark(Effect.WASH, hw - right / 2, row, right, 72, delay));
      }
    }
    return new BossAttack(marks, 6.5 / pace, 3);
  }

  /** Wait inside the flower until its petals fall, then leave before the centre closes. */
  private static BossAttack bloom(double x, double y, int turn, double pace) {
    List<Mark> marks = new ArrayList<>();
    for (int i = 0; i < 6; i++) {
      double a = i * Math.PI / 3 + turn * Math.PI / 6;
      marks.add(new Mark(Effect.ERASE, x + 104 * Math.cos(a), y + 104 * Math.sin(a), 96, 96, 1));
    }
    marks.add(new Mark(Effect.ERASE, x, y, 132, 132, 1.95));
    return new BossAttack(marks, 5.8 / pace, 4);
  }
}
