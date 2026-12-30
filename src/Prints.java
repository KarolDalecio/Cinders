import java.awt.image.*;
import java.util.*;
import static java.lang.Math.*;

final class Prints {
    enum Style { ASCII, PONTILHISMO, AREIA }
    static final int INK = 0x040508;
    static final String CHARS=" .:-=+*x%#@";
    static final int[][] FONT = {
        { 0, 0, 0, 0, 0, 0, 0 },
        { 0, 0, 0, 0, 0, 6, 6 },
        { 0, 6, 6, 0, 6, 6, 0 },
        { 0, 0, 0, 31, 0, 0, 0 },
        { 0, 0, 31, 0, 31, 0, 0 },
        { 0, 4, 4, 31, 4, 4, 0 },
        { 0, 21, 14, 31, 14, 21, 0 },
        { 0, 17, 27, 14, 14, 27, 17 },
        { 25, 27, 6, 14, 12, 27, 19 },
        { 10, 10, 31, 10, 31, 10, 10 },
        { 14, 31, 19, 21, 23, 24, 15 }
    };
    private static final int COLS = 320, ROWS = 135;
    final int size, width, height, sourceHeight;
    final int[] grains;
    final int[] glyph = new int[COLS*ROWS];
    final int[] brightness = new int[256];
    final int[] tone = new int[256];
    final int[] sand = new int[256];
    final int[][][] masks;
    final int[] dots;
    final int columns;
    final int[] ix = new int[COLS+1], iy = new int[ROWS+1];

    Prints(int size, int source) {
        this.size = size; width = source;
        height = Art.height(size); sourceHeight = Art.height(source);
        Random rnd = new Random(57);
        for (int i = 0; i<256; i++) {
            double x = i/255.;
            brightness[i] = (int)(Art.clip(1.46*pow(x, .78))*255);
            tone[i] = (int)(pow(x, .86)*255);
            sand[i] = Art.palette(x, 0x483333, 0x875b40, 0xcf985b, 0xe3bd81, 0xffe3ac, 0xffefcf, 0xfffff1);
        }
        grains = new int[size*height];
        for (int i = 0; i<grains.length; i++) grains[i] = rnd.nextInt();
        for (int i = 0; i <= COLS; i++) ix[i] = i*source/COLS;
        for (int i = 0; i <= ROWS; i++) iy[i] = i*sourceHeight/ROWS;
        masks = new int[4][FONT.length][];
        for (int j = 0; j<4; j++) for (int index = 0; index<FONT.length; index++) {
            int w = size/COLS+(j&1), h = height/ROWS+(j>>1);
            int[] m = masks[j][index] = new int[w*h];
            for (int y = 0; y<h; y++) for (int x = 0; x<w; x++) {
                int count = 0;
                for (int a = 0; a<5; a++) for (int b = 0; b<5; b++) {
                    int xx = (int) floor(((x+.1+.2*a)/w)*6.0);
                    int yy = (int) floor(((y+.1+.2*b)/h)*8);
                    if (xx >= 0 && xx<5 && yy >= 0 && yy<7 && (FONT[index][yy]&(16>>xx)) != 0) count++;
                }
                m[y*w+x] = min(256, count*13);
            }
        }
        columns = source < 1000 ? 520 : 704;
        int nx = columns, ny = source < 1000 ? 324 : 438;
        dots = new int[(nx+2)*(ny+2)*4];
        int p = 0;
        for (int y = -1; y <= ny; y++) for (int x = -1; x <= nx; x++) {
            double cx = (x+(y&1)*.5+rnd.nextDouble()*.43-.215)/nx;
            double cy = (y+rnd.nextDouble()*.43-.215)/ny;
            dots[p++] = (int)(cx*size*16); dots[p++] = (int)(cy*height*16);
            dots[p++] = min(sourceHeight-1, max(0, (int)(cy*sourceHeight)))*width+min(width-1, max(0, (int)(cx*width)));
            dots[p++] = rnd.nextInt();
        }
    }
    BufferedImage blank() { return Art.canvas(size); }
    void draw(BufferedImage scene, Style style, BufferedImage frame) {
        int[] in = Art.pixels(scene), out = Art.pixels(frame);
        switch (style) {
            case ASCII -> ascii(in, out);
            case PONTILHISMO -> dots(in, out);
            case AREIA -> sand(in, out);
        }
    }
    static int lum(int r, int g, int b) { return (r*90+g*133+b*33)>>8; }
    static int lum(int c) { return lum(c>>16&255, c>>8&255, c&255); }

