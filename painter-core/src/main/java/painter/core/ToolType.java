package painter.core;

import static painter.core.Rarity.*;
import static painter.core.Technique.*;

/**
 * The kinds of painting tools, from the Stone Age to the airbrush, with their numbers at tier I.
 * Each works with a {@link Technique}; rarer ones come later and less often.
 */
public enum ToolType {
  /** Paints a trail under the painter and bumps enemies it rolls over. */
  ROLLER(COMMON, SPREADING, Pattern.TRAIL, 16, 0.25, 0, 20, 3, 0),
  /** Three short droplets in a cone. */
  SPRAY(COMMON, SPRAYING, Pattern.CONE, 12, 0.16, 170, 11, 2, 480),
  /** Quick thin strokes that hurt. */
  BRUSH(COMMON, BRUSHWORK, Pattern.STROKE, 18, 0.32, 210, 9, 7, 620),
  /** Stone Age: pigment blown through a hollow bone, a short wide puff. */
  BLOWPIPE(COMMON, SPRAYING, Pattern.CONE, 13, 0.24, 120, 14, 2, 380),
  /** Prehistoric: short, quick, dark strokes. */
  CHARCOAL(COMMON, BRUSHWORK, Pattern.STROKE, 14, 0.22, 140, 7, 5, 520),
  /** Antiquity: a sea sponge dabbed close by, a big soft blot. */
  SPONGE(COMMON, DABBING, Pattern.SHOT, 15, 0.6, 90, 22, 5, 400),
  /** A slow lobbed balloon with a big splash. */
  BALLOON(UNCOMMON, SPLASHING, Pattern.LOB, 20, 1.2, 300, 40, 6, 360),
  /** A long-range drop for sniping cleaners. */
  PIPETTE(UNCOMMON, DABBING, Pattern.SHOT, 24, 0.85, 480, 8, 16, 900),
  /** A short wide swipe of thick paint. */
  KNIFE(UNCOMMON, SPREADING, Pattern.STROKE, 22, 0.5, 90, 16, 9, 300),
  /** Ancient Egypt: a reed pen, long thin lines far out. */
  QUILL(UNCOMMON, BRUSHWORK, Pattern.STROKE, 22, 0.4, 320, 5, 8, 800),
  /** A paint sprayer gun: a wide cone that reaches far. */
  SPRINKLER(UNCOMMON, SPRAYING, Pattern.CONE, 24, 0.3, 260, 12, 3, 560),
  /** 1879: a fine, fast, narrow mist. */
  AIRBRUSH(RARE, SPRAYING, Pattern.CONE, 32, 0.08, 220, 8, 1.6, 700),
  /** 1947: paint flung off a stick in drips all around the aim. */
  DRIP_STICK(RARE, SPLASHING, Pattern.SCATTER, 34, 0.5, 260, 10, 4, 420),
  /** A Chinese calligraphy brush: one long, bold stroke. */
  CALLIGRAPHY(RARE, BRUSHWORK, Pattern.STROKE, 34, 0.7, 280, 10, 12, 520),
  /** 1903: a wax crayon, short thick lines. */
  CRAYON(COMMON, BRUSHWORK, Pattern.STROKE, 13, 0.3, 160, 8, 6, 480),
  /** A felt-tip marker: quick thin lines, one after the other. */
  FELT_MARKER(COMMON, BRUSHWORK, Pattern.STROKE, 14, 0.18, 180, 6, 3, 600),
  /** Spatter: paint flicked off a toothbrush, many small drops close by. */
  TOOTHBRUSH(COMMON, SPLASHING, Pattern.SCATTER, 13, 0.4, 130, 6, 2, 380),
  /** A potato stamp: a big print close by. */
  POTATO_STAMP(COMMON, DABBING, Pattern.SHOT, 14, 0.7, 110, 24, 6, 420),
  /** A fan brush: three strokes fanned out. */
  FAN_BRUSH(UNCOMMON, BRUSHWORK, Pattern.FAN, 22, 0.55, 150, 7, 5, 520),
  /** 1841: the paint tube, a thick squeezed line. */
  PAINT_TUBE(UNCOMMON, SPREADING, Pattern.STROKE, 22, 0.45, 120, 13, 7, 360),
  /** Antiquity: hot wax ironed on, as for the Fayum portraits; it sets at once. */
  ENCAUSTIC_IRON(UNCOMMON, SPREADING, Pattern.TRAIL, 24, 0.3, 0, 14, 4, 0),
  /** The Renaissance: a silver stylus, one long fine line through everything in its way. */
  SILVERPOINT(UNCOMMON, BRUSHWORK, Pattern.STROKE, 24, 0.6, 420, 4, 14, 900),
  /** 1981: a paintball marker, far, fast and a big splash. */
  PAINTBALL(RARE, SPLASHING, Pattern.SHOT, 34, 0.35, 380, 20, 12, 950),
  /** Graffiti: a fire extinguisher filled with paint, a huge cone. */
  FIRE_EXTINGUISHER(RARE, SPRAYING, Pattern.CONE, 36, 0.17, 190, 12, 2.5, 520),
  /** The 1960s: spin art, paint flung all around. */
  SPIN_WHEEL(RARE, SPLASHING, Pattern.RING, 34, 0.9, 160, 12, 6, 420),
  /** 1970: the four-colour ballpoint, any colour picked, or all four at once in a thick line. */
  MULTI_PEN(RARE, BRUSHWORK, Pattern.STROKE, 34, 0.32, 220, 6, 5, 420);

