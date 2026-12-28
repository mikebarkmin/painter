package painter.game.screens;

import java.util.ArrayList;
import java.util.List;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.TextAlign;
import org.openpatch.scratch.Window;
import painter.core.Achievement;
import painter.core.CharacterType;
import painter.core.EnemyType;
import painter.core.ItemType;
import painter.core.Lang;
import painter.core.Progress;
import painter.core.ToolType;
import painter.game.Art;
import painter.game.Look;
import painter.game.Session;
import painter.game.ui.Button;
import painter.game.ui.Label;
import painter.game.ui.Panel;

/**
 * Everything there is, and how much of it the player has found: painters, tools, items and enemies
 * as pages of pictures, and the achievements as a list. What was not met yet is a dark shape with
 * a question mark; what is locked says what unlocks it. Pointing at a picture tells about it.
 */
public final class CollectionStage extends ScreenStage {

  private static final String[] TABS = {"painters", "tools", "items", "enemies", "achievements"};
  private static final int PER_ROW = 16;
  private static final double STEP = 54, TOP = 116;
  private static final Color SHADOW = new Color(42, 34, 51);

  /** A picture on a page and what pointing at it tells. */
  private record Entry(Sprite sprite, double radius, String title, String body) {}

  private final List<Entry> entries = new ArrayList<>();
  private Label infoTitle, infoBody;
  private Entry shown;
  private int tab;

  public CollectionStage() {
    this.addBackdrop("title", Art.bg("title"), true);
    this.build();
  }

  @Override
  protected void build() {
    this.entries.clear();
    this.shown = null;
    this.infoTitle = null;
    this.add(new Panel("card", 0, 0, 900, 490).withSlice(22));
    this.add(new Label(Lang.t("collection.title"), -430, 216, 28, Look.INK, TextAlign.LEFT, 0).heading());
    for (int i = 0; i < TABS.length; i++) {
      final int index = i;
      Button b = new Button(Lang.t("collection.tab." + TABS[i]), -344 + i * 172, 172, 162, 38,
          i == this.tab ? "button" : "button_grey", () -> {
            this.tab = index;
            this.rebuild();
          });
      this.add(b);
    }
    Progress p = Session.profile.progress();
    int[] found = switch (TABS[this.tab]) {
      case "painters" -> this.painters(p);
      case "tools" -> this.tools(p);
      case "items" -> this.items(p);
      case "enemies" -> this.enemies(p);
      default -> this.achievements(p);
    };
    this.add(new Label(Lang.t("collection.found", found[0], found[1]), 425, 216, 18, Look.MUTED, TextAlign.RIGHT, 0));

    // what the pointer is on
    if (!TABS[this.tab].equals("achievements")) {
      this.add(new Panel("card_dark", 0, -148, 860, 80).withSlice(18));
      this.infoTitle = new Label(Lang.t("collection.hover"), -410, -128, 18, Look.GOLD, TextAlign.LEFT, 0).heading();
      this.infoBody = new Label("", -410, -158, 16, Look.CANVAS, TextAlign.LEFT, 820);
      this.add(this.infoTitle);
      this.add(this.infoBody);
    }
    this.add(new Button(Lang.t("button.back"), -354, -212, 150, 38, "button_grey",
        () -> Window.getInstance().transitionToStage(new TitleStage(), 0.4)));
  }

