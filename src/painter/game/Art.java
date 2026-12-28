package painter.game;

/**
 * Paths of the pictures, built by tools/build_assets.py. Sprites and UI pieces come at four times
 * their size ({@code @4x}): Scratch for Java shows them at their size from the finer pixels, so
 * they stay sharp on big screens. Backdrops are stretched to the stage and keep plain names; the
 * arena's floors are bigger than the stage and come at twice their size.
 */
public final class Art {

  /** The density suffix of sprites and UI pieces. */
  private static final String DENSE = "@4x.png";

  private Art() {}

  public static String ui(String name) {
    return "assets/ui/" + name + DENSE;
  }

  public static String tool(String id) {
    return "assets/tools/" + id + DENSE;
  }

  public static String item(String id) {
    return "assets/items/" + id + DENSE;
  }

  public static String enemy(String id) {
    return "assets/enemies/" + id + DENSE;
  }

  /** An arena floor: the arena's size with a border, at twice that ({@code @2x}). */
  public static String floor(String id) {
    return "assets/floors/" + id + "@2x.png";
  }

  public static String bg(String id) {
    return "assets/bg/" + id + ".png";
  }

  public static String frame(String id) {
    return "assets/frames/" + id + ".png";
  }

  public static final String PAINTER = "assets/chars/painter" + DENSE;

  /** A playable painter's picture; the Dabbler is the painter from the first art set. */
  public static String character(String id) {
    return id.equals("dabbler") ? PAINTER : "assets/chars/" + id + DENSE;
  }

  public static final String DROP = "assets/fx/paint_drop" + DENSE;
  /** A deep breath to pick up: it lets stress go. */
  public static final String BREATH = "assets/fx/deep_breath" + DENSE;
  public static final String[] FLOORS = {"linen", "plaster", "wood", "paper"};
}