    private void ascii(int[] in, int[] out) {
        Arrays.fill(out, INK);
        for (int y = 0; y<ROWS; y++) {
            int y0 = y*height/ROWS, h = (y+1)*height/ROWS-y0;
            for (int x = 0; x<COLS; x++) {
                int r = 0, g = 0, b = 0, peak = 0, high = 0, low = 255;
                int count = (iy[y+1]-iy[y])*(ix[x+1]-ix[x]);
                for (int j = iy[y]; j<iy[y+1]; j++) for (int i = ix[x]; i<ix[x+1]; i++) {
                    int c = in[j*width+i], k = lum(c);
                    r += (c>>16)&255; g += (c>>8)&255; b += c&255;
                    if (k>high) { high = k; peak = c; }
                    low = min(k, low);
                }
                int avg = Art.rgb(r/count, g/count, b/count);
                int l = lum(avg);
                int q = Art.lerp(avg, peak, min(66, high-l));
                int value = lum(q);
                int j = min(10, (int)(sqrt(max(0, value-9)*.46)+.55));
                if (value<14) j = 0;
                if (high-low>89 && j<5) j = 5;
                if (j == 3) j = (x*17+y*11)%4 == 0 ? 3 : 4;
                if (value>147) j = value>193?10:9;
                glyph[y*COLS+x] = j;
                if (j == 0) continue;
                int red = q>>16&255, green = q>>8&255, blue = q&255;
                int color = Art.rgb(brightness[red],brightness[green],brightness[blue]);
                int x0 = x*size/COLS, w = (x+1)*size/COLS-x0;
                int[] mask = masks[(w-size/COLS)+2*(h-height/ROWS)][j];
                for (int v = 0, m = 0; v<h; v++) {
                    int a = (y0+v)*size+x0;
                    for (int u = 0; u<w; u++) {
                        int k = mask[m++];
                        if (k != 0) out[a+u] = k == 256?color:Art.lerp(INK, color, k);
                    }
                }
            }
        }
    }
    String text() {
        StringBuilder s = new StringBuilder((COLS+1)*ROWS);
        for (int i = 0; i<glyph.length; i++) {
            s.append(CHARS.charAt(glyph[i]));
            if (i%COLS == COLS-1) s.append('\n');
        }
        return s.toString();
    }
    private void dots(int[] in, int[] out) {
        Arrays.fill(out, INK);
        double spacing = size/(double)columns;
        for (int i = 0; i<dots.length; i += 4) {
            int c = in[dots[i+2]], seed = dots[i+3];
            double x = dots[i]/16., y = dots[i+1]/16.;
            int l = lum(c);
            double radius = spacing*(.374+.202*sqrt(l/255.)+.089*((seed&255)/255.));
            int r = c>>16&255, g = c>>8&255, b = c&255;
            int heat = ((seed>>8&31)-15)*min(86, l)/143;
            int color = Art.rgb(tone[r]+(r>>3)+heat, tone[g]+(g>>3)-heat/2, tone[b]+(b>>3)-heat);
            int x0 = max(0, (int)(x-radius)), x1 = min(size-1, (int)(x+radius+1));
            int y0 = max(0, (int)(y-radius)), y1 = min(height-1, (int)(y+radius+1));
            double d = radius+.5;
            for (int v = y0; v <= y1; v++) for (int u = x0; u <= x1; u++) {
                double k = (x-u)*(x-u)+(y-v)*(y-v);
                if (k>d*d) continue;
                int p = size*v+u;
                double a = d-sqrt(k);
                out[p] = a >= 1?color:Art.lerp(out[p], color, (int)(256*a));
            }
        }
    }

    private void sand(int[] in, int[] out) {
        Arrays.fill(out, 0x080708);
        for (int y = 0, p = 0; y<height; y++) {
            int row = (y*sourceHeight/height)*width;
            for (int x = 0; x<size; x++, p++) {
                int seed = grains[p], c = in[row+x*width/size], l = lum(c);
                int density = max(0, (l*4+tone[l]*3)/6-5);
                if ((seed&255)>density) continue;
                int k = Art.sat((l*3+(seed>>8&255))/4+27);
                int a = ((seed>>>16)&127)+158;
                a = min(a, 256);
                int color = Art.lerp(0x080708, sand[k], a);
                out[p] = color;
                if ((seed&0x1000000) != 0 && x>0) out[p-1] = Art.lerp(out[p-1], color, 124);
                if ((seed&0x6000000) == 0 && y>0) out[p-size] = Art.lerp(out[p-size], color, 104);
            }
        }
    }
}