  public enum Pattern {
    /** Paints where the tool floats. */
    TRAIL,
    /** Three droplets fanned out. */
    CONE,
    /** Lobbed over enemies, bursts where it lands. */
    LOB,
    /** One drop that splashes where it hits. */
    SHOT,
    /** One drop that paints its whole way. */
    STROKE,
    /** Several drops flung in a wide fan, to different distances. */
    SCATTER,
    /** Three strokes fanned out. */
    FAN,
    /** Drops flung all around the painter. */
    RING
  }

  public final Rarity rarity;
  public final Technique technique;
  public final Pattern pattern;
  public final int price;
  /** Seconds between shots. */
  public final double cooldown;
  /** Stage pixels a shot flies. */
  public final double range;
  /** Splash radius in stage pixels. */
  public final double splash;
  public final double damage;
  /** Stage pixels per second. */
  public final double speed;

  ToolType(Rarity rarity, Technique technique, Pattern pattern, int price, double cooldown, double range,
      double splash, double damage, double speed) {
    this.rarity = rarity;
    this.technique = technique;
    this.pattern = pattern;
    this.price = price;
    this.cooldown = cooldown;
    this.range = range;
    this.splash = splash;
    this.damage = damage;
    this.speed = speed;
  }

  /** How wide a cone fans out, in degrees between droplets. */
  public double spread() {
    return switch (this) {
      case BLOWPIPE -> 22;
      case AIRBRUSH -> 6;
      case SPRINKLER -> 20;
      case FIRE_EXTINGUISHER -> 12;
      case FAN_BRUSH -> 18;
      default -> 14;
    };
  }

  /** How many droplets a cone has. */
  public int drops() {
    return this == FIRE_EXTINGUISHER ? 5 : 3;
  }

  /** Whether it paints in any colour: the one picked, or all of them at once. */
  public boolean anyColour() {
    return this == MULTI_PEN;
  }

  /** Whether its strokes go through enemies, hitting each on the way. */
  public boolean pierces() {
    return this == SILVERPOINT;
  }

  /** Whether its paint is dry the moment it lands (hot wax). */
  public boolean setsAtOnce() {
    return this == ENCAUSTIC_IRON;
  }

  public String label() {
    return Lang.t("tool." + this.id());
  }

  public String description() {
    return Lang.t("tool." + this.id() + ".text");
  }

  /** The picture's name under assets/tools. */
  public String id() {
    return this.name().toLowerCase();
  }
}
