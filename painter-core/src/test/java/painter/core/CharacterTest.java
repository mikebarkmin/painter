package painter.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CharacterTest {

  @Test
  void everyPainterStartsWithTheirToolInThePickedColour() {
    for (CharacterType c : CharacterType.values()) {
      Run run = new Run(1, c, Paint.BLUE);
      assertEquals(new Tool(c.startTool, 1), run.tools().get(0), c.label());
      assertEquals(run.stats().maxHealth, run.health(), 1e-9, c.label() + " starts healthy");
    }
  }

  @Test
  void theFavouriteToolIsStrongerThanForOthers() {
    Tool roller = new Tool(ToolType.ROLLER, 1);
    Run muralist = new Run(1, CharacterType.MURALIST, Paint.RED);
    Run dabbler = new Run(1, CharacterType.DABBLER, Paint.RED);
    assertTrue(roller.damage(muralist.stats()) > roller.damage(dabbler.stats()));
    assertTrue(roller.splash(muralist.stats()) > roller.splash(dabbler.stats()));
    Tool spray = new Tool(ToolType.SPRAY, 1);
    assertEquals(spray.damage(dabbler.stats()), spray.damage(muralist.stats()), 1e-9, "only the favourite");
  }

  @Test
  void quirksChangeTheNumbers() {
    assertTrue(new Run(1, CharacterType.MURALIST, Paint.RED).stats().maxHealth > new Stats().maxHealth);
    assertTrue(new Run(1, CharacterType.SPRAYER, Paint.RED).stats().speed > new Stats().speed);
    assertTrue(new Run(1, CharacterType.POINTILLIST, Paint.RED).stats().dots > 0);
    assertEquals(2, new Run(1, CharacterType.POINTILLIST, Paint.RED).tools().size());
  }

  @Test
  void thePuristPaintsEveryWaveInTheirColour() {
    Run purist = new Run(7, CharacterType.PURIST, Paint.YELLOW);
    for (int w = 1; w <= 12; w++) {
      assertEquals(java.util.List.of(Paint.YELLOW), purist.waveColours(), "wave " + w);
      purist.finishWave(new WaveResult(1, 0.3, 10));
    }
    Run dabbler = new Run(7, CharacterType.DABBLER, Paint.YELLOW);
    dabbler.finishWave(new WaveResult(1, 0.3, 10));
    dabbler.finishWave(new WaveResult(1, 0.3, 10));
    assertEquals(2, dabbler.waveColours().size(), "others paint in the wave's colours");
  }
}
