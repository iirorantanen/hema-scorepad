import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** The "shot" verb of emulator.sh: halves a screenshot in place, so reading it as an image costs about half the tokens. */
class Half {
    public static void main(String[] args) throws Exception {
        File file = new File(args[0]);
        BufferedImage full = ImageIO.read(file);
        BufferedImage half = new BufferedImage(full.getWidth() / 2, full.getHeight() / 2, BufferedImage.TYPE_INT_RGB);
        var g = half.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(full, 0, 0, half.getWidth(), half.getHeight(), null);
        g.dispose();
        ImageIO.write(half, "png", file);
    }
}
