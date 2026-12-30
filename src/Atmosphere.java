import static java.lang.Math.*;

final class Atmosphere extends Art {
    final Flow flow;
    final Depth depth;
    final int width;
    final double unit;

    Atmosphere(int size, Flow flow, Depth depth) {
        this.flow = flow;
        this.depth = depth;
        width = size;
        unit = UNIT/(double)size;
    }
    void paint(int[] dst, int first, int end, double t, double fire) {
        double wind = 512*t/TAU;
        double slope = 18*sin(t), wobble = 15*cos(2*t);
        double glow = .72+.14*sin(t*2)+.10*sin(t*5-.5)+.04*sin(t*12);
        for (int y = first, p = first*width; y < end; y++) {
            double v = y*unit;
            for (int x = 0; x < width; x++, p++) {
                double u = x*unit;
                int c = depth.base[p];
                int sky = depth.sky[p]&255, air = depth.air[p]&255;
                int halo = depth.halo[p]&255;
                if (sky > 0) {
                    double broad = flow.at(u*.84+wind,v*1.6+slope);
                    double fine = flow.at(u*1.38+wind*2+25*broad,v*2.51+34*broad+wobble);
                    double scud = .72*broad+.28*fine;
                    int power = (int)(sky*.19*scud);
                    c = add(c,power,power,power+power/7);
                    double veil = smooth((scud-.15)*1.9);
                    c = lerp(c,0x43454a,(int)(veil*sky*.39));
                    if (halo > 1) {
                        double w = flow.at(5*u+wind*2, v*5+wind*3);
                        double k = halo*glow*(.58+w*.33+fine*.23);
                        c = add(c,(int)(k*.88),(int)(k*.32),(int)(k*.095));
                    }
                }
                if (air > 0) {
                    double n = flow.at(.52*u+wind,v*1.64+wobble);
                    double detail = flow.at(1.54*u+2*wind,4.03*v+25*n+slope);
                    double roll = .71*n+.29*detail;
                    double f = smooth(.38+roll*1.01);
                    int mist = (int)(air*f*.32);
                    int shadow = (int)(air*(.079-.064*roll));
                    c = lerp(add(c,-shadow,-shadow,-shadow),0xd2d3d1,mist);
                }
                if (u > 1416 && u < 1454 && v > 318 && v < 448) {
                    double reach = (v-318)/130;
                    double flowX = 1448 - 18*smooth(reach*1.45);
                    double edge = smooth((10-abs(u-flowX))/9)*smooth(reach*7)*smooth(3*(1-reach));
                    double foam = flow.at(u*7.0, v*4.1-5*wind);
                    c = lerp(c,0xdbe3e4,(int)(edge*clip(.4+.65*foam)*133));
                }
                int strength = depth.glint[p]&255;
                if (strength > 0) {
                    double s = strength*fire;
                    c = add(c,(int)(.63*s),(int)(.194*s),(int)(.035*s));
                }
                dst[p] = c;
            }
        }
    }
}
