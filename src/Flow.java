import java.util.Random;
import static java.lang.Math.*;

final class Flow extends Art {
    static final int SIZE = 512;
    private final float[] table = new float[SIZE*SIZE];

    Flow() {
        Random random = new Random(4417);
        for (int cells = 4; cells <= SIZE; cells *= 2) {
            double[] grid = new double[cells*cells];
            for (int i = 0; i < grid.length; i++) grid[i] = random.nextDouble()*2-1;
            double amplitude = .78*pow(4.0/cells, .76);
            for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
                double u = x*cells/(double)SIZE, v = y*cells/(double)SIZE;
                int a = (int)u, b = (int)v;
                int c = (a+1)%cells, d = (b+1)%cells;
                double f = smooth(u-a), g = smooth(v-b);
                double above = mix(grid[b*cells+a],grid[b*cells+c],f);
                double below = mix(grid[d*cells+a],grid[d*cells+c],f);
                table[y*SIZE+x] += (float)(amplitude*mix(above,below,g));
            }
        }
    }
    double at(double x, double y) {
        int a = (int)(x+4096), b = (int)(y+4096);
        double u = x+4096-a, v = y+4096-b;
        int x0 = a&511, x1 = (a+1)&511, y0 = (b&511)<<9, y1 = ((b+1)&511)<<9;
        return mix(mix(table[y0+x0],table[y0+x1],u), mix(table[y1+x0],table[y1+x1],u),v);
    }
}
