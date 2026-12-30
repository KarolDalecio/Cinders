import static java.lang.Math.*;

final class Hearth extends Art {
    private final Flow field;
    private final int width;
    private final double step;
    private final int[] flame = new int[1024];
    private final int[] opacity = new int[1024];

    Hearth(int size, Flow field) {
        this.field = field;
        width = size;
        step = UNIT/(.75*size);
        for (int j = 0; j < flame.length; j++) {
            double f = j/1023.;
            flame[j] = palette(f,0x953320,0xd3380a,0xff6013,0xff8f29,0xffb449,0xffdf8c,0xfff4d6,0xfffdf1);
            opacity[j] = (int)(256*smooth(f*2.02));
        }
    }
    static double pulse(double t) {
        return .82+.19*sin(4*t+.7)+.081*cos(7*t-.1)+.085*sin(17*t)+.045*sin(28*t+2)+.012*cos(65*t);
    }
    private static double bell(double x) {
        double q = max(0,1-x*x);
        return q*q;
    }
    void paint(int[] dst,int first,int end,double t,double pulse) {
        double wind = 512*t/TAU, rise = 8*wind;
        double current = 33*sin(t*3)+18*cos(t*7);
        for (int y = max(first,(int)(403/step)); y < end; y++) {
            double v = y*step;
            double h = (1065-v)/217;
            double bend = 843+h*(-46+28*sin(3*t-2*h)+18*sin(8*t-4*h)+12*sin(15*t-7*h));
            double left = 792+h*(-37+27*sin(6*t-5*h));
            double right = 896+h*(-49+19*sin(10*t-4*h));
            double volume = smooth((v-413)/311)*smooth((1081-v)/98);
            double ripple = sin(v*.71+19*t)*9+17*cos(7*t+v*.17);
            for (int x = (int)((485+337)/step), p = y*width+x; x*step < 1100+337; x++,p++) {
                double u = x*step-337;
                int c = dst[p];
                if (v >= 1134) {
                    double grain = field.at(u*1.4+wind*3,v*10+wind);
                    int glint = (int)(pulse*(.51+grain*.46)*bell((u-809-ripple)/123)*smooth((v-1137)/20)*121);
                    dst[p] = add(c,glint,(int)(.46*glint),glint/9);
                    continue;
                }
                if (volume > 0) {
                    double width = 79+56*h;
                    double wide = field.at(u*1.18+wind*2, v*1.43+wind*3);
                    double thin = field.at(u*2.24+wind*4+wide*46, v*2.5+wind*5+wide*41);
                    double X = u-845+h*69+52*wide+sin(t*3-2*h)*39;
                    double vapour = volume*smooth((u-485)/58)*bell(X/width)*smooth(.50+.84*wide+.60*thin);
                    if (vapour > .001) {
                        int smoke = tint(0x5d4843,0xccc9c0,h*.81);
                        c = lerp(c,smoke,(int)(vapour*140));
                    }
                }
                if (v > 744 && v < 1120 && u > 561 && u < 1065) {
                    double n = field.at(2.81*u+current,1.31*v+rise);
                    double w = field.at(5.33*u+41*n+current,2.47*v+rise*2+18*n);
                    double f = field.at(9.29*u+16*w,3.58*v+rise*3+25*w);
                    double q = u+n*(13+16*h)+w*9;
                    double middle = 1.03-abs(q-bend)/65;
                    double sides = max(.57-abs(q-left)/34,.58-abs(q-right)/38);
                    double base = 1.12-abs(u-848)/128-max(0,h)*3.0;
                    double edge = max(max(middle,sides),base);
                    double fuel = edge-.92*h + .56*(pulse-.85) + .37*n+.26*w+.098*f;
                    double root = 1068-abs(u-849)*.20+3*n;
                    double shape = smooth((root-v)/17)*smooth((v-745)/64);
                    double glow = bell((u-bend)/192)*smooth((v-775)/252)*smooth((1120-v)/105);
                    int shine = (int)(glow*max(0,89*pulse+25*n));
                    c = add(c,shine,shine*3/10,shine/20);
                    int idx = (int)(1023*clip(fuel*1.16));
                    if (idx > 0 && shape > 0) {
                        int a = (int)(shape*opacity[idx]);
                        int heat = (int)(shape*min(1,fuel*5)*83);
                        c = lerp(add(c,heat,heat/5,0),flame[idx],a);
                    }
                }
                dst[p] = c;
            }
        }
    }
}
