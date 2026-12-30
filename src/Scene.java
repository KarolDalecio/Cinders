import java.awt.*;
import java.awt.image.*;
import java.util.stream.IntStream;

final class Scene extends Art {
    static final int SECONDS = 12;
    final int width;
    private final BufferedImage image;
    private final int[] dst;
    private final Graphics2D graphics;
    private final Atmosphere atmosphere;
    private final Hearth hearth;
    private final CindersWind wind;

    Scene(int width) {
        this.width = width;
        image = canvas(width);
        graphics = image.createGraphics();
        dst = pixels(image);
        Flow field = new Flow();
        atmosphere = new Atmosphere(width,field,new Depth(width));
        hearth = new Hearth(width,field);
        wind = new CindersWind(width);
    }

    BufferedImage frame(double cycle) {
        double t = TAU*frac(cycle), fire = Hearth.pulse(t);
        IntStream.range(0,24).parallel().forEach(i -> {
            int first = i*height(width)/24, end = (i+1)*height(width)/24;
            atmosphere.paint(dst,first,end,t,fire);
            hearth.paint(dst,first,end,t,fire);
        });
        wind.silhouettes(graphics,t);
        wind.particles(dst,t);
        return image;
    }
}
