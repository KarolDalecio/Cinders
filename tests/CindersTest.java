import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;

public final class CindersTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        Scene scene = new Scene(896);
        Prints prints = new Prints(1920, scene.width);
        BufferedImage canvas = prints.blank();
        check(canvas.getWidth()==1920 && canvas.getHeight()==1080, "Full HD");
        check(scene.frame(0).getHeight()==504, "Prévia");
        for (Prints.Style style : Prints.Style.values()) {
            prints.draw(scene.frame(0), style, canvas);
            int[] start = Art.pixels(canvas).clone();
            prints.draw(scene.frame(1.0 / 360), style, canvas);
            check(!Arrays.equals(start, Art.pixels(canvas)), "Primeiro quadro repetido em " + style);
            prints.draw(scene.frame(359.0 / 360), style, canvas);
            check(!Arrays.equals(start, Art.pixels(canvas)), "Fim duplicado em " + style);
            prints.draw(scene.frame(1), style, canvas);
            check(Arrays.equals(start, Art.pixels(canvas)), "Ciclo incompleto em " + style);
            if (style == Prints.Style.ASCII) {
                String[] rows = prints.text().split("\n");
                check(rows.length == 135, "Altura do texto");
                for (String line : rows) {
                    check(line.length() == 320, "Largura do texto");
                    check(line.chars().allMatch(c -> Prints.CHARS.indexOf(c) >= 0), "Glifo inesperado");
                }
            }
            System.out.println(style + " OK");
        }
        for (int[] screen : new int[][]{{1920,1080},{1280,720},{1334,1054},{2560,1440},{1920,1200},{2560,1080}}) {
            int w = screen[0], h = screen[1];
            Rectangle fill = Viewer.viewport(w,h,false);
            Rectangle fit = Viewer.viewport(w,h,true);
            check(fill.contains(0,0,w,h), "Bordas no modo preencher");
            check(new Rectangle(0,0,w,h).contains(fit), "Corte no modo ajustar");
            if (w*9==h*16) check(fill.equals(fit), "Alinhamento 16:9");
        }
        System.out.println("Enquadramento OK");
    }
}
