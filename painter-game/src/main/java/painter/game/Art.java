package painter.game;

/** Paths of the pictures, built by tools/build_assets.py. */
public final class Art {

  private Art() {}

  public static String ui(String name) {
    return "assets/ui/" + name + ".png";
  }

  public static String tool(String id) {
    return "assets/tools/" + id + ".png";
  }

  public static String item(String id) {
    return "assets/items/" + id + ".png";
  }

  public static String enemy(String id) {
    return "assets/enemies/" + id + ".png";
  }

  public static String floor(String id) {
    return "assets/floors/" + id + ".png";
  }

  public static String bg(String id) {
    return "assets/bg/" + id + ".png";
  }

  public static String frame(String id) {
    return "assets/frames/" + id + ".png";
  }

  public static final String PAINTER = "assets/chars/painter.png";
  public static final String DROP = "assets/fx/paint_drop.png";
  public static final String[] FLOORS = {"linen", "plaster", "wood", "paper"};
}
