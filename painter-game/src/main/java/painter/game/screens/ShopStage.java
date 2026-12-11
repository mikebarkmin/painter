package painter.game.screens;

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

  public ShopStage(Run run) {
    this.run = run;
    this.build();
  }

  @Override
  protected void build() {
    this.addBackdrop("shop", Art.bg("shop"), true);
    Shop shop = this.run.shop();
    WaveSpec next = this.run.currentWave();

    this.add(new Panel("panel_dark", 0, 236, 940, 56));
    this.add(new Label("Art Supply Shop", -455, 244, Look.TEXT_BIG, Look.GOLD, TextAlign.LEFT, 0).heading());
    String upcoming = "Next: wave " + next.number() + (next.isBoss() ? " - BOSS: copy a masterpiece"
        : " - paint " + Look.percent(next.target()) + (next.commission() != null ? ", client wants "
            + next.commission().description() : ""));
    this.add(new Label(upcoming, -455, 220, Look.SMALL, Look.CANVAS, TextAlign.LEFT, 0));
    this.add(new Label(this.run.money() + " drops", 420, 238, Look.TEXT_BIG, Look.GOLD, TextAlign.RIGHT, 0));
    this.add(icon(Art.DROP, 440, 238, 100));

    for (int i = 0; i < Shop.SLOTS; i++) {
      this.card(i, -345 + i * 230, 60);
    }

    // the tools and items carried
    this.add(new Panel("panel_dark", 0, -150, 940, 120));
    this.add(new Label("Tools " + this.run.tools().size() + "/" + Run.MAX_TOOLS, -455, -100, Look.SMALL, Look.CANVAS,
        TextAlign.LEFT, 0));
    List<Tool> tools = this.run.tools();
    for (int i = 0; i < Run.MAX_TOOLS; i++) {
      double x = -400 + i * 74;
      this.add(new Panel("slot_hover", x, -136, 64, 64));
      if (i >= tools.size()) {
        continue;
      }
      Tool t = tools.get(i);
      Sprite s = icon(Art.tool(t.type().id()), x, -136, 75);
      s.setTint(Look.lighter(Look.of(t.color()), 0.25));
      this.add(s);
      this.add(new Label("I II III IV".split(" ")[t.tier() - 1], x + 22, -112, Look.TEXT, Look.GOLD).heading());
      int index = i;
      if (tools.size() > 1) {
        this.add(new Button("Sell " + sellValue(t), x, -188, 66, 30, "button_grey", () -> {
          this.run.sellTool(index);
          this.rebuild();
        }));
      }
    }
    this.add(new Label("Items", 40, -100, Look.SMALL, Look.CANVAS, TextAlign.LEFT, 0));
    List<ItemType> items = this.run.items();
    for (int i = 0; i < items.size(); i++) {
      this.add(icon(Art.item(items.get(i).id()), 60 + (i % 12) * 34, -132 - (i / 12) * 34, 50));
    }
    Stats s = this.run.stats();
    this.add(new Label(String.format(java.util.Locale.ROOT, "Health %d/%d   Speed %d   Damage x%.2f   Splash x%.2f   Dry %.1fs   Fire x%.2f",
        (int) Math.ceil(this.run.health()), (int) s.maxHealth, (int) s.speed, s.damage, s.area, s.dryTime,
        s.fireRate), 40, -192, Look.SMALL, Look.MUTED, TextAlign.LEFT, 0));

    int cost = shop.rerollCost(this.run.wave());
    Button reroll = new Button("Reroll " + cost, -120, -245, 170, 44, "button_blue", () -> {
      if (shop.reroll(this.run)) {
        this.rebuild();
      }
    });
    reroll.setEnabled(this.run.money() >= cost);
    this.add(reroll);
    this.add(new Button("Start wave " + next.number(), 300, -245, 240, 48, "button_red",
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
      this.add(new Label("Sold", x, y, Look.TEXT_BIG, Look.MUTED));
      return;
    }
    Sprite pic;
    switch (offer) {
      case Offer.ToolOffer t -> {
        pic = icon(Art.tool(t.tool().type().id()), x, y + 70, 110);
        pic.setTint(Look.lighter(Look.of(t.tool().color()), 0.25));
      }
      case Offer.ItemOffer i -> {
        pic = icon(Art.item(i.item().id()), x, y + 70, 110);
        this.add(new Label(i.item().rarity.name().toLowerCase(), x, y + 112, Look.SMALL, Look.rgb(i.item().rarity.rgb)));
      }
    }
    this.add(pic);
    this.add(new Label(offer.label(), x, y + 10, Look.TEXT, Look.INK, TextAlign.CENTER, 190));
    this.add(new Label(offer.description(), x, y - 30, Look.SMALL, Look.INK, TextAlign.CENTER, 180));
    if (offer instanceof Offer.ToolOffer t && this.run.tools().stream().anyMatch(o -> o.canMergeWith(t.tool()))) {
      this.add(new Label("merges into tier " + (t.tool().tier() + 1), x, y - 62, Look.SMALL, Look.GOOD));
    }
    Button buy = new Button("Buy " + offer.price(), x, y - 95, 130, 40, () -> {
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
    Button lock = new Button(shop.isLocked(slot) ? "Locked" : "Lock", x + 70, y + 108, 64, 26,
        shop.isLocked(slot) ? "button" : "button_grey", () -> {
          shop.toggleLock(slot);
          this.rebuild();
        });
    this.add(lock);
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
