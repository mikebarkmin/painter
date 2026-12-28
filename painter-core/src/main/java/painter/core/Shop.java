package painter.core;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** The art-supply shop between waves: four offers, rerolls that get dearer, locks that keep an offer. */
public final class Shop {

  public static final int SLOTS = 4;

  // A fifth, temporary offer lets a post-boss reward coexist with four held cards.
  private Offer[] offers = new Offer[SLOTS];
  private final boolean[] locked = new boolean[SLOTS];
  private int rerolls;
  /** Items not unlocked yet: never offered. Not saved: the game hands them over again. */
  private final java.util.Set<ItemType> notYet = java.util.EnumSet.noneOf(ItemType.class);
  private final java.util.Set<ToolType> lockedTools = java.util.EnumSet.noneOf(ToolType.class);

  public void lockTools(java.util.Collection<ToolType> tools) {
    this.lockedTools.clear();
    this.lockedTools.addAll(tools);
  }

  /** One-off items carried already: never offered again. */
  private final java.util.Set<ItemType> uniqueOwned = java.util.EnumSet.noneOf(ItemType.class);
  /** A one-colour painter's colour (the shop keeps it for items about colours), or null. */
  private Paint onlyColour;

  /**
   * How well an offer suits what the painter carries, from -1 (it would weaken it) to 2 (just
   * what it needs). Luck makes offers that suit likelier and those that do not rarer.
   */
  public interface Fit {
    double of(ToolType type);

    double of(ItemType item);

    Fit NONE = new Fit() {
      public double of(ToolType type) {
        return 0;
      }

      public double of(ItemType item) {
        return 0;
      }
    };
  }

  private Fit fit = Fit.NONE;

  /** Where the shop learns what suits the painter (the run). */
  public void fitTo(Fit fit) {
    this.fit = fit;
  }

  /** An offer's weight times what luck does with how well it fits: nothing without luck. */
  static double suited(double weight, double fit, double luck) {
    double pull = Math.min(1.5, Math.max(0, luck) * 0.03);
    return weight * Math.max(0.1, 1 + pull * fit);
  }

