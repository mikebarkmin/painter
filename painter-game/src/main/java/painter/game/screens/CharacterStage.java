package painter.game.screens;

import java.util.ArrayList;
import java.util.List;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Window;
import painter.core.CharacterType;
import painter.core.Paint;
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

  private static final double CARD_W = 172, CARD_H = 290, CARD_Y = 40;

  private final List<Sprite> portraits = new ArrayList<>();
  private double time;

  public CharacterStage() {
    this.addBackdrop("title", Art.bg("title"), true);
    this.build();
  }

  @Override
  protected void build() {
    this.portraits.clear();
    this.add(new Panel("card_dark", 0, 236, 420, 50).withSlice(22));
    this.add(new Label("Pick your painter", 0, 240, 30, Look.GOLD).heading());

    CharacterType[] all = CharacterType.values();
    for (int i = 0; i < all.length; i++) {
      CharacterType c = all[i];
      double x = (i - (all.length - 1) / 2.0) * (CARD_W + 10);
      boolean picked = c == Session.character;
      this.add(new PickCard(x, picked, () -> {
        Session.character = c;
        this.rebuild();
      }));
      Sprite portrait = new Sprite();
      portrait.addCostume(c.id, Art.character(c.id));
      portrait.setSize(picked ? 125 : 105);
      portrait.setLayer(Layer.UI);
      portrait.disableHitbox();
      portrait.setPosition(x, CARD_Y + 78);
      this.add(portrait);
      if (picked) {
        this.portraits.add(portrait);
      }
      this.add(new Label(c.label, x, CARD_Y + 14, 21, Look.INK).heading());
      this.add(new Label(c.tagline, x, CARD_Y - 8, 15, Look.MUTED));
      double y = CARD_Y - 36;
      for (String perk : c.perks) {
        this.add(new Label(perk, x, y, 14, Look.INK, org.openpatch.scratch.TextAlign.CENTER, CARD_W - 20));
        y -= 30;
      }
    }

    this.add(new Panel("card", 0, -170, 560, 64).withSlice(22));
    this.add(new Label("First colour", -200, -166, 20, Look.INK).heading());
    String[][] colours = {{"Red", "button_red"}, {"Blue", "button_blue"}, {"Yellow", "button"}};
    for (int i = 0; i < 3; i++) {
      Paint p = Paint.PRIMARIES[i];
      // the colour picked is a pressed button with a tick
      Button b = new Button((p == Session.colour ? "> " : "") + colours[i][0], -50 + i * 120, -170, 104, 42,
          colours[i][1], () -> {
            Session.colour = p;
            this.rebuild();
          });
      if (p != Session.colour) {
        b.setTransparency(35);
      }
      this.add(b);
    }
    this.add(new Label("red hits harder - blue dries faster - yellow splashes wider", 0, -214, 15, Look.CANVAS));

    this.add(new Button("Back", -330, -246, 150, 42, "button_grey",
        () -> Window.getInstance().transitionToStage(new TitleStage(), 0.4)));
    this.add(new Button("Start painting", 300, -246, 220, 46, "button_red", CharacterStage::start));
  }

  @Override
  public void run() {
    // the picked painter bounces on the spot, as in the arena
    this.time += 1.0 / 60;
    for (Sprite p : this.portraits) {
      double b = Math.abs(Math.sin(this.time * 3.2 * Math.PI / 2));
      p.setY(CARD_Y + 78 + b * 6);
      p.setWidth(0);
      p.setHeight(0);
      double base = p.getWidth(), h = p.getHeight();
      double sq = 0.06 * Math.cos(this.time * 3.2 * Math.PI);
      p.setWidth(base * (1 + sq));
      p.setHeight(h * (1 - sq));
    }
  }

  private static void start() {
    Session.runNumber = Session.gallery.startRun();
    Session.run = new Run(System.nanoTime(), Session.character, Session.colour);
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
      this.setPosition(x, CARD_Y + (picked ? 6 : 0));
      this.setLayer(Layer.UI);
    }

    @Override
    public void run() {
      if (!this.picked) {
        this.switchCostume(this.isTouchingMousePointer() ? "hover" : "card");
      }
    }

    @Override
    public void whenClicked() {
      painter.game.Sfx.play(this.getStage(), "click", 50);
      this.action.run();
    }
  }
}
