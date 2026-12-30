import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.*;
import java.nio.file.*;
import javax.imageio.ImageIO;

class Art {
    static final double TAU = Math.PI * 2.0;
    static final int UNIT = 1672;

    static int[] pixels(BufferedImage image) {
        return ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
    }
    static int height(int width) {
        return width * 9 / 16;
    }
    static BufferedImage canvas(int size) {
        return new BufferedImage(size, height(size), BufferedImage.TYPE_INT_RGB);
    }
    static int[] abbey(int size) {
        String resource = "assets/Abbey.png";
        InputStream source = Art.class.getResourceAsStream("/" + resource);
        try (InputStream stream = source != null ? source : Files.newInputStream(Path.of(resource))) {
            BufferedImage painting = ImageIO.read(stream);
            BufferedImage scaled = canvas(size);
            Graphics2D g = scaled.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            int h = height(size);
            double scale = Math.max((double)size/painting.getWidth(), (double)h/painting.getHeight());
            int dw = (int)Math.round(scale*painting.getWidth());
            int dh = (int)Math.round(scale*painting.getHeight());
            g.drawImage(painting,(size-dw)/2,(h-dh)/2,dw,dh,null);
            g.dispose();
            return pixels(scaled);
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível abrir " + resource, e);
        }
    }
    static double clip(double x) { return Math.max(0, Math.min(1, x)); }
    static double smooth(double x) { x = clip(x); return x*x*(3-2*x); }
    static double mix(double a, double b, double w) { return a+(b-a)*w; }
    static double frac(double f) { return f-Math.floor(f); }
    static int sat(int x) { return Math.min(255, Math.max(0,x)); }
    static int rgb(int r, int g, int b) { return sat(r)<<16 | sat(g)<<8 | sat(b); }
    static int lerp(int a, int b, int w) {
        return (((a&0xff00ff)*(256-w)+(b&0xff00ff)*w)&0xff00ff00) >>> 8
            | (((a&0xff00)*(256-w)+(b&0xff00)*w)&0xff0000) >>> 8;
    }
    static int tint(int a, int b, double t) { return lerp(a,b,(int)(256*clip(t))); }
    static int add(int c, int r, int g, int b) {
        return rgb((c>>16&255)+r, (c>>8&255)+g, (c&255)+b);
    }
    static int palette(double x, int... colors) {
        double f = clip(x)*(colors.length-1);
        int j = Math.min(colors.length-2,(int)f);
        return tint(colors[j], colors[j+1], f-j);
    }
}
