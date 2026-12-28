package painter.game.screens;

import painter.core.Lang;
import java.util.ArrayList;
import java.util.List;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.MouseCode;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.TextAlign;
import org.openpatch.scratch.Window;
import painter.core.CharacterType;
import painter.core.Paint;
import painter.core.Palette;
import painter.core.Run;
import painter.game.Art;
import painter.game.Look;
import painter.game.Session;
import painter.game.arena.ArenaStage;
import painter.game.ui.Button;
import painter.game.ui.Label;
import painter.game.ui.Panel;

/** Before a run: pick a painter and the colour of their first tool. */
public final class CharacterStage extends ScreenStage {

  private static final double CARD_W = 96, CARD_H = 102, ROW_Y = 150;
  private static final double DETAIL_Y = -12, PORTRAIT_X = -350;
  private static final org.openpatch.scratch.Color SHADOW = new org.openpatch.scratch.Color(42, 34, 51);

  private final List<Sprite> portraits = new ArrayList<>();
  private double time;
  /** The palette clicked last, locked or not: the line under the palettes tells about it. */
  private Palette peek;

  public CharacterStage() {
    this.addBackdrop("title", Art.bg("title"), true);
    if (!Session.profile.progress().isUnlocked(Session.character)) {
      Session.character = CharacterType.DABBLER;
    }
    if (!Session.profile.progress().isUnlocked(Session.curator)) {
      Session.curator = painter.core.Curator.JUNIOR;
    }
    this.build();
  }

