package painter.core;

import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.ToIntFunction;

/**
 * A client's job for a normal wave, in the wave's own colours, paid extra at the end of the wave if
 * met: more drops, and the painting's frame one finer. Boss waves have none: the copy is the job.
 */
public sealed interface Commission {

  /** The job in the player's language. */
  String text();

  /** The colour it is about, for its bar and splat. */
  Paint colour();

  /** Drops paid when it is met. */
  int reward();

  /**
   * How far along it is, 0 to 1.
   *
   * @param kills how many cleaners each primary has taken out this wave
   */
  double progress(PaintGrid grid, ToIntFunction<Paint> kills);

  default boolean met(PaintGrid grid, ToIntFunction<Paint> kills) {
    return this.progress(grid, kills) >= 1;
  }

  /** At least {@code min} of the floor in a colour that contains {@code colour} (mixes count). */
  record Share(Paint colour, double min, int reward) implements Commission {
    public String text() {
      return Lang.t("commission.share", percent(this.min), this.colour.inline());
    }

    public double progress(PaintGrid grid, ToIntFunction<Paint> kills) {
      return Math.min(1, grid.share(this.colour) / this.min);
    }
  }

  /** At least {@code min} of the floor in exactly the mixed colour {@code colour}. */
  record Mix(Paint colour, double min, int reward) implements Commission {
    public String text() {
      return Lang.t("commission.mix", percent(this.min), this.colour.inline());
    }

    public double progress(PaintGrid grid, ToIntFunction<Paint> kills) {
      return Math.min(1, grid.shareExact(this.colour) / this.min);
    }
  }

  /** Each of the wave's colours on at least {@code min} of the floor (mixes count). */
  record Balance(List<Paint> colours, double min, int reward) implements Commission {
    public Balance {
      colours = List.copyOf(colours);
    }

    public String text() {
      return Lang.t("commission.balance", percent(this.min));
    }

    public Paint colour() {
      return this.colours.get(0);
    }

    public double progress(PaintGrid grid, ToIntFunction<Paint> kills) {
      double worst = 1;
      for (Paint c : this.colours) {
        worst = Math.min(worst, grid.share(c) / this.min);
      }
      return Math.min(1, worst);
    }
  }

  /** At least {@code count} cleaners taken out with {@code colour}. */
  record Hunt(Paint colour, int count, int reward) implements Commission {
    public String text() {
      return Lang.t("commission.hunt", this.count, this.colour.inline());
    }

    public double progress(PaintGrid grid, ToIntFunction<Paint> kills) {
      return Math.min(1, (double) kills.applyAsInt(this.colour) / this.count);
    }
  }

  /**
   * The job for normal wave {@code n} with {@code colours} and a coverage {@code target}: one or two
   * colours only allow a share or a hunt, more also a mix or a balance.
   */
  static Commission plan(int n, List<Paint> colours, double target, Random rnd) {
    int reward = 8 + 2 * n;
    Paint one = colours.get(rnd.nextInt(colours.size()));
    int hunt = 4 + n / 2;
    if (colours.size() == 1) {
      return rnd.nextBoolean() ? new Hunt(one, hunt, reward)
          : new Share(one, round(target * 1.2), reward);
    }
    return switch (rnd.nextInt(4)) {
      case 0 -> new Share(one, round(target * 0.6), reward);
      case 1 -> {
        Paint other = colours.get((colours.indexOf(one) + 1 + rnd.nextInt(colours.size() - 1)) % colours.size());
        yield new Mix(Paint.ofMask(one.mask | other.mask), round(target * 0.15), reward + 4);
      }
      case 2 -> new Balance(colours, round(target * 0.85 / colours.size()), reward);
      default -> new Hunt(one, hunt, reward);
    };
  }

  /** To whole percent, as it is shown. */
  private static double round(double share) {
    return Math.max(0.01, Math.round(share * 100) / 100.0);
  }

  private static String percent(double share) {
    return String.format(Locale.ROOT, "%.0f%%", share * 100);
  }
}
