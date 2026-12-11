package painter.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CharacterTest {

  @Test
  void everyPainterStartsWithTheirToolInThePickedColour() {
    for (CharacterType c : CharacterType.values()) {
      Run run = new Run(1, c, Paint.BLUE);
      assertEquals(new Tool(c.startTool, Paint.BLUE, 1), run.tools().get(0), c.label);
      assertEquals(run.stats().maxHealth, run.health(), 1e-9, c.label + " starts healthy");
    }
  }

  @Test
  void theFavouriteToolIsStrongerThanForOthers() {
    Tool roller = new Tool(ToolType.ROLLER, Paint.RED, 1);
    Run muralist = new Run(1, CharacterType.MURALIST, Paint.RED);
    Run dabbler = new Run(1, CharacterType.DABBLER, Paint.RED);
    assertTrue(roller.damage(muralist.stats(), 0) > roller.damage(dabbler.stats(), 0));
    assertTrue(roller.splash(muralist.stats(), 0) > roller.splash(dabbler.stats(), 0));
    Tool spray = new Tool(ToolType.SPRAY, Paint.RED, 1);
    assertEquals(spray.damage(dabbler.stats(), 0), spray.damage(muralist.stats(), 0), 1e-9, "only the favourite");
  }

  @Test
  void quirksChangeTheNumbers() {
    assertTrue(new Run(1, CharacterType.MURALIST, Paint.RED).stats().maxHealth > new Stats().maxHealth);
    assertTrue(new Run(1, CharacterType.SPRAYER, Paint.RED).stats().speed > new Stats().speed);
    assertTrue(new Run(1, CharacterType.POINTILLIST, Paint.RED).stats().dots > 0);
    assertEquals(2, new Run(1, CharacterType.POINTILLIST, Paint.RED).tools().size());
  }

  @Test
  void thePuristIsSoldOnlyTheirColourAndGetsDoubleBonuses() {
    Run purist = new Run(7, CharacterType.PURIST, Paint.YELLOW);
    for (int i = 0; i < 40; i++) {
      purist.shop().restock(3, purist.random());
      for (Offer o : purist.shop().offers()) {
        if (o instanceof Offer.ToolOffer t) {
          assertEquals(Paint.YELLOW, t.tool().color());
        }
      }
    }
    purist.addTool(new Tool(ToolType.BALLOON, Paint.YELLOW, 1));
    Run dabbler = new Run(7, CharacterType.DABBLER, Paint.YELLOW);
    dabbler.addTool(new Tool(ToolType.BALLOON, Paint.YELLOW, 1));
    assertEquals(2 * dabbler.colorBonus(Paint.YELLOW), purist.colorBonus(Paint.YELLOW), 1e-9);
  }
}