  @Override
  protected void build() {
    this.portraits.clear();
    painter.core.Progress progress = Session.profile.progress();
    this.add(new Panel("card_dark", 0, 232, 420, 48).withSlice(22));
    this.add(new Label(Lang.t("pick.title"), 0, 235, 29, Look.GOLD).heading());

    // the row of painters: a locked one is a dark shape, but can be looked at
    CharacterType[] all = CharacterType.values();
    for (int i = 0; i < all.length; i++) {
      CharacterType c = all[i];
      double x = (i - (all.length - 1) / 2.0) * (CARD_W + 6);
      boolean picked = c == Session.character;
      boolean open = progress.isUnlocked(c);
      this.add(new PickCard(x, picked, () -> {
        Session.character = c;
        this.rebuild();
      }));
      Sprite portrait = portrait(c, x, ROW_Y + 12, picked ? 58 : 50);
      if (!open) {
        portrait.setTint(SHADOW);
      }
      this.add(portrait);
      this.add(new Label(open ? c.shortLabel() : "?", x, ROW_Y - 28, c.shortLabel().length() > 12 ? 11 : 13, open ? Look.INK : Look.MUTED).heading());
    }

    // the painter picked, in full
    CharacterType c = Session.character;
    boolean open = progress.isUnlocked(c);
    this.add(new Panel("card", 0, DETAIL_Y, 912, 196).withSlice(22));
    Sprite big = portrait(c, PORTRAIT_X, DETAIL_Y + 8, 120);
    if (!open) {
      big.setTint(SHADOW);
    } else {
      this.portraits.add(big);
    }
    this.add(big);

    double left = -260;
    this.add(new Label(c.label(), left, DETAIL_Y + 72, 26, Look.INK, TextAlign.LEFT, 0).heading());
    this.add(new Label(c.tagline(), left, DETAIL_Y + 44, 17, Look.MUTED, TextAlign.LEFT, 0));
    if (!open) {
      this.add(new Label(Lang.t("pick.locked"), left, DETAIL_Y + 4, 20, Look.NEGATIVE, TextAlign.LEFT, 0).heading());
      this.add(new Label(Lang.t("pick.unlockBy", progress.goal(c.unlock)), left, DETAIL_Y - 26, 16, Look.INK,
          TextAlign.LEFT, 300));
    } else {
      // the tools to start with, as icons
      this.add(new Label(Lang.t("pick.starts"), left, DETAIL_Y + 12, 16, Look.MUTED, TextAlign.LEFT, 0));
      double tx = left + 22;
      for (painter.core.ToolType t : c.secondTool == null ? List.of(c.startTool) : List.of(c.startTool, c.secondTool)) {
        Sprite icon = icon(Art.tool(t.id()), tx, DETAIL_Y - 18, 34);
        icon.setTint(Look.lighter(Look.of(c.onlyOneColour() ? Session.colour : Paint.RED), 0.25));
        this.add(icon);
        this.add(new Label(t.label(), tx + 24, DETAIL_Y - 18, 16, Look.INK, TextAlign.LEFT, 0));
        tx += 160;
      }
      double py = DETAIL_Y - 46;
      for (String perk : c.perks()) {
        this.add(new Label(perk, left, py, 14, Look.INK, TextAlign.LEFT, 0));
        py -= 20;
      }
      if (c.onlyOneColour()) {
        // their one colour, in the palette picked
        this.add(new Label(Lang.t("pick.colour"), left, py - 4, 14, Look.MUTED, TextAlign.LEFT, 0));
        for (int i = 0; i < 3; i++) {
          Paint p = Paint.PRIMARIES[i];
          double cx = left + 112 + i * 40;
          Button b = new Button("", cx, py - 4, 34, 24, "button_grey", () -> {
            Session.colour = p;
            this.rebuild();
          });
          if (p != Session.colour) {
            b.setTransparency(55);
          }
          this.add(b);
          Sprite dot = icon(Art.ui("splat"), cx, py - 4, 16);
          dot.setTint(Look.of(p));
          this.add(dot);
        }
      }
    }

    // right: the base stats, good in green and bad in red, and the item a win unlocks
    double right = 140;
    this.add(new Label(Lang.t("pick.base"), right, DETAIL_Y + 72, 17, Look.MUTED, TextAlign.LEFT, 0).heading());
    double sy = DETAIL_Y + 48;
    for (painter.core.Modifier m : c.base()) {
      this.add(new Label(m.describe(), right, sy, 17, m.isGood() ? Look.POSITIVE : Look.NEGATIVE, TextAlign.LEFT, 0));
      sy -= 22;
    }
    boolean hasTool = progress.hasRewardTool(c);
    this.add(new Label(Lang.t(hasTool ? "pick.toolDone" : "pick.tool", c.rewardTool().label()),
        PORTRAIT_X, DETAIL_Y - 70, 14, hasTool ? Look.POSITIVE : Look.INK, TextAlign.CENTER, 170));
    boolean won = progress.has(c.winAchievement());
    Sprite item = icon(Art.item(c.winItem.id()), right + 18, DETAIL_Y - 70, 36);
    if (!won) {
      item.setTint(SHADOW);
    }
    this.add(item);
    this.add(new Label(Lang.t(won ? "pick.winItemDone" : "pick.winItem", c.winItem.label()), right + 42, DETAIL_Y - 70,
        14, won ? Look.POSITIVE : Look.INK, TextAlign.LEFT, 260));

    // bottom left: the palette the run paints in; a locked one shows how to unlock it
    if (!progress.isUnlocked(Session.palette)) {
      Session.palette = Palette.MATISSE;
    }
    this.add(new Panel("card", -232, -163, 448, 86).withSlice(22));
    this.add(new Label(Lang.t("pick.palette"), -392, -147, 18, Look.INK).heading());
    Palette[] palettes = Palette.values();
    for (int i = 0; i < palettes.length; i++) {
      Palette pal = palettes[i];
      double px = -296 + i * 62;
      boolean free = progress.isUnlocked(pal);
      boolean chosen = pal == Session.palette;
      // grey under the dots, so none of the three colours blends into its button
      Button b = new Button(free ? "" : "?", px, -149, 56, 38, "button_grey", () -> {
        if (progress.isUnlocked(pal)) {
          Session.palette = pal;
        }
        this.peek = pal;
        this.rebuild();
      });
      if (!chosen) {
        b.setTransparency(free ? 55 : 60);
      }
      this.add(b);
      if (free) {
        // its red, blue and yellow, side by side
        for (int k = 0; k < 3; k++) {
          Sprite dot = icon(Art.ui("splat"), px - 14 + k * 14, -149, 15);
          dot.setTint(Look.of(pal, Paint.PRIMARIES[k]));
          this.add(dot);
        }
      }
    }
    Palette shown = this.peek != null ? this.peek : Session.palette;
    this.add(new Label(progress.isUnlocked(shown) ? shown.label()
        : Lang.t("pick.unlockBy", progress.goal(shown)), -232, -183, 15, Look.MUTED));

    // bottom right: the curator who judges the run, the difficulty; a stricter one waits for a
    // run the one before accepted
    this.add(new Panel("card", 232, -163, 448, 86).withSlice(22));
    this.add(new Label(Lang.t("pick.curator"), 64, -147, 18, Look.INK).heading());
    painter.core.Curator[] curators = painter.core.Curator.values();
    for (int i = 0; i < curators.length; i++) {
      painter.core.Curator k = curators[i];
      double kx = 162 + i * 112;
      boolean free = progress.isUnlocked(k);
      Sprite face = icon(Art.character("curator_" + (i + 1)), kx - 42, -149, 26);
      if (!free) {
        face.setTint(SHADOW);
      }
      Button b = new Button(free ? k.label() : "?", kx + 14, -149, 88, 38,
          k == Session.curator ? "button" : "button_grey", () -> {
            if (progress.isUnlocked(k)) {
              Session.curator = k;
              this.rebuild();
            }
          });
      if (k != Session.curator) {
        b.setTransparency(free ? 35 : 60);
      }
      this.add(b);
      this.add(face);
    }
    painter.core.Curator k = Session.curator;
    this.add(new Label(k.label() + ", " + k.role() + ": " + k.describe(), 232, -183, 15, Look.MUTED));

    this.add(new Button(Lang.t("button.back"), -376, -237, 160, 44, "button_grey",
        () -> Window.getInstance().transitionToStage(new TitleStage(), 0.4)));
    if (open) {
      this.add(new Button(Lang.t("pick.start"), 346, -237, 220, 44, "button", CharacterStage::start));
      this.add(new Panel("card_dark", -124, -237, 94, 44));
      this.add(new Label(Lang.t("seed.label"), -124, -234, 17, Look.CANVAS).heading());
      this.add(new painter.game.ui.SeedField(52, -237, 246, 44));
    }
  }

