package painter.core;

/** Something on the shop's counter. */
public sealed interface Offer {
  int price();

  String label();

  String description();

  record ToolOffer(Tool tool, int price) implements Offer {
    public String label() {
      return this.tool.label();
    }

    public String description() {
      return this.tool.type().description();
    }
  }

  record ItemOffer(ItemType item, int price) implements Offer {
    public String label() {
      return this.item.label();
    }

    public String description() {
      return this.item.description();
    }
  }
}
