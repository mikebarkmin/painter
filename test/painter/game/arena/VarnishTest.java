package painter.game.arena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.openpatch.scratch.Pixels;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.internal.Game;
import painter.core.Paint;
import painter.core.PaintGrid;
import painter.core.Template;
import painter.game.Look;

class VarnishTest {
  @Test
  void inkCoversSpillsAndCanvasGrainWhenThePaintingIsCaptured() {
    Game game = Game.headless(960, 540);
    Stage stage = new Stage();
    game.setStage(stage);
    PaintGrid grid = new PaintGrid(160, 90, 6);
    Template template = Template.gridMaster().outlined();
    RegionShapes shapes = new RegionShapes(grid, template);
    Outlines ink = new Outlines(stage, grid, template, shapes);
    ink.update();
    // A broad mark on the bare side of the first vertical line reaches across its edge.
    grid.paint(grid.centerX(50), grid.centerY(15), 0.1, Paint.YELLOW, 1);
    grid.dryAll();
    Varnish varnish = new Varnish(stage, grid, shapes, ink);
    while (!varnish.step()) {
      game.runTicks(1);
    }
    Pixels picture = Pixels.of(stage);
    assertTrue(picture.getColor(303, 93).getRed() > 150);
    for (int y = 10; y < 530; y++) {
      assertEquals(Look.INK.getRed(), picture.getColor(299, y).getRed(), 1, "ink at row " + y);
    }
  }
}