  private static Sprite portrait(CharacterType c, double x, double y, double size) {
    Sprite p = icon(Art.character(c.id), x, y, size);
    return p;
  }

  private static Sprite icon(String picture, double x, double y, double size) {
    Sprite s = new Sprite();
    s.addCostume("icon", picture);
    s.setSize(size);
    s.setLayer(Layer.UI);
    s.disableHitbox();
    s.setPosition(x, y);
    return s;
  }

  @Override
  public void run() {
    // the picked painter bounces on the spot, as in the arena
    this.time += 1.0 / 60;
    for (Sprite p : this.portraits) {
      double b = Math.abs(Math.sin(this.time * 3.2 * Math.PI / 2));
      p.setY(DETAIL_Y + 8 + b * 6);
      p.setWidth(0);
      p.setHeight(0);
      double base = p.getWidth(), h = p.getHeight();
      double sq = 0.06 * Math.cos(this.time * 3.2 * Math.PI);
      p.setWidth(base * (1 + sq));
      p.setHeight(h * (1 - sq));
    }
  }

  private static void start() {
    // a new run: the one kept from before is given up
    painter.game.SavedRun.clear();
    Session.debugRun = false;
    Session.runNumber = Session.gallery.startRun();
    long seed = painter.core.SeedCode.parse(Session.seedText);
    Session.seedText = ""; // the next run is random again, unless a seed is typed
    Session.run = new Run(seed, Session.character, Session.colour, Session.curator, Session.palette);
    Session.profile.applyLocks(Session.run);
    Window.getInstance().transitionToStage(new ArenaStage(Session.run), 0.5);
  }

  /** A painter's card: lifts and gets a gold edge when picked, picks on a click. */
  private static final class PickCard extends Sprite {
    private final Runnable action;
    private final boolean picked;

    PickCard(double x, boolean picked, Runnable action) {
      this.action = action;
      this.picked = picked;
      this.addCostume("card", Art.ui("card"));
      this.addCostume("hover", Art.ui("card_hover"));
      this.addCostume("picked", Art.ui("card_picked"));
      this.switchCostume(picked ? "picked" : "card");
      this.setNineSlice(22, 22, 22, 22);
      this.setWidth(CARD_W);
      this.setHeight(CARD_H);
      this.setPosition(x, ROW_Y + (picked ? 4 : 0));
      this.setLayer(Layer.UI);
    }

    @Override
    public void run() {
      if (!this.picked) {
        this.switchCostume(this.isTouchingMousePointer() ? "hover" : "card");
      }
    }

    @Override
    public void whenClicked(MouseCode button) {
      if (button != MouseCode.LEFT) {
        return;
      }
      painter.game.Sfx.play(this.getStage(), "click", 50);
      this.action.run();
    }
  }
}
