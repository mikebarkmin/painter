package painter.game.screens;

import painter.core.Lang;
import java.util.ArrayList;
import java.util.List;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.TextAlign;
import org.openpatch.scratch.Window;
import painter.core.ItemType;
import painter.core.Offer;
import painter.core.Run;
import painter.core.Shop;
import painter.core.Stats;
import painter.core.Tool;
import painter.core.WaveSpec;
import painter.game.Art;
import painter.game.Look;
import painter.game.Sfx;
import painter.game.arena.ArenaStage;
import painter.game.ui.Button;
import painter.game.ui.Label;
import painter.game.ui.Panel;

/** The art-supply shop between waves: four offers, locks, rerolls, your tools and items. */
public final class ShopStage extends ScreenStage {

  private final Run run;
  /** Ticks since the shop opened: the boss's card comes once the transition is over. */
  private int ticks;
  /** The tools' pictures in their slots, and the one being dragged to another slot (-1: none). */
  private final List<Sprite> toolIcons = new java.util.ArrayList<>();
  private int dragging = -1;
  private boolean wasDown, showHeld;

  public ShopStage(Run run) {
    this.run = run;
    this.build();
  }

  @Override
  public void run() {
    // before a boss wave its card comes over the shop, while there is time to buy colours
    if (++this.ticks == 30 && this.run.currentWave().isBoss()) {
      this.pauseWith(new BossNotice(this.run, this.run.currentWave()));
    }
    this.dragTools();
    this.hoverTools();
  }

  /** The card over the tool the pointer rests on, none while dragging. */
  private void hoverTools() {
    int over = this.dragging >= 0 ? -1 : toolSlotAt(this.getMouseX(), this.getMouseY());
    if (over >= this.run.tools().size()) {
      over = -1;
    }
    if (over == this.tipShown) {
      return;
    }
    this.tipShown = over;
    boolean showing = over >= 0;
    // the card takes the place of the items and numbers in the panel below
    for (Object o : this.carried) {
      if (o instanceof Button b) {
        b.setShown(!showing);
      } else if (o instanceof Sprite sp) {
        if (showing) {
          sp.hide();
        } else {
          sp.show();
        }
      } else if (o instanceof org.openpatch.scratch.Text t) {
        if (showing) {
          t.hide();
        } else {
          t.show();
        }
      }
    }
    if (showing) {
      this.tip.show(this.run, this.run.tools().get(over));
    } else {
      this.tip.hide();
    }
  }

  /** The items and numbers in the panel below: hidden while a tool's card is shown there. */
  private final List<Object> carried = new ArrayList<>();

  private void carried(Sprite s) {
    this.add(s);
    this.carried.add(s);
  }

  private void carried(org.openpatch.scratch.Text t) {
    this.add(t);
    this.carried.add(t);
  }

  /** A tool dragged onto another tool's slot swaps places with it: the order is the ring's. */
  private void dragTools() {
    double mx = this.getMouseX(), my = this.getMouseY();
    boolean down = this.isMouseDown();
    if (this.dragging < 0 && down && !this.wasDown) {
      int i = toolSlotAt(mx, my);
      if (i >= 0 && i < this.toolIcons.size()) {
        this.dragging = i;
        this.toolIcons.get(i).goToFrontLayer();
      }
    }
    if (this.dragging >= 0) {
      Sprite icon = this.toolIcons.get(this.dragging);
      if (down) {
        icon.setPosition(mx, my);
      } else {
        int j = toolSlotAt(mx, my);
        if (j >= 0 && j < this.toolIcons.size() && j != this.dragging) {
          this.run.swapTools(this.dragging, j);
          Sfx.play(this, "click", 50);
        }
        this.dragging = -1;
        this.rebuild();
      }
    }
    this.wasDown = down;
  }

  private static double toolSlotX(int slot) {
    return -420 + slot * 68;
  }

