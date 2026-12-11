package painter.core;

import java.util.function.Consumer;

/** Things to buy that change the painter's {@link Stats}. */
public enum ItemType {
  QUICK_DRY("Quick-Dry Formula", "Paint dries 25% faster", Rarity.COMMON, 14, s -> s.dryTime *= 0.75),
  THICK_PIGMENT("Thick Pigment", "Cleaners miss 30% of your paint", Rarity.RARE, 26, s -> s.cleanResist = 1 - (1 - s.cleanResist) * 0.7),
  BIGGER_BRISTLES("Bigger Bristles", "+15% splash size", Rarity.COMMON, 16, s -> s.area *= 1.15),
  CANVAS_SHOES("Canvas Shoes", "Your feet leave a paint trail", Rarity.RARE, 22, s -> s.footTrail += 9),
  TURPENTINE("Turpentine Flask", "+20% damage", Rarity.COMMON, 15, s -> s.damage *= 1.2),
  PATRON("Gallery Patron", "+20% paint drops, -3 health", Rarity.RARE, 20, s -> {
    s.income *= 1.2;
    s.maxHealth -= 3;
  }),
  COLOR_THEORY("Color Theory Book", "Mixed colours work 50% stronger", Rarity.RARE, 24, s -> s.mixPower *= 1.5),
  EASEL("Easel", "Standing still: +50% fire rate", Rarity.EPIC, 30, s -> s.stillFireRate *= 1.5),
  BERET("Lucky Beret", "+5 health", Rarity.COMMON, 12, s -> s.maxHealth += 5),
  PALETTE("Big Palette", "+10% fire rate", Rarity.COMMON, 15, s -> s.fireRate *= 1.1),
  COFFEE("Studio Coffee", "+12% speed, +5% fire rate", Rarity.COMMON, 13, s -> {
    s.speed *= 1.12;
    s.fireRate *= 1.05;
  }),
  APRON("Stained Apron", "+1 armor, +20% pickup range", Rarity.COMMON, 12, s -> {
    s.armor += 1;
    s.pickupRange *= 1.2;
  });

  public final String label;
  public final String description;
  public final Rarity rarity;
  public final int price;
  private final Consumer<Stats> effect;

  ItemType(String label, String description, Rarity rarity, int price, Consumer<Stats> effect) {
    this.label = label;
    this.description = description;
    this.rarity = rarity;
    this.price = price;
    this.effect = effect;
  }

  public void apply(Stats stats) {
    this.effect.accept(stats);
  }

  /** The picture's name under assets/items. */
  public String id() {
    return this.name().toLowerCase();
  }
}
