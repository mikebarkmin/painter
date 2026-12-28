package painter.core;

import java.util.Locale;

/**
 * One of the painter's numbers, as items change it and screens show it. A change of {@code
 * amount} adds it ({@link Kind#ADD}), multiplies by {@code 1 + amount} ({@link Kind#TIMES}) or adds
 * percentage points to a chance ({@link Kind#CHANCE}). Most numbers are better higher; the dry time
 * is better lower.
 */
public enum Stat {
  HEALTH(Kind.ADD, true),
  SPEED(Kind.TIMES, true),
  DAMAGE(Kind.TIMES, true),
  AREA(Kind.TIMES, true),
  FIRE_RATE(Kind.TIMES, true),
  RANGE(Kind.TIMES, true),
  DRY_TIME(Kind.TIMES, false),
  ARMOR(Kind.ADD, true),
  FOCUS(Kind.ADD, true),
  DODGE(Kind.CHANCE, true),
  REGEN(Kind.ADD, true),
  CRIT(Kind.CHANCE, true),
  LUCK(Kind.ADD, true),
  PICKUP(Kind.TIMES, true),
  INCOME(Kind.TIMES, true),
  CLEAN_RESIST(Kind.CHANCE, true),
  MIX(Kind.TIMES, true),
  STILL_FIRE(Kind.TIMES, true),
  FOOT_TRAIL(Kind.ADD, true),
  DOTS(Kind.ADD, true),
  SPRAYING(Kind.TIMES, true),
  SPLASHING(Kind.TIMES, true),
  BRUSHWORK(Kind.TIMES, true),
  SPREADING(Kind.TIMES, true),
  DABBING(Kind.TIMES, true),
  /** Stencil tape: on boss waves the white of the copy takes none of the player's paint. */
  MASKING(Kind.ADD, true);

  public enum Kind {
    ADD, TIMES, CHANCE
  }

  public final Kind kind;
  /** Whether a higher number is better for the painter. */
  public final boolean higherIsBetter;

  Stat(Kind kind, boolean higherIsBetter) {
    this.kind = kind;
    this.higherIsBetter = higherIsBetter;
  }

  /** The technique a skill stat stands for, or null for the other stats. */
  public Technique technique() {
    return switch (this) {
      case SPRAYING -> Technique.SPRAYING;
      case SPLASHING -> Technique.SPLASHING;
      case BRUSHWORK -> Technique.BRUSHWORK;
      case SPREADING -> Technique.SPREADING;
      case DABBING -> Technique.DABBING;
      default -> null;
    };
  }

  public String id() {
    return this.name().toLowerCase();
  }

  /** The number's name, as in the stats overview. */
  public String label() {
    return this.technique() != null ? this.technique().label() : Lang.t("stat." + this.id());
  }

  /** The painter's number. */
  public double get(Stats s) {
    return switch (this) {
      case HEALTH -> s.maxHealth;
      case SPEED -> s.speed;
      case DAMAGE -> s.damage;
      case AREA -> s.area;
      case FIRE_RATE -> s.fireRate;
      case RANGE -> s.range;
      case DRY_TIME -> s.dryTime;
      case ARMOR -> s.armor;
      case FOCUS -> s.focus;
      case DODGE -> s.dodge;
      case REGEN -> s.regen;
      case CRIT -> s.crit;
      case LUCK -> s.luck;
      case PICKUP -> s.pickupRange;
      case INCOME -> s.income;
      case CLEAN_RESIST -> s.cleanResist;
      case MIX -> s.mixPower;
      case STILL_FIRE -> s.stillFireRate;
      case FOOT_TRAIL -> s.footTrail;
      case DOTS -> s.dots;
      case SPRAYING, SPLASHING, BRUSHWORK, SPREADING, DABBING -> s.skill(this.technique());
      case MASKING -> s.masking;
    };
  }

  private void set(Stats s, double v) {
    switch (this) {
      case HEALTH -> s.maxHealth = v;
      case SPEED -> s.speed = v;
      case DAMAGE -> s.damage = v;
      case AREA -> s.area = v;
      case FIRE_RATE -> s.fireRate = v;
      case RANGE -> s.range = v;
      case DRY_TIME -> s.dryTime = v;
      case ARMOR -> s.armor = v;
      case FOCUS -> s.focus = v;
      case DODGE -> s.dodge = v;
      case REGEN -> s.regen = v;
      case CRIT -> s.crit = v;
      case LUCK -> s.luck = v;
      case PICKUP -> s.pickupRange = v;
      case INCOME -> s.income = v;
      case CLEAN_RESIST -> s.cleanResist = v;
      case MIX -> s.mixPower = v;
      case STILL_FIRE -> s.stillFireRate = v;
      case FOOT_TRAIL -> s.footTrail = v;
      case DOTS -> s.dots = (int) Math.round(v);
      case SPRAYING, SPLASHING, BRUSHWORK, SPREADING, DABBING -> s.technique[this.technique().ordinal()] = v;
      case MASKING -> s.masking = v;
    }
  }

  /** Changes the painter's number by {@code amount}. */
  public void change(Stats s, double amount) {
    double v = this.get(s);
    this.set(s, this.kind == Kind.TIMES ? v * (1 + amount) : v + amount);
  }

  /** Whether a change by {@code amount} is good for the painter. */
  public boolean isGood(double amount) {
    return (amount > 0) == this.higherIsBetter;
  }

  /** A change as a shop card writes it: "+20% damage", "-3 health", "+8% master stroke". */
  public String describe(double amount) {
    String sign = amount < 0 ? "-" : "+";
    double a = Math.abs(amount);
    String value = switch (this.kind) {
      case TIMES, CHANCE -> sign + Math.round(a * 100) + "%";
      case ADD -> sign + number(a);
    };
    return this.technique() != null ? value + " " + this.technique().label()
        : Lang.t("stat." + this.id() + ".mod", value);
  }

  /** The number as the stats overview shows it. */
  public String show(Stats s) {
    double v = this.get(s);
    return switch (this) {
      case HEALTH, SPEED, PICKUP, LUCK, FOOT_TRAIL, DOTS -> String.valueOf(Math.round(v));
      case MASKING -> Lang.t(v > 0 ? "stat.masking.on" : "stat.masking.off");
      case DRY_TIME -> String.format(Locale.ROOT, "%.1f s", v);
      case REGEN -> String.format(Locale.ROOT, "%.2f/s", v);
      case FOCUS -> Lang.t("stat.focus.value", number(v), s.focusStressPerSecond());
      case ARMOR -> v <= 0 ? "0"
          : String.format(Locale.ROOT, "%s (-%d%%)", number(v), Math.round(100 * Math.min(0.6, v * 0.08)));
      case DODGE, CRIT, CLEAN_RESIST -> Math.round(v * 100) + "%";
      default -> String.format(Locale.ROOT, "x%.2f", v);
    };
  }

  private static String number(double v) {
    return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.2f", v).replaceAll("0+$", "");
  }
}
