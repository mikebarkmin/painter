package painter.core;

import static painter.core.Stat.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The painter a run is played with: starting tools, a favourite kind of tool that works better,
 * base stats of their own (changes to the common start, shown like an item's) and the item a win
 * with them unlocks. The first three are there from the start; the others wait for an
 * {@link Achievement}. Every one of them starts with the colour the player picks.
 */
public enum CharacterType {
  DABBLER(ToolType.SPRAY, null, null, null, ItemType.SKETCHBOOK,
      m(INCOME, 0.15), m(LUCK, 5), m(AREA, 0.05)),
  MURALIST(ToolType.ROLLER, null, ToolType.ROLLER, null, ItemType.SCAFFOLD,
      m(HEALTH, 5), m(ARMOR, 1), m(SPREADING, 0.2), m(SPEED, -0.1)),
  POINTILLIST(ToolType.SPRAY, ToolType.PIPETTE, ToolType.PIPETTE, null, ItemType.DOT_PALETTE,
      m(DOTS, 3), m(DABBING, 0.2), m(FOCUS, 1), m(AREA, -0.25)),
  PURIST(ToolType.BRUSH, null, null, Achievement.FINE_LINES, ItemType.GOLDEN_RATIO,
      m(BRUSHWORK, 0.3), m(DAMAGE, 0.1), m(HEALTH, -2)),
  SPRAYER(ToolType.SPRAY, null, ToolType.SPRAY, Achievement.CLIENT, ItemType.RESPIRATOR,
      m(SPEED, 0.2), m(SPRAYING, 0.1), m(HEALTH, -3)),
  CALLIGRAPHER(ToolType.BRUSH, null, ToolType.CALLIGRAPHY, Achievement.FIRST_BOSS, ItemType.INK_STONE,
      m(BRUSHWORK, 0.25), m(CRIT, 0.08), m(RANGE, 0.1), m(FOCUS, 2), m(FIRE_RATE, -0.12)),
  ACTION_PAINTER(ToolType.BALLOON, null, ToolType.DRIP_STICK, Achievement.HALF_FLOOR, ItemType.SPATTERED_JEANS,
      m(SPLASHING, 0.3), m(AREA, 0.15), m(RANGE, -0.15), m(HEALTH, -2)),
  FRESCO_PAINTER(ToolType.KNIFE, null, ToolType.KNIFE, Achievement.UNSCATHED, ItemType.LIME_PLASTER,
      m(CLEAN_RESIST, 0.3), m(ARMOR, 1), m(SPREADING, 0.35), m(AREA, 0.15), m(SPEED, -0.08)),
  SKETCHER(ToolType.CHARCOAL, null, ToolType.CHARCOAL, Achievement.TRIO, ItemType.KNEADED_ERASER,
      m(FIRE_RATE, 0.3), m(SPEED, 0.1), m(DODGE, 0.05), m(DAMAGE, -0.1));

  /** How much stronger (damage and fire rate) a character's favourite tools are. */
  public static final double FAVOURITE_BOOST = 1.4;

  public final String id;
  public final ToolType startTool;
  /** A second tool to start with, or null. */
  public final ToolType secondTool;
  /** The kind of tool this painter is good with, or null. */
  public final ToolType favourite;
  /** What unlocks this painter, or null when they are there from the start. */
  public final Achievement unlock;
  /** The item a win with this painter unlocks. */
  public final ItemType winItem;
  private final List<Modifier> base;

  CharacterType(ToolType startTool, ToolType secondTool, ToolType favourite, Achievement unlock, ItemType winItem,
      Modifier... base) {
    this.id = this.name().toLowerCase(java.util.Locale.ROOT);
    this.startTool = startTool;
    this.secondTool = secondTool;
    this.favourite = favourite;
    this.unlock = unlock;
    this.winItem = winItem;
    this.base = List.of(base);
  }

  private static Modifier m(Stat stat, double amount) {
    return new Modifier(stat, amount);
  }

  public String label() {
    return Lang.t("character." + this.id);
  }

  /** The name without its article ("Kleckser", "Dabbler"), for short spots and sentences. */
  public String shortLabel() {
    return this.label().replaceFirst("^(The|Der|Die|Das) ", "");
  }

  public String tagline() {
    return Lang.t("character." + this.id + ".tagline");
  }

  /** The base stats: changes to the common start. */
  public List<Modifier> base() {
    return this.base;
  }

  /**
   * What sets this painter apart, one line each, for the selection screen: the favourite tool and
   * the rules only they have. The base stats come with {@link #base()}.
   */
  public List<String> perks() {
    List<String> lines = new ArrayList<>();
    if (this.favourite != null) {
      lines.add(Lang.t("character.favourite", this.favourite.label(), Math.round((FAVOURITE_BOOST - 1) * 100)));
    }
    if (this.onlyOneColour()) {
      lines.add(Lang.t("character.oneColour"));
    }
    return lines;
  }

  /** The specialist tool this painter brings to the shop by passing wave seven. */
  public ToolType rewardTool() {
    return switch (this) {
      case DABBLER -> ToolType.MULTI_PEN;
      case MURALIST -> ToolType.ENCAUSTIC_IRON;
      case POINTILLIST -> ToolType.PAINTBALL;
      case PURIST -> ToolType.SILVERPOINT;
      case SPRAYER -> ToolType.FIRE_EXTINGUISHER;
      case CALLIGRAPHER -> ToolType.CALLIGRAPHY;
      case ACTION_PAINTER -> ToolType.DRIP_STICK;
      case FRESCO_PAINTER -> ToolType.PAINT_TUBE;
      case SKETCHER -> ToolType.QUILL;
    };
  }

  /** The id of the achievement a win with this painter earns. */
  public String winAchievement() {
    return "win_" + this.id;
  }

  /** The painter whose win unlocks this item, or null when it is there from the start. */
  public static CharacterType unlockingItem(ItemType item) {
    for (CharacterType c : values()) {
      if (c.winItem == item) {
        return c;
      }
    }
    return null;
  }

  void apply(Stats s) {
    this.base.forEach(m -> m.apply(s));
    s.favourite = this.favourite;
  }

  /** Whether the shop offers only tools of the starting colour. */
  public boolean onlyOneColour() {
    return this == PURIST;
  }
}
