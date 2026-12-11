package painter.core;

import java.util.function.Consumer;

/**
 * The painter a run is played with: a starting tool, a favourite kind of tool that works better,
 * and a quirk in the numbers. Every one of them starts with the colour the player picks.
 */
public enum CharacterType {
  DABBLER("dabbler", "The Dabbler", ToolType.SPRAY, null, "Tries a bit of everything",
      new String[] {"Starts with a spray can", "+15% paint drops"}, s -> s.income *= 1.15),
  MURALIST("muralist", "The Muralist", ToolType.ROLLER, ToolType.ROLLER, "Big walls, big rollers",
      new String[] {"Starts with a roller", "Rollers +40% and wider", "+8 health, 10% slower"}, s -> {
        s.maxHealth += 8;
        s.speed *= 0.9;
      }),
  POINTILLIST("pointillist", "The Pointillist", ToolType.SPRAY, ToolType.PIPETTE, "A thousand tiny dots",
      new String[] {"Spray can and pipette", "Splashes scatter 3 dots",
          "Pipettes +40%, -25% splash"}, s -> {
        s.dots += 3;
        s.area *= 0.75;
      }),
  PURIST("purist", "The Purist", ToolType.BRUSH, null, "One colour, done properly",
      new String[] {"Starts with a fine brush", "Shop sells only your colour", "Double colour bonus, -4 health"},
      s -> s.maxHealth -= 4),
  SPRAYER("sprayer", "The Sprayer", ToolType.SPRAY, ToolType.SPRAY, "Always on the move",
      new String[] {"Starts with a spray can", "Spray cans +40% stronger", "+20% speed, -4 health"}, s -> {
        s.speed *= 1.2;
        s.maxHealth -= 4;
      });

  /** How much stronger (damage and fire rate) a character's favourite tools are. */
  public static final double FAVOURITE_BOOST = 1.4;

  public final String id;
  public final String label;
  public final ToolType startTool;
  /** A second tool to start with, or null. */
  public final ToolType secondTool;
  /** The kind of tool this painter is good with, or null. */
  public final ToolType favourite;
  public final String tagline;
  /** The rules that differ from the others, one line each, for the selection screen. */
  public final String[] perks;
  private final Consumer<Stats> quirk;

  CharacterType(String id, String label, ToolType startTool, ToolType favourite, String tagline, String[] perks,
      Consumer<Stats> quirk) {
    this.id = id;
    this.label = label;
    this.startTool = startTool;
    this.secondTool = id.equals("pointillist") ? ToolType.PIPETTE : null;
    this.favourite = favourite;
    this.tagline = tagline;
    this.perks = perks;
    this.quirk = quirk;
  }

  void apply(Stats s) {
    this.quirk.accept(s);
    s.favourite = this.favourite;
  }

  /** Whether the shop offers only tools of the starting colour. */
  public boolean onlyOneColour() {
    return this == PURIST;
  }
}
