package painter.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** The art-supply shop between waves: four offers, rerolls that get dearer, locks that keep an offer. */
public final class Shop {

  public static final int SLOTS = 4;

  private final Offer[] offers = new Offer[SLOTS];
  private final boolean[] locked = new boolean[SLOTS];
  private int rerolls;
  /** The only colour tools come in, or null for all three. */
  private Paint onlyColour;

  /** Lets the shop sell tools of one colour only (the Purist's rule). */
  public void sellOnly(Paint colour) {
    this.onlyColour = colour;
  }

  public List<Offer> offers() {
    return Arrays.asList(this.offers.clone());
  }

  public Offer offer(int slot) {
    return this.offers[slot];
  }

  public boolean isLocked(int slot) {
    return this.locked[slot];
  }

  public void toggleLock(int slot) {
    if (this.offers[slot] != null) {
      this.locked[slot] = !this.locked[slot];
    }
  }

  public int rerollCost(int wave) {
    return 2 + wave / 2 + 2 * this.rerolls;
  }

  /** A new shop visit: unlocked slots get new offers, rerolls are cheap again. */
  public void restock(int wave, Random rnd) {
    this.rerolls = 0;
    this.fill(wave, rnd);
  }

  /** Pays for and draws new offers in the unlocked slots. */
  public boolean reroll(Run run) {
    int cost = this.rerollCost(run.wave());
    if (!run.spend(cost)) {
      return false;
    }
    this.rerolls++;
    this.fill(run.wave(), run.random());
    return true;
  }

  /** Buys the offer in {@code slot}; false when it is empty, too dear or there is no room for a tool. */
  public boolean buy(int slot, Run run) {
    Offer offer = this.offers[slot];
    if (offer == null || run.money() < offer.price()) {
      return false;
    }
    if (offer instanceof Offer.ToolOffer t && !run.canTake(t.tool())) {
      return false;
    }
    run.spend(offer.price());
    switch (offer) {
      case Offer.ToolOffer t -> run.addTool(t.tool());
      case Offer.ItemOffer i -> run.addItem(i.item());
    }
    this.offers[slot] = null;
    this.locked[slot] = false;
    return true;
  }

  private void fill(int wave, Random rnd) {
    for (int i = 0; i < SLOTS; i++) {
      if (!this.locked[i]) {
        this.offers[i] = draw(wave, rnd);
      }
    }
  }

  static int scaled(int base, int wave) {
    return (int) Math.round(base * (1 + 0.1 * (wave - 1)));
  }

  Offer draw(int wave, Random rnd) {
    if (rnd.nextBoolean()) {
      ToolType[] types = ToolType.values();
      ToolType type = types[rnd.nextInt(types.length)];
      int tier = 1;
      if (wave >= 12 && rnd.nextDouble() < 0.15) {
        tier = 3;
      } else if (wave >= 6 && rnd.nextDouble() < 0.25) {
        tier = 2;
      }
      Paint colour = Paint.PRIMARIES[rnd.nextInt(3)];
      Tool tool = new Tool(type, this.onlyColour != null ? this.onlyColour : colour, tier);
      return new Offer.ToolOffer(tool, scaled(tool.price(), wave));
    }
    List<ItemType> pool = new ArrayList<>();
    for (ItemType item : ItemType.values()) {
      int weight = item.rarity.weight + (item.rarity == Rarity.COMMON ? 0 : wave * 2);
      for (int w = 0; w < weight; w++) {
        pool.add(item);
      }
    }
    ItemType item = pool.get(rnd.nextInt(pool.size()));
    return new Offer.ItemOffer(item, scaled(item.price, wave));
  }
}