  private int[] painters(Progress p) {
    CharacterType[] all = CharacterType.values();
    int open = 0;
    for (int i = 0; i < all.length; i++) {
      CharacterType c = all[i];
      boolean unlocked = p.isUnlocked(c);
      open += unlocked ? 1 : 0;
      String body = unlocked ? c.tagline() + " - " + describe(c.base().stream().map(m -> m.describe()).toList())
          : Lang.t("collection.lockedBy", p.goal(c.unlock));
      this.entry(i, Art.character(c.id), unlocked, !unlocked, unlocked ? c.label() : Lang.t("pick.locked"), body);
    }
    // the palettes, a row of their own: a splat in their red, blue and yellow
    painter.core.Palette[] palettes = painter.core.Palette.values();
    for (int i = 0; i < palettes.length; i++) {
      painter.core.Palette pal = palettes[i];
      boolean unlocked = p.isUnlocked(pal);
      open += unlocked ? 1 : 0;
      String title = Lang.t("collection.palette", pal.label());
      this.entry(all.length + i, Art.ui("splat"), unlocked, !unlocked, title,
          unlocked ? Lang.t("collection.palette.text") : Lang.t("collection.lockedBy", p.goal(pal)));
      if (unlocked) {
        Sprite red = this.entries.get(this.entries.size() - 1).sprite();
        red.setTint(Look.of(pal, painter.core.Paint.RED));
        for (int k = 1; k <= 2; k++) {
          Sprite dot = new Sprite();
          dot.addCostume("icon", Art.ui("splat"));
          dot.setLayer(Layer.UI);
          dot.disableHitbox();
          dot.setSize(red.getSize() * 0.6);
          dot.setTint(Look.of(pal, painter.core.Paint.PRIMARIES[k]));
          dot.setPosition(red.getX() + (k == 1 ? -11 : 11), red.getY() - 11);
          this.add(dot);
        }
      }
    }
    return new int[] {open, all.length + palettes.length};
  }

  private int[] tools(Progress p) {
    ToolType[] all = ToolType.values();
    var locked = p.lockedTools();
    int seen = 0;
    for (int i = 0; i < all.length; i++) {
      ToolType t = all[i];
      boolean met = p.hasSeen("tool:" + t.id());
      seen += met ? 1 : 0;
      String body = t.rarity.label() + " - " + t.technique.label() + " - " + t.description();
      if (locked.contains(t)) {
        for (CharacterType c : CharacterType.values()) {
          if (c.rewardTool() == t) {
            body = Lang.t("collection.toolGoal", c.shortLabel());
          }
        }
      }
      this.entry(i, Art.tool(t.id()), met, locked.contains(t), t.label(), body);
    }
    return new int[] {seen, all.length};
  }

  private int[] items(Progress p) {
    ItemType[] all = ItemType.values();
    int seen = 0;
    for (int i = 0; i < all.length; i++) {
      ItemType item = all[i];
      boolean met = p.hasSeen("item:" + item.id());
      boolean locked = !p.isUnlocked(item);
      seen += met ? 1 : 0;
      String body = item.rarity.label() + " - " + item.description();
      if (locked) {
        CharacterType by = CharacterType.unlockingItem(item);
        body = Lang.t("collection.lockedBy", Lang.t("achievement.win.text", by.shortLabel()));
      }
      this.entry(i, Art.item(item.id()), met && !locked, locked, met || !locked ? item.label() : null, body);
    }
    return new int[] {seen, all.length};
  }

  private int[] enemies(Progress p) {
    EnemyType[] all = EnemyType.values();
    int seen = 0;
    for (int i = 0; i < all.length; i++) {
      EnemyType e = all[i];
      boolean met = p.hasSeen("enemy:" + e.id());
      seen += met ? 1 : 0;
      this.entry(i, Art.enemy(e.id()), met, false, e.label(),
          e.role == EnemyType.Role.BOSS ? Lang.t("boss.text." + e.id()) : "");
    }
    return new int[] {seen, all.length};
  }

  /** The achievements, one row each: what to do, what it unlocks, and whether it is done. */
  private int[] achievements(Progress p) {
    List<String[]> rows = new ArrayList<>();
    List<Boolean> done = new ArrayList<>();
    for (Achievement a : Achievement.values()) {
      rows.add(new String[] {a.label(), p.goal(a), Lang.t("collection.unlocks", a.unlocks().label())});
      done.add(p.has(a));
    }
    for (painter.core.Curator k : painter.core.Curator.values()) {
      int next = k.ordinal() + 1;
      rows.add(new String[] {Lang.t("achievement.accepted", k.label()), Lang.t("achievement.accepted.text", k.label()),
          next < painter.core.Curator.values().length
              ? Lang.t("collection.unlocks", painter.core.Curator.values()[next].label()) : ""});
      done.add(p.has(k.acceptedAchievement()));
    }
    for (CharacterType c : CharacterType.values()) {
      rows.add(new String[] {Lang.t("achievement.win", c.shortLabel()), Lang.t("achievement.win.text", c.shortLabel()),
          Lang.t("collection.unlocks", c.winItem.label())});
      done.add(p.has(c.winAchievement()));
    }
    int count = 0;
    double y = 131;
    for (int i = 0; i < rows.size(); i++) {
      boolean ok = done.get(i);
      count += ok ? 1 : 0;
      Sprite star = new Sprite();
      star.addCostume("star", Art.ui(ok ? "star" : "star_off"));
      star.setSize(50);
      star.setLayer(Layer.UI);
      star.disableHitbox();
      star.setPosition(-410, y);
      this.add(star);
      this.add(new Label(rows.get(i)[0], -385, y + 1, 16, ok ? Look.INK : Look.MUTED, TextAlign.LEFT, 0).heading());
      this.add(new Label(rows.get(i)[1], -170, y + 1, 15, ok ? Look.INK : Look.MUTED, TextAlign.LEFT, 0));
      this.add(new Label(ok ? Lang.t("collection.done") : rows.get(i)[2], 430, y + 1, 15, ok ? Look.POSITIVE : Look.MUTED,
          TextAlign.RIGHT, 0));
      y -= 18;
    }
    return new int[] {count, rows.size()};
  }

