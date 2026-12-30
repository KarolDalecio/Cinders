import java.awt.*;
import java.awt.geom.*;
import java.util.Random;
import static java.lang.Math.*;

final class CindersWind extends Art {
    private final int width;
    private final double scale;
    private final Particle[] sparks = new Particle[195], ash = new Particle[347];
    private record Particle(double u, double x, double reach, double a, double speed, double r, double hot) {}
    private final Random random = new Random(80);
    private double range(double a, double b) { return mix(a,b,random.nextDouble()); }

    CindersWind(int size) {
        width = size;
        scale = size*.75/UNIT;
        for (int i = 0; i < sparks.length; i++)
            sparks[i] = new Particle(range(0,1),range(-1,1),range(96,602),range(0,TAU),
                2+i%4,range(.55,1.76),range(.48,1));
        for (int i = 0; i < ash.length; i++)
            ash[i] = new Particle(range(0,1),range(0,1),range(9,69),range(0,TAU),
                1+(i%6==0?1:0),range(.6,2.2)*(i%13==0?2.4:1),range(.23,.78));
    }
    private void fleck(int[] dst,double x,double y,double r,double dx,double dy,int color,double power,boolean lit) {
        x *= scale; y *= scale; dx *= scale; dy *= scale; r = max(.72,r*scale);
        double len = dx*dx+dy*dy+.0001;
        int pad = 1+(int)(r*(lit?5:1.4));
        int x0 = max(0,(int)min(x,x+dx)-pad), x1 = min(width-1,(int)max(x,x+dx)+pad);
        int y0 = max(0,(int)min(y,y+dy)-pad), y1 = min(height(width)-1,(int)max(y,y+dy)+pad);
        for (int j = y0; j <= y1; j++) for (int i = x0; i <= x1; i++) {
            double u = i-x, v = j-y, k = clip((u*dx+v*dy)/len);
            u -= k*dx; v -= k*dy;
            double q = (u*u+v*v)/(r*r);
            int p = j*width+i;
            if (lit && q < 25) {
                int h = (int)(power*142/(.9+.61*q));
                dst[p] = add(dst[p],h,h/4,h/23);
            }
            if (q < 1.5) {
                int alpha = (int)(256*clip(power*(1.37-q)));
                dst[p] = lerp(dst[p],color,alpha);
            }
        }
    }
    void particles(int[] dst,double t) {
        double cycle = t/TAU;
        for (Particle s:ash) {
            double u = frac(s.x-cycle), v = frac(s.u+cycle*s.speed);
            double x = u*(UNIT/.75+246)-123+s.reach*sin(t*2+s.a);
            double y = v*1430-90+26*sin(3*t+s.a);
            double k = s.hot*(.62+.33*cos(s.a+4*t));
            boolean hot = s.reach < 18 && y > 435;
            int color = hot ? 0xff7e3c : s.a < 4.7 ? 0xfff5d7 : 0x322c29;
            fleck(dst,x,y,s.r,-s.r*1.08,s.r*.89,color,k,hot);
        }
        for (Particle s:sparks) {
            double age = frac(cycle*s.speed+s.u);
            double x = 1181+s.x*(111+133*age)-age*(183+58*s.hot)
                +14*sin(14*age+s.a)+26*age*sin(8*age+s.a);
            double y = 1086-s.reach*age+13*sin(6*age+s.a);
            double a = smooth(age*14)*smooth((1-age)*2.1)*s.hot*(.83+.29*sin(7*t+s.a));
            double radius = s.r*(1.27-.63*age);
            fleck(dst,x,y,radius,radius*(1.24-1.7*cos(14*age+s.a)),radius*(s.speed*.82),
                age < .27?0xffd580:0xff7829,a,true);
        }
    }
    private void bird(Graphics2D g, double x, double y, double s, double phase) {
        double flap = sin(phase);
        double turn = cos(phase);
        Path2D shape = new Path2D.Double();
        shape.moveTo(x-s, y+.74*flap*s);
        shape.quadTo(x-.49*s, y+(.51*flap-.21)*s,x,y-.086*s);
        shape.quadTo(x+.52*s,y+(.44*flap-.19)*s,x+.86*s,y+(.66*flap+.15*turn)*s);
        shape.quadTo(x+.38*s,y+(.34*flap-.045)*s,x+.07*s,y+.111*s);
        shape.lineTo(x-.11*s,y+.15*s);
        shape.quadTo(x-.37*s,y+(.4*flap+.02)*s,x-s,y+.74*flap*s);
        g.fill(shape);
    }
    private void streamer(Graphics2D g, double x,double y,double len,double width,double t,int j) {
        Path2D path = new Path2D.Double();
        for (int i = 0; i <= 80; i++) {
            double q = i <= 40 ? i/40. : (80-i)/40.;
            double s = t*2-q*5+.36*j;
            double u = x-len*q-3*q*sin(s*2.0);
            double v = y+len*(.42*q*q-.1*q+.15*q*sin(s)+.066*q*sin(2*s+j*.17))+.54*sin(i*2.4+j);
            if (i > 40) v += width*(1.03-q)*(.83+.11*cos(24*q)+.12*sin(52*q+j));
            if (i == 0) path.moveTo(u,v); else path.lineTo(u,v);
        }
        g.setColor(new Color(j%2 == 0 ? 0x311b20 : 0x21171a));
        g.fill(path);
        g.setColor(new Color(0x6a4441)); g.setStroke(new BasicStroke(.68f)); g.draw(path);
    }
    void silhouettes(Graphics2D g,double t) {
        g.setTransform(AffineTransform.getScaleInstance(scale,scale));
        g.translate(337,0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        for (int j = 0; j < 9; j++) {
            double f = frac(.19+t/TAU-j*.019+.017*cos(11*j));
            if (f > .78) continue;
            double x = 657-762*f;
            double y = 282-127*sin(f*4.4)+36*cos(11*j)+45*sin(t+j*1.83);
            double s = (8+3*cos(21*j))*(1-.25*f);
            int a = (int)(217*smooth((590-x)/124)*smooth((x-101)/90));
            if (a == 0) continue;
            g.setColor(new Color(18,17,20,a));
            bird(g,x,y,s,t*(23+j%5)+3.72*j);
        }
        for (int k = 0; k < 6; k++) {
            double len = 81+38*cos(k*2.7)+18*sin(4*k);
            streamer(g,145-4*k,449+5*k,len,k%2 == 0 ? 11 : 5,t-.16*k,k);
        }
        streamer(g,107,499,109,2.2,t+.55,3);
        streamer(g,91,521,67,6.4,t+.43,5);
    }
}
