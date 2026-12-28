package painter.core;

import static painter.core.Stat.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Things to buy that change the painter's {@link Stats}. Every item has a price to pay in the
 * numbers too: something gets worse, so a build is a choice.
 */
public enum ItemType {
  QUICK_DRY(Rarity.COMMON, 14, m(DRY_TIME, -0.25), m(AREA, -0.08)),
  THICK_PIGMENT(Rarity.UNCOMMON, 24, m(CLEAN_RESIST, 0.3), m(SPEED, -0.08)),
  BIGGER_BRISTLES(Rarity.COMMON, 16, m(AREA, 0.15), m(FIRE_RATE, -0.06)),
  CANVAS_SHOES(Rarity.UNCOMMON, 22, m(FOOT_TRAIL, 9), m(DAMAGE, -0.08)),
  TURPENTINE(Rarity.COMMON, 15, m(DAMAGE, 0.2), m(HEALTH, -1)),
  PATRON(Rarity.UNCOMMON, 20, m(INCOME, 0.2), m(HEALTH, -2)),
  COLOR_THEORY(Rarity.UNCOMMON, 22, m(MIX, 0.5), m(DAMAGE, -0.05)),
  EASEL(Rarity.RARE, 28, m(STILL_FIRE, 0.5), m(SPEED, -0.1)),
  BERET(Rarity.COMMON, 12, m(HEALTH, 3), m(FIRE_RATE, -0.04)),
  PALETTE(Rarity.COMMON, 15, m(FIRE_RATE, 0.12), m(RANGE, -0.08)),
  COFFEE(Rarity.COMMON, 13, m(SPEED, 0.12), m(FIRE_RATE, 0.05), m(HEALTH, -1)),
  APRON(Rarity.COMMON, 12, m(ARMOR, 1), m(PICKUP, 0.2), m(SPEED, -0.04)),
  LONG_HANDLE(Rarity.COMMON, 14, m(RANGE, 0.25), m(FIRE_RATE, -0.08)),
  MAGNIFIER(Rarity.UNCOMMON, 22, m(FOCUS, 1), m(CRIT, 0.1), m(SPEED, -0.05)),
  DANCING_SHOES(Rarity.UNCOMMON, 20, m(DODGE, 0.1), m(HEALTH, -2)),
  HERBAL_TEA(Rarity.COMMON, 14, m(REGEN, 0.12), m(DAMAGE, -0.08)),
  CLOVER(Rarity.UNCOMMON, 18, m(LUCK, 20), m(INCOME, -0.1)),
  RUBBER_GLOVES(Rarity.COMMON, 15, m(ARMOR, 2), m(FIRE_RATE, -0.08)),
  GOLD_LEAF(Rarity.RARE, 30, m(INCOME, 0.3), m(LUCK, 10), m(ARMOR, -1)),
  PAINT_POT(Rarity.UNCOMMON, 20, m(AREA, 0.25), m(SPEED, -0.1)),
  METRONOME(Rarity.UNCOMMON, 22, m(FIRE_RATE, 0.18), m(AREA, -0.1)),
  NOZZLE_SET(Rarity.COMMON, 14, m(SPRAYING, 0.25), m(BRUSHWORK, -0.1)),
  SABLE_BRUSH(Rarity.COMMON, 14, m(BRUSHWORK, 0.25), m(SPRAYING, -0.1)),
  SLINGSHOT(Rarity.UNCOMMON, 18, m(SPLASHING, 0.3), m(DABBING, -0.1)),
  STAMP_PAD(Rarity.COMMON, 13, m(DABBING, 0.3), m(SPEED, -0.06)),
  PUTTY(Rarity.COMMON, 14, m(SPREADING, 0.25), m(SPLASHING, -0.1)),
  MAULSTICK(Rarity.COMMON, 15, m(FOCUS, 1), m(CRIT, 0.08), m(SPEED, -0.06)),
  PIG_BLADDER(Rarity.COMMON, 12, m(AREA, 0.12), m(DRY_TIME, 0.12)),
  EGG_TEMPERA(Rarity.COMMON, 13, m(DRY_TIME, -0.2), m(DAMAGE, -0.06)),
  LINSEED_OIL(Rarity.UNCOMMON, 18, m(CLEAN_RESIST, 0.2), m(DRY_TIME, 0.15)),
  PRUSSIAN_BLUE(Rarity.UNCOMMON, 18, m(MIX, 0.3), m(AREA, -0.08)),
  ULTRAMARINE(Rarity.RARE, 32, m(DAMAGE, 0.15), m(AREA, 0.15), m(INCOME, -0.2)),
  PLEIN_AIR_BOX(Rarity.UNCOMMON, 18, m(SPEED, 0.15), m(STILL_FIRE, -0.15)),
  CAMERA_OBSCURA(Rarity.UNCOMMON, 20, m(RANGE, 0.2), m(AREA, -0.1)),
  STENCIL(Rarity.COMMON, 14, m(DABBING, 0.25), m(CRIT, 0.04), m(BRUSHWORK, -0.1)),
  SIEVE(Rarity.COMMON, 13, m(SPLASHING, 0.25), m(RANGE, -0.08)),
  BEESWAX(Rarity.UNCOMMON, 18, m(SPREADING, 0.25), m(ARMOR, 1), m(SPEED, -0.08)),
  /** Legendary: masking tape over the white of a boss's copy. */
  STENCIL_TAPE(Rarity.LEGENDARY, 60, m(MASKING, 1), m(FIRE_RATE, -0.1)),
  // a win with a painter unlocks their item (CharacterType.winItem)
  SKETCHBOOK(Rarity.RARE, 28, m(LUCK, 10), m(INCOME, 0.1), m(DAMAGE, -0.05)),
  SCAFFOLD(Rarity.RARE, 30, m(SPREADING, 0.2), m(RANGE, 0.15), m(SPEED, -0.08)),
  DOT_PALETTE(Rarity.RARE, 30, m(DOTS, 2), m(DABBING, 0.2), m(AREA, -0.08)),
  GOLDEN_RATIO(Rarity.RARE, 32, m(DAMAGE, 0.15), m(CRIT, 0.1), m(AREA, -0.1)),
  RESPIRATOR(Rarity.RARE, 30, m(SPRAYING, 0.2), m(ARMOR, 2), m(PICKUP, -0.15)),
  SPATTERED_JEANS(Rarity.RARE, 30, m(SPLASHING, 0.2), m(AREA, 0.15), m(RANGE, -0.1)),
  INK_STONE(Rarity.RARE, 30, m(BRUSHWORK, 0.25), m(CRIT, 0.05), m(FIRE_RATE, -0.1)),
  LIME_PLASTER(Rarity.RARE, 30, m(CLEAN_RESIST, 0.3), m(ARMOR, 2), m(SPEED, -0.1)),
  KNEADED_ERASER(Rarity.RARE, 30, m(FIRE_RATE, 0.15), m(SPEED, 0.1), m(DAMAGE, -0.08)),
  // against stress: more stress resistance, a calmer mind
  STRESS_BALL(Rarity.COMMON, 12, m(HEALTH, 2), m(REGEN, 0.05), m(DAMAGE, -0.04)),
  HEADPHONES(Rarity.COMMON, 15, m(FOCUS, 1), m(HEALTH, 4), m(PICKUP, -0.15)),
  YOGA_MAT(Rarity.UNCOMMON, 24, m(HEALTH, 6), m(REGEN, 0.12), m(SPEED, -0.07)),
  STUDIO_CAT(Rarity.RARE, 38, m(HEALTH, 9), m(ARMOR, 1), m(INCOME, -0.1)),
  BLOTTING_PAPER(Rarity.UNCOMMON, 20, m(DRY_TIME, 0.10)),
  FINE_NOZZLE(Rarity.UNCOMMON, 20, m(AREA, -0.10)),
  COLOUR_WHEEL(Rarity.RARE, 28, m(DAMAGE, -0.05)),
  STUDIO_FAN(Rarity.UNCOMMON, 20, m(RANGE, -0.08)),
  SPARE_APRON(Rarity.RARE, 32, m(INCOME, -0.10)),
  PRISMATIC_PALETTE(Rarity.LEGENDARY, 60, m(DAMAGE, -0.20)),
  MAGIC_MIRROR(Rarity.LEGENDARY, 60, m(FIRE_RATE, -0.20)),
  GOLDEN_HOURGLASS(Rarity.LEGENDARY, 60),
  MASTERS_BRUSH(Rarity.LEGENDARY, 60),
  SUNFLOWER(Rarity.LEGENDARY, 60),
  LIVING_CANVAS(Rarity.LEGENDARY, 60, m(DRY_TIME, 0.35)),
  GHOST_PAINTER(Rarity.LEGENDARY, 60, m(INCOME, -0.30));

