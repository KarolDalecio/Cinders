import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import static java.lang.Math.*;

final class Depth extends Art {
    final byte[] knight, air, glint, halo, sky;
    final int[] base;
    private final BufferedImage mask;
    private final Graphics2D pen;

    private void polygon(int... xy) {
        Path2D p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i],xy[i+1]);
        p.closePath();
        pen.fill(p);
    }
    private static double falloff(double dx, double dy) { return exp(-dx*dx-dy*dy); }

    Depth(int width) {
        mask = canvas(width);
        pen = mask.createGraphics();
        pen.scale(width/(double)UNIT, width/(double)UNIT);
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        pen.setColor(Color.WHITE);
        polygon(0,558,132,577,217,528,277,473,297,450,314,391,340,360,367,329,
            392,298,439,277,483,301,513,293,511,274,528,276,558,279,560,263,
            573,287,582,320,569,358,529,381,504,361,532,399,568,414,612,406,
            652,429,674,487,672,538,660,559,668,656,695,708,770,760,628,859,
            272,940,0,940);
        pen.setColor(Color.BLACK);
        polygon(503,468,518,459,546,470,513,486);
        polygon(597,622,607,609,625,671,624,706,606,677);
        pen.setColor(Color.WHITE);
        int len = width*height(width);
        knight = new byte[len]; air = new byte[len]; glint = new byte[len];
        halo = new byte[len]; sky = new byte[len]; base = abbey(width);
        int[] shape = pixels(mask);
        for (int p = 0; p < len; p++) knight[p] = (byte)shape[p];
        polygon(0,0,338,0,303,127,315,279,291,325,313,398,291,517,120,564,0,600);
        polygon(0,715,695,717,749,700,777,723,907,779,1030,773,1146,802,1288,796,1316,765,
            1395,776,1470,729,1558,690,1672,623,1672,941,0,941);
        polygon(1024,827,1060,564,1032,560,1030,553,1063,552,1078,495,1072,486,
            1085,475,1095,487,1080,557,1111,572,1109,578,1079,565,1037,828);
        pen.dispose();
        double unit = UNIT/(double)width;
        for (int y = 0, p = 0; y < height(width); y++) for (int x = 0; x < width; x++,p++) {
            double u = x*unit, v = y*unit;
            int c = base[p], r = c>>16&255, g = c>>8&255, b = c&255;
            double l = (.27*r+.59*g+.14*b)/255.;
            double actor = (knight[p]&255)/255.;
            double background = 1-(shape[p]&255)/255.;
            double cloud = smooth((845-u-.34*v)/125);
            double overCliff = smooth((u-1125)/206)*smooth((232-v)/134);
            double high = smooth((387-v)/130)*max(cloud,overCliff)*smooth((u-301)/75)*background;
            double fog = smooth((v-218)/182)*smooth((810-v)/168)*background;
            double distance = hypot(u-547.5,v-166)-65;
            double crown = exp(-abs(distance)/17.8);
            halo[p] = (byte)(255*crown);
            sky[p] = (byte)(255*high);
            air[p] = (byte)(255*fog*clip(.34+1.3*l));
            double torch = falloff((u-889)/210,(v-769)/156);
            double iron = falloff((u-647)/154,(v-551)/310)+.27*falloff((u-548)/101,(v-328)/140);
            double sword = falloff((u-1056)/47,(v-668)/128);
            double pool = falloff((u-852)/164,(v-909)/53);
            double metal = clip(1.7-abs(u-(1031+(824-v)*.151))/7);
            double hot = .22*torch+actor*iron*(.046+.51*l)+sword*metal*(.08+.8*l)+pool*(.08+1.23*l);
            glint[p] = (byte)(255*clip(hot+.65*torch*max(0,(r-g)/124.)));
            double contrast = .103;
            double shoulder = actor*clip(l*2.5)*6;
            double cold = (1-actor)*(.4+.6*background)*(1-max(0,(r-g)/255.));
            double grading = 1+contrast+.043*actor;
            double blacks = 9+actor*2;
            base[p] = rgb((int)(r*grading-blacks-5*cold+shoulder*.78),
                          (int)(g*grading-blacks+shoulder*.82),
                          (int)(b*grading-blacks+4*cold+shoulder*.97));
        }
    }
}