  private static String describe(List<String> lines) {
    return String.join(", ", lines);
  }

  /**
   * One picture of a page: itself when met, else a dark shape with a question mark (dimmer when
   * locked). {@code title} null hides the name too.
   */
  private void entry(int index, String picture, boolean met, boolean locked, String title, String body) {
    // Give sparse pages larger targets, with the palettes centred below the painters.
    int columns = switch (TABS[this.tab]) {
      case "painters", "enemies" -> 9;
      case "tools" -> 13;
      default -> PER_ROW;
    };
    double step = columns == PER_ROW ? STEP : 840.0 / columns;
    int row = index / columns;
    int rowLength = this.tab == 0 && row == 1 ? painter.core.Palette.values().length : columns;
    double x = (index % columns - (rowLength - 1) / 2.0) * step;
    double y = columns == PER_ROW ? TOP - row * STEP : 75 - row * 100;
    Sprite s = new Sprite();
    s.addCostume("icon", picture);
    s.setLayer(Layer.UI);
    // as big as the slot, whatever the picture's size
    s.setWidth(0);
    s.setHeight(0);
    double scale = (step - 8) / Math.max(s.getWidth(), s.getHeight());
    s.setSize(100 * scale);
    s.setPosition(x, y);
    if (!met) {
      s.setTint(SHADOW);
      s.setTransparency(locked ? 24 : 10);
      this.add(s);
      // A thin brush or pen cannot provide a solid background for the question mark.
      Sprite badge = new Sprite();
      badge.addCostume("badge", Art.ui("blob"));
      badge.setLayer(Layer.UI);
      badge.disableHitbox();
      badge.setTint(SHADOW);
      badge.setSize(86);
      badge.setPosition(x, y);
      this.add(badge);
      this.add(new Label("?", x, y + 1, 18, Look.CANVAS).heading());
      if (locked) {
        this.entries.add(new Entry(s, step / 2, title != null ? title : Lang.t("pick.locked"), body));
      } else {
        this.entries.add(new Entry(s, step / 2, Lang.t("collection.unseen"), Lang.t("collection.unseen.tip")));
      }
      return;
    }
    this.add(s);
    this.entries.add(new Entry(s, step / 2, title, body));
  }

  @Override
  public void run() {
    if (this.infoTitle == null) {
      return;
    }
    Entry over = null;
    for (Entry e : this.entries) {
      if (Math.abs(this.getMouseX() - e.sprite().getX()) <= e.radius()
          && Math.abs(this.getMouseY() - e.sprite().getY()) <= e.radius()) {
        over = e;
      }
    }
    if (over != null && over != this.shown) {
      this.shown = over;
      this.infoTitle.showText(over.title());
      this.infoBody.showText(over.body());
    }
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    switch (key) {
      case ESCAPE -> Window.getInstance().transitionToStage(new TitleStage(), 0.4);
      case RIGHT -> {
        this.tab = (this.tab + 1) % TABS.length;
        this.rebuild();
      }
      case LEFT -> {
        this.tab = Math.floorMod(this.tab - 1, TABS.length);
        this.rebuild();
      }
      default -> {}
    }
  }
}