  public final Rarity rarity;
  public final int price;
  private final List<Modifier> modifiers;

  ItemType(Rarity rarity, int price, Modifier... modifiers) {
    this.rarity = rarity;
    this.price = price;
    this.modifiers = List.of(modifiers);
  }

  private static Modifier m(Stat stat, double amount) {
    return new Modifier(stat, amount);
  }

  public List<Modifier> modifiers() {
    return this.modifiers;
  }

  public void apply(Stats stats) {
    for (Modifier m : this.modifiers) {
      m.apply(stats);
    }
  }

  public String label() {
    return Lang.t("item." + this.id());
  }

  /** These effects last one wave at a time and do not stack. */
  public boolean hasWaveEffect() {
    return switch (this) {
      case BLOTTING_PAPER, FINE_NOZZLE, COLOUR_WHEEL, STUDIO_FAN, SPARE_APRON,
          PRISMATIC_PALETTE, MAGIC_MIRROR, GOLDEN_HOURGLASS, MASTERS_BRUSH, SUNFLOWER,
          LIVING_CANVAS, GHOST_PAINTER -> true;
      default -> false;
    };
  }

  public String gains() {
    if (this.hasWaveEffect()) {
      return Lang.t("effect." + this.id());
    }
    return this.modifiers.stream().filter(Modifier::isGood).map(Modifier::describe).collect(Collectors.joining(", "));
  }

  /** What it makes worse, as one line: "-2 health". */
  public String costs() {
    if (this == GOLDEN_HOURGLASS || this == MASTERS_BRUSH || this == SUNFLOWER) {
      return Lang.t("cost." + this.id());
    }
    return this.modifiers.stream().filter(m -> !m.isGood()).map(Modifier::describe).collect(Collectors.joining(", "));
  }

  /** Gains and costs in one line. */
  public String description() {
    String costs = this.costs();
    return costs.isEmpty() ? this.gains() : this.gains() + ", " + costs;
  }

  /** The picture's name under assets/items. */
  public String id() {
    return this.name().toLowerCase();
  }
}
