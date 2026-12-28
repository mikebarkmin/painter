package painter.core;

/** A change an item makes to one of the painter's numbers: see {@link Stat#change}. */
public record Modifier(Stat stat, double amount) {

  public void apply(Stats s) {
    this.stat.change(s, this.amount);
  }

  public boolean isGood() {
    return this.stat.isGood(this.amount);
  }

  public String describe() {
    return this.stat.describe(this.amount);
  }
}