  /** A painter of one colour: the shop leaves out what is about changing colours. */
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
    return slot < SLOTS && this.locked[slot];
  }

  public void toggleLock(int slot) {
    if (slot < SLOTS && this.offers[slot] != null) {
      this.locked[slot] = !this.locked[slot];
    }
  }

  public int rerollCost(int wave) {
    return 2 + wave / 2 + 2 * this.rerolls;
  }

  /** A new shop visit: unlocked slots get new offers, rerolls are cheap again. */
  public void restock(int wave, Random rnd) {
    this.restock(wave, rnd, 0);
  }

  /** A new shop visit for a painter with {@code luck}: rare offers and better tools come oftener. */
  public void restock(int wave, Random rnd, double luck) {
    this.rerolls = 0;
    this.offers = Arrays.copyOf(this.offers, SLOTS);
    this.fill(wave, rnd, luck);
    if ((wave == 11 || wave == 16) && Arrays.stream(this.offers).noneMatch(Shop::legendary)) {
      List<ItemType> choices = this.legendaryChoices();
      if (!choices.isEmpty()) {
        int slot = 0;
        while (slot < SLOTS && this.locked[slot]) {
          slot++;
        }
        if (slot == SLOTS) {
          this.offers = Arrays.copyOf(this.offers, SLOTS + 1);
        }
        ItemType item = choices.get(rnd.nextInt(choices.size()));
        this.offers[slot] = new Offer.ItemOffer(item, scaled(item.price, wave));
      }
    }
  }

  /** Pays for and draws new offers in the unlocked slots. */
  public boolean reroll(Run run) {
    int cost = this.rerollCost(run.wave());
    if (!run.spend(cost)) {
      return false;
    }
    this.rerolls++;
    this.fill(run.wave(), run.stream("reroll", run.wave(), this.rerolls), run.stats().luck);
    return true;
  }

  /** Items not to offer: those not unlocked yet. */
  public void lock(java.util.Collection<ItemType> items) {
    this.notYet.clear();
    this.notYet.addAll(items);
  }

  private static boolean legendary(Offer offer) {
    return offer instanceof Offer.ItemOffer i && i.item().rarity == Rarity.LEGENDARY;
  }

  boolean canOwn(ItemType item) {
    // a painter of one colour never mixes: nothing about colours or mixes is for them
    if (this.onlyColour != null && (item == ItemType.COLOUR_WHEEL || item == ItemType.PRISMATIC_PALETTE
        || item == ItemType.COLOR_THEORY || item == ItemType.PRUSSIAN_BLUE)) {
      return false;
    }
    return !this.uniqueOwned.contains(item) && (item.rarity != Rarity.LEGENDARY
        || this.uniqueOwned.stream().filter(i -> i.rarity == Rarity.LEGENDARY).count() < Run.MAX_LEGENDARIES);
  }

  private List<ItemType> legendaryChoices() {
    return Arrays.stream(ItemType.values()).filter(i -> i.rarity == Rarity.LEGENDARY
        && this.canOwn(i) && !this.notYet.contains(i)).toList();
  }

  private void clear(int slot) {
    this.offers[slot] = null;
    if (slot < SLOTS) {
      this.locked[slot] = false;
    }
  }

  /** Remove duplicate offers and release locked legendaries once both spaces are full. */
  void own(ItemType item) {
    if (item.rarity == Rarity.LEGENDARY || item.hasWaveEffect()) {
      this.uniqueOwned.add(item);
      for (int slot = 0; slot < this.offers.length; slot++) {
        if (this.offers[slot] instanceof Offer.ItemOffer offer && !this.canOwn(offer.item())) {
          this.clear(slot);
        }
      }
    }
  }

  public boolean hasBonus() {
    return this.offers.length > SLOTS && this.offers[SLOTS] != null;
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
    if (offer instanceof Offer.ItemOffer i && !this.canOwn(i.item())) {
      return false;
    }
    run.spend(offer.price());
    switch (offer) {
      case Offer.ToolOffer t -> run.addTool(t.tool());
      case Offer.ItemOffer i -> {
        Offer[] before = this.offers.clone();
        run.addItem(i.item());
        // Other cards withdrawn by the ownership limit were never bought. Keep their slots useful.
        for (int j = 0; j < SLOTS; j++) {
          if (j != slot && before[j] != null && this.offers[j] == null) {
            this.offers[j] = this.draw(run.wave(), run.stream("refill", run.wave(), this.rerolls, j),
                run.stats().luck);
          }
        }
      }
    }
    this.clear(slot);
    return true;
  }

  /** Writes the shop into a saved run. */
  void save(Run.Saved s) {
    s.offers = new String[this.offers.length];
    for (int i = 0; i < this.offers.length; i++) {
      s.offers[i] = switch (this.offers[i]) {
        case null -> "";
        case Offer.ToolOffer t -> "tool " + Run.Saved.tool(t.tool()) + " " + t.price();
        case Offer.ItemOffer it -> "item " + it.item().id() + " " + it.price();
      };
    }
    s.locked = this.locked.clone();
    s.rerolls = this.rerolls;
    s.onlyColour = this.onlyColour == null ? "" : this.onlyColour.name().toLowerCase();
  }

  /** Reads the shop back from a saved run. */
  void restore(Run.Saved s) {
    this.offers = new Offer[s.offers.length > SLOTS ? SLOTS + 1 : SLOTS];
    for (int i = 0; i < this.offers.length && i < s.offers.length; i++) {
      String[] w = s.offers[i].split(" ");
      this.offers[i] = switch (w[0]) {
        // "tool spray 1 26", or "tool spray red 1 26" from before tools lost their colour
        case "tool" -> new Offer.ToolOffer(Run.Saved.tool(w[1] + " " + w[w.length - 2]),
            Integer.parseInt(w[w.length - 1]));
        case "item" -> new Offer.ItemOffer(ItemType.valueOf(w[1].toUpperCase()), Integer.parseInt(w[2]));
        default -> null;
      };
      if (i < SLOTS) {
        this.locked[i] = i < s.locked.length && s.locked[i] && this.offers[i] != null;
      }
    }
    this.rerolls = s.rerolls;
    this.onlyColour = s.onlyColour.isEmpty() ? null : Paint.valueOf(s.onlyColour.toUpperCase());
  }

  private void fill(int wave, Random rnd, double luck) {
    for (int i = 0; i < SLOTS; i++) {
      if (!this.locked[i]) {
        this.offers[i] = draw(wave, rnd, luck);
      }
    }
  }

  /** One of {@code options}, each as likely as its weight. */
  private static <T> T pick(T[] options, java.util.function.ToDoubleFunction<T> weight, Random rnd) {
    double total = 0;
    for (T o : options) {
      total += weight.applyAsDouble(o);
    }
    double r = rnd.nextDouble() * total;
    for (T o : options) {
      r -= weight.applyAsDouble(o);
      if (r < 0) {
        return o;
      }
    }
    return options[options.length - 1];
  }

  static int scaled(int base, int wave) {
    return (int) Math.round(base * (1 + 0.1 * (wave - 1)));
  }

  Offer draw(int wave, Random rnd) {
    return this.draw(wave, rnd, 0);
  }

  /**
   * One offer. Each point of luck makes rare and epic items 2% likelier, better tools too, and
   * offers that suit what the painter carries likelier (see {@link Fit}).
   */
  Offer draw(int wave, Random rnd, double luck) {
    double lucky = 1 + Math.max(0, luck) * 0.02;
    if (rnd.nextBoolean()) {
      // a painter of one colour is never offered the pen of every colour
      ToolType type = pick(ToolType.values(), t -> this.lockedTools.contains(t)
          || (t.anyColour() && this.onlyColour != null) ? 0
          : suited(t.rarity.weight(wave, luck), this.fit.of(t), luck), rnd);
      int tier = 1;
      if (wave >= 12 && rnd.nextDouble() < 0.15 * lucky) {
        tier = 3;
      } else if (wave >= 6 && rnd.nextDouble() < 0.25 * lucky) {
        tier = 2;
      }
      Tool tool = new Tool(type, tier);
      return new Offer.ToolOffer(tool, scaled(tool.price(), wave));
    }
    // All eligible legendaries together have the weight of the former single legendary.
    List<ItemType> choices = this.legendaryChoices();
    ItemType item = pick(ItemType.values(), i -> {
      if (i.rarity == Rarity.LEGENDARY) {
        return choices.contains(i) ? i.rarity.weight(wave, luck) / choices.size() : 0;
      }
      return this.notYet.contains(i) || !this.canOwn(i) ? 0 : suited(i.rarity.weight(wave, luck), this.fit.of(i), luck);
    }, rnd);
    return new Offer.ItemOffer(item, scaled(item.price, wave));
  }
}