  /** The tool slot under the point, or -1. */
  private static int toolSlotAt(double x, double y) {
    for (int i = 0; i < Run.MAX_TOOLS; i++) {
      if (Math.abs(x - toolSlotX(i)) < 32 && Math.abs(y + 138) < 32) {
        return i;
      }
    }
    return -1;
  }

  private final ToolTip tip = new ToolTip(this);
  /** The tool slot whose card is shown, or -1. */
  private int tipShown = -1;

  @Override
  protected void build() {
    this.tipShown = -1; // a rebuild took the card away
    painter.game.Session.profile.seeRun(this.run);
    // every visit and every change in the shop is kept: a game closed now goes on from here
    painter.game.SavedRun.save();
    this.addBackdrop("shop", Art.bg("shop"), true);
    Shop shop = this.run.shop();
    WaveSpec next = this.run.currentWave();

    this.add(new Panel("panel_dark", 0, 226, 936, 68));
    this.add(new Label(Lang.t("shop.title"), -455, 240, Look.TEXT_BIG, Look.GOLD, TextAlign.LEFT, 0).heading());
    String upcoming = Lang.t("shop.next", next.number()) + (next.isBoss() ? Lang.t(this.run.character().onlyOneColour() ? "shop.next.mono" : "shop.next.boss")
        : Lang.t("shop.next.paint", Look.goal(next.target())));
    this.add(new Label(upcoming, -455, 213, 16, Look.CANVAS, TextAlign.LEFT, 0));
    // a boss within two waves is announced: time to plan the colours
    String boss = next.isBoss() ? Lang.t("shop.bossNext")
        : painter.core.WavePlan.isBoss(next.number() + 1) ? Lang.t("shop.bossIn", 2) : null;
    if (boss != null) {
      this.add(new Panel("pill", 23, 240, 264, 28).withSlice(12));
      this.add(new Label(boss, 23, 241, 18, Look.ENEMY).heading());
    }
    // the colours the next wave paints in
    List<painter.core.Paint> colours = next.colours();
    for (int i = 0; i < colours.size(); i++) {
      Sprite dot = icon(Art.ui("splat"), 219 + (i - (colours.size() - 1) / 2.0) * 32, 240, 26);
      dot.setTint(Look.of(colours.get(i)));
      this.add(dot);
    }
    this.add(new Label(Lang.t("shop.nextColours"), 219, 213, 15, Look.CANVAS));
    this.add(new Label(Lang.t("shop.drops", this.run.money()), 414, 229, 24, Look.GOLD, TextAlign.RIGHT, 0));
    this.add(icon(Art.DROP, 439, 229, 100));

    for (int i = 0; i < Shop.SLOTS; i++) {
      boolean bonus = shop.hasBonus() && !this.showHeld && i == Shop.SLOTS - 1;
      this.card(bonus ? Shop.SLOTS : i, -345 + i * 230, 59);
    }
    if (shop.hasBonus()) {
      this.add(new Button(Lang.t(this.showHeld ? "shop.bonus" : "shop.held"), -345, -237, 196, 44, () -> {
        this.showHeld = !this.showHeld;
        this.rebuild();
      }));
    }

    // the tools and items carried
    this.add(new Panel("panel_dark", 0, -143, 936, 134));
    this.add(new Label(Lang.t("shop.tools", this.run.tools().size(), Run.MAX_TOOLS), -455, -93, 16, Look.CANVAS,
        TextAlign.LEFT, 0));
    List<Tool> tools = this.run.tools();
    this.toolIcons.clear();
    for (int i = 0; i < Run.MAX_TOOLS; i++) {
      double x = toolSlotX(i);
      this.add(new Panel("slot_hover", x, -138, 64, 64));
      // the place on the ring: 1 faces the pointer
      this.add(new Label(String.valueOf(i + 1), x - 21, -121, Look.SMALL,
          i == 0 ? Look.GOLD : Look.CANVAS, TextAlign.LEFT, 0).heading());
      if (i >= tools.size()) {
        continue;
      }
      Tool t = tools.get(i);
      Sprite s = icon(Art.tool(t.type().id()), x, -145, 62);
      if (!t.type().anyColour()) { // in the next wave's first colour
        s.setTint(Look.lighter(Look.of(this.run.mainColor()), 0.25));
      }
      this.add(s);
      this.toolIcons.add(s);
      this.add(new Label("I II III IV".split(" ")[t.tier() - 1], x + 21, -121, Look.SMALL,
          Look.GOLD, TextAlign.RIGHT, 0).heading());
      int index = i;
      if (tools.size() > 1) {
        this.add(new Button(Lang.t("shop.sell", sellValue(t)), x, -188, 66, 30, "button_grey", () -> {
          this.run.sellTool(index);
          this.rebuild();
        }).textSize(15));
      }
    }
    this.carried.clear();
    this.carried(new Label(Lang.t("shop.items"), 40, -93, 16, Look.CANVAS, TextAlign.LEFT, 0));
    this.carried(new Label(Lang.t("shop.legendary", this.run.legendaryCount(), Run.MAX_LEGENDARIES),
        450, -93, 16, Look.GOLD, TextAlign.RIGHT, 0).heading());
    List<ItemType> items = this.run.items();
    int columns = Math.max(12, (items.size() + 1) / 2);
    double step = 408.0 / columns;
    for (int i = 0; i < items.size(); i++) {
      this.carried(icon(Art.item(items.get(i).id()), 44 + (i % columns + 0.5) * step,
          -123 - (i / columns) * 30, Math.min(44, step * 1.4)));
    }
    Stats s = this.run.stats();
    // the main numbers; every number is in the overview
    this.carried(new Label(Lang.t("shop.stats", (int) Math.floor(this.run.stress()), (int) s.maxHealth, (int) s.speed,
        s.damage), 40, -183, 16, Look.CANVAS, TextAlign.LEFT, 0));
    this.carried(new Button(Lang.t("shop.allStats"), 385, -182, 134, 36, "button_grey",
        () -> this.pauseWith(new StatsCard(this.run))));

    int cost = shop.rerollCost(this.run.wave());
    Button reroll = new Button(Lang.t("shop.reroll", cost), -120, -237, 170, 44, "button_blue", () -> {
      if (shop.reroll(this.run)) {
        this.rebuild();
      }
    });
    reroll.setEnabled(this.run.money() >= cost);
    this.add(reroll);
    this.add(new Button(Lang.t("shop.start", next.number()), 338, -237, 240, 44, "button",
        () -> Window.getInstance().transitionToStage(new ArenaStage(this.run), 0.5)));
  }

