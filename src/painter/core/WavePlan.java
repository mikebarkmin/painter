package painter.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The waves of a run: harder and busier as they go, a boss every fifth. */
public final class WavePlan {

  public static final int WAVES = 20;

  /**
   * How much bigger the arena's floor is than the window the shares were first balanced on (1.2
   * times each way): painting a share of it takes that much more paint, so the shares asked for
   * are divided by it.
   */
  static final double ROOM = 1.44;

  /** Each boss wave draws from its own pool using the wave seed kept in the save. */
  private static final List<List<EnemyType>> BOSSES = List.of(
      List.of(EnemyType.GRID_MASTER, EnemyType.STAMP_BARON),
      List.of(EnemyType.DOT_QUEEN, EnemyType.TIDE_KEEPER),
      List.of(EnemyType.SMUDGER, EnemyType.BLOOM_THIEF),
      List.of(EnemyType.CRITIC));

  private WavePlan() {}

  /** The masterpiece a boss makes the painter copy, every shape outlined in black. */
  public static Template template(EnemyType boss) {
    return plainTemplate(boss).outlined();
  }

  private static Template plainTemplate(EnemyType boss) {
    return switch (boss) {
      case DOT_QUEEN -> Template.dotQueen();
      case SMUDGER -> Template.smudger();
      case CRITIC -> Template.critic();
      case GRID_MASTER -> Template.gridMaster();
      case STAMP_BARON -> Template.stampBaron();
      case TIDE_KEEPER -> Template.tideKeeper();
      case BLOOM_THIEF -> Template.bloomThief();
      default -> throw new IllegalArgumentException("Not a boss: " + boss);
    };
  }

  /** The wave each kind of cleaner first comes in (mops from the start). */
  public static int firstWave(EnemyType type) {
    return switch (type) {
      case SQUEEGEE -> 3;
      case FEATHER_DUSTER -> 4;
      case SPONGE -> 6;
      case GRAFFITI_KID -> 8;
      case SPRAY_BOTTLE -> 9;
      case DRIP_BUCKET -> 11;
      case SOAP_BUBBLE -> 12;
      case BUCKET -> 14;
      case VACUUM -> 16;
      default -> 1;
    };
  }

  /**
   * Adds a kind of cleaner from wave {@code first} on: one at a time in its first wave, one more
   * every second wave after, up to {@code most}. It comes later in its first wave, too.
   */
  private static void introduce(List<WaveSpec.Spawn> spawns, int n, int first, EnemyType type, double every,
      double from, double most) {
    if (n < first || firstWave(type) != first) {
      return;
    }
    int since = n - first;
    int max = (int) Math.max(1, Math.min(Math.round(most), 1 + since / 2));
    spawns.add(new WaveSpec.Spawn(type, since == 0 ? every * 1.5 : every, since == 0 ? from + 10 : from, max));
  }

  /**
   * How much longer fresh paint stays wet in wave {@code n}: a third longer in the first wave,
   * easing to the usual time by wave 6, so cleaners catch more of it early on.
   */
  public static double wetScale(int n) {
    return 1 + 0.3 * Math.max(0, 6 - n) / 5;
  }

  public static boolean isBoss(int n) {
    return n % 5 == 0;
  }

  public static WaveSpec wave(int n, Random rnd) {
    return wave(n, rnd, Curator.JUNIOR);
  }

  /** Wave {@code n} as the curator wants it: a stricter one asks more and sends more. */
  public static WaveSpec wave(int n, Random rnd, Curator curator) {
    return wave(n, rnd, curator, null);
  }

  static WaveSpec wave(int n, Random rnd, Curator curator, Paint only) {
    // past the last wave (endless) each wave's cleaners are tougher and more, and it asks a little more
    int beyond = Math.max(0, n - WAVES);
    double healthScale = (1 + 0.12 * (n - 1)) * curator.health * Math.pow(1.1, beyond);
    List<WaveSpec.Spawn> spawns = new ArrayList<>();
    // spawn intervals shrink over the waves, and with a stricter curator
    double pace = Math.max(0.45, 1 - 0.035 * (n - 1)) * curator.pace;
    double more = (1 + 0.08 * beyond) / curator.pace; // and more may be about at once
    spawns.add(new WaveSpec.Spawn(EnemyType.MOP, 2.2 * pace, 1, (int) Math.round((6 + n) * more)));
    // a new kind of cleaner every wave or two, alone at first, then a few more each wave after
    introduce(spawns, n, 3, EnemyType.SQUEEGEE, 6 * pace, 8, (2 + n / 3) * more);
    introduce(spawns, n, 4, EnemyType.FEATHER_DUSTER, 12 * pace, 14, (1 + n / 4) * more);
    introduce(spawns, n, 6, EnemyType.SPONGE, 11 * pace, 12, (1 + n / 4) * more);
    introduce(spawns, n, 8, EnemyType.GRAFFITI_KID, 5 * pace, 5, (2 + n / 3) * more);
    introduce(spawns, n, 9, EnemyType.SPRAY_BOTTLE, 10 * pace, 8, (1 + n / 6) * more);
    introduce(spawns, n, 11, EnemyType.DRIP_BUCKET, 12 * pace, 15, (1 + n / 5) * more);
    introduce(spawns, n, 12, EnemyType.SOAP_BUBBLE, 9 * pace, 6, (1 + n / 6) * more);
    introduce(spawns, n, 14, EnemyType.BUCKET, 16 * pace, 20, (1 + n / 7) * more);
    introduce(spawns, n, 16, EnemyType.VACUUM, 20 * pace, 12, (1 + n / 10) * more);
    if (isBoss(n)) {
      List<EnemyType> pool = BOSSES.get((n / 5 - 1) % BOSSES.size());
      EnemyType boss = pool.get(rnd.nextInt(pool.size()));
      // the copy is the job: the boss brings only a small escort of mops, half as many and slower
      spawns = new ArrayList<>(List.of(new WaveSpec.Spawn(boss, 1e9, 2, 1),
          new WaveSpec.Spawn(EnemyType.MOP, 3.3 * pace, 4, (int) Math.round((6 + n) * more / 2))));
      Template copy = template(boss);
      double accuracy = Math.min(0.9, Math.min(0.75, 0.5 + 0.05 * (n / 5 - 1)) + curator.accuracy + 0.01 * beyond);
      Template wanted = only == null ? copy : copy.monochrome(only);
      return new WaveSpec(n, 75, accuracy, wanted, spawns, healthScale, wanted.colours());
    }
    double target = Math.min(0.85, Math.min(0.68, 0.235 + 0.022 * (n - 1)) * curator.target + 0.008 * beyond) / ROOM;
    double duration = Math.min(70, 40 + 2 * n);
    List<Paint> colours = only != null ? List.of(only) : colours(n, rnd);
    return new WaveSpec(n, duration, target, null, spawns, healthScale, colours);
  }

  /**
   * The colours of an ordinary wave: one at first, then two, and from wave 6 a theme: warm (red and
   * yellow, for orange), cool (blue and yellow, for green), twilight (red and blue, for purple) or
   * all three. A boss wave has the colours of its copy.
   */
  static List<Paint> colours(int n, Random rnd) {
    if (n <= 2) {
      return List.of(Paint.PRIMARIES[rnd.nextInt(3)]);
    }
    List<Paint> all = List.of(Paint.PRIMARIES);
    int left = rnd.nextInt(n <= 4 ? 3 : 4); // the colour left out; 3: none
    return all.stream().filter(p -> left == 3 || p != all.get(left)).toList();
  }
}
