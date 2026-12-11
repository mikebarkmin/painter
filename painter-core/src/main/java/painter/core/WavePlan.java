package painter.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The waves of a run: harder and busier as they go, a boss every fifth. */
public final class WavePlan {

  public static final int WAVES = 20;

  private WavePlan() {}

  public static boolean isBoss(int n) {
    return n % 5 == 0;
  }

  public static WaveSpec wave(int n, Random rnd) {
    double healthScale = 1 + 0.12 * (n - 1);
    List<WaveSpec.Spawn> spawns = new ArrayList<>();
    double pace = Math.max(0.45, 1 - 0.035 * (n - 1)); // spawn intervals shrink
    spawns.add(new WaveSpec.Spawn(EnemyType.MOP, 2.2 * pace, 1, 6 + n));
    if (n >= 3) {
      spawns.add(new WaveSpec.Spawn(EnemyType.SQUEEGEE, 6 * pace, 8, 2 + n / 3));
    }
    if (n >= 4) {
      spawns.add(new WaveSpec.Spawn(EnemyType.SPONGE, 11 * pace, 12, 1 + n / 4));
    }
    if (n >= 6) {
      spawns.add(new WaveSpec.Spawn(EnemyType.GRAFFITI_KID, 5 * pace, 5, 2 + n / 3));
    }
    if (n >= 8) {
      spawns.add(new WaveSpec.Spawn(EnemyType.DRIP_BUCKET, 12 * pace, 15, 1 + n / 5));
    }
    if (n >= 11) {
      spawns.add(new WaveSpec.Spawn(EnemyType.BUCKET, 16 * pace, 20, 1 + n / 7));
    }
    if (isBoss(n)) {
      spawns.add(0, new WaveSpec.Spawn(EnemyType.GRID_MASTER, 1e9, 2, 1));
      double accuracy = Math.min(0.8, 0.55 + 0.05 * (n / 5 - 1));
      return new WaveSpec(n, 75, accuracy, null, Template.gridMaster(), spawns, healthScale);
    }
    double target = Math.min(0.68, 0.25 + 0.022 * (n - 1));
    double duration = Math.min(70, 40 + 2 * n);
    Commission commission = n >= 3 && (n >= 6 || rnd.nextBoolean()) ? commission(n, rnd) : null;
    return new WaveSpec(n, duration, target, commission, null, spawns, healthScale);
  }

  static Commission commission(int n, Random rnd) {
    int reward = 10 + 2 * n;
    int kinds = n >= 6 ? 4 : 2;
    return switch (rnd.nextInt(kinds)) {
      case 0 -> new Commission.ColorShare(Paint.PRIMARIES[rnd.nextInt(3)], 0.15 + 0.01 * n, reward);
      case 1 -> new Commission.Corners(0.35 + 0.01 * n, reward);
      case 2 -> new Commission.NoRivalPaint(reward);
      default -> new Commission.Mixed(new Paint[] {Paint.PURPLE, Paint.ORANGE, Paint.GREEN}[rnd.nextInt(3)],
          0.06 + 0.005 * n, reward + 6);
    };
  }
}