  private int sellValue(Tool t) {
    return (int) Math.round(t.price() * (1 + 0.1 * (this.run.wave() - 1))) / 2;
  }

  private void card(int slot, double x, double y) {
    Shop shop = this.run.shop();
    Offer offer = shop.offer(slot);
    this.add(new Panel("panel", x, y, 210, 250));
    if (offer == null) {
      this.add(new Label(Lang.t("shop.sold"), x, y, Look.TEXT_BIG, Look.MUTED));
      return;
    }
    Sprite pic;
    painter.core.Rarity rarity;
    String title;
    if (offer instanceof Offer.ToolOffer t) {
      Tool tool = t.tool();
      pic = icon(Art.tool(tool.type().id()), x, y + 61, 90);
      if (!tool.type().anyColour()) {
        pic.setTint(Look.lighter(Look.of(this.run.mainColor()), 0.25));
      }
      rarity = tool.type().rarity;
      title = tool.type().label() + " " + "I II III IV".split(" ")[tool.tier() - 1];
      this.add(new Label(tool.type().technique.label(), x, y - 10, Look.SMALL, Look.MUTED));
      this.add(new Label(offer.description(), x, y - 37, 14, Look.INK, TextAlign.CENTER, 188));
      if (this.run.tools().stream().anyMatch(o -> o.canMergeWith(tool))) {
        this.add(new Label(Lang.t("shop.merge", tool.tier() + 1), x, y - 64, 14, Look.POSITIVE));
      }
    } else {
      ItemType item = ((Offer.ItemOffer) offer).item();
      title = item.label();
      pic = icon(Art.item(item.id()), x, y + 61, 90);
      rarity = item.rarity;
      if (item.hasWaveEffect()) {
        this.add(new Label(item.gains(), x, y - 17, 15, Look.INK, TextAlign.CENTER, 186));
        this.add(new Label(item.costs(), x, y - 59, 15, Look.NEGATIVE));
      } else {
        List<painter.core.Modifier> mods = new java.util.ArrayList<>(item.modifiers());
        mods.sort((a, b) -> Boolean.compare(b.isGood(), a.isGood()));
        double ly = y - 16;
        for (painter.core.Modifier m : mods) {
          this.add(new Label(m.describe(), x, ly, Look.SMALL, m.isGood() ? Look.POSITIVE : Look.NEGATIVE));
          ly -= 19;
        }
      }
    }
    if (rarity == painter.core.Rarity.LEGENDARY) {
      this.legendaryTrim(x, y);
    }
    this.add(pic);
    this.add(new Label(rarity.label(), x - 90, y + 104, Look.SMALL, switch (rarity) {
      case COMMON -> Look.MUTED;
      case UNCOMMON -> Look.rgb(0x22588d);
      case RARE -> Look.rgb(0x78358d);
      case LEGENDARY -> Look.rgb(0x8c4907);
    }, TextAlign.LEFT, 0));
    this.add(new Label(title, x, y + 14, title.length() > 18 ? 15 : 17, Look.INK).heading());
    Button buy = new Button(Lang.t("shop.buy", offer.price()), x, y - 95, 130, 40, () -> {
      if (shop.buy(slot, this.run)) {
        Sfx.play(this, "buy", 60);
        this.rebuild();
      } else {
        Sfx.play(this, "deny", 50);
      }
    });
    boolean room = !(offer instanceof Offer.ToolOffer t) || this.run.canTake(t.tool());
    buy.setEnabled(this.run.money() >= offer.price() && room);
    this.add(buy);
    if (slot == Shop.SLOTS) {
      return; // the extra boss offer lasts this visit only
    }
    Button lock = new Button(Lang.t(shop.isLocked(slot) ? "shop.locked" : "shop.lock"), x + 52, y + 103, 80, 30,
        shop.isLocked(slot) ? "button" : "button_grey", () -> {
          shop.toggleLock(slot);
          this.rebuild();
        });
    this.add(lock.textSize(16));
  }

  private void legendaryTrim(double x, double y) {
    this.add(new Panel("legendary_rim", x, y, 210, 250) {
      @Override
      public void run() {
        this.setTransparency(16 + 14 * Math.sin(ticks * 0.06 + x));
      }
    });
    for (int side : new int[] {-1, 1}) {
      Sprite glint = new Sprite() {
        @Override
        public void run() {
          double phase = ticks * 0.065 + x + side * Math.PI / 2;
          double light = Math.max(0, Math.sin(phase));
          this.setTransparency(100 * (1 - light));
          this.setSize(10 + 32 * light);
          this.setDirection(90 + 45 * Math.cos(phase));
        }
      };
      glint.addCostume("gold", Art.ui("star"));
      glint.setPosition(x + side * 48, y + 60 - side * 15);
      glint.setLayer(Layer.UI);
      glint.setTransparency(100);
      glint.disableHitbox();
      this.add(glint);
    }
  }

  static Sprite icon(String path, double x, double y, double size) {
    Sprite s = new Sprite();
    s.addCostume("icon", path);
    s.setSize(size);
    s.setPosition(x, y);
    s.setLayer(Layer.UI);
    s.disableHitbox();
    return s;
  }
}
