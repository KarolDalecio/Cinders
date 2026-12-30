import java.awt.GraphicsEnvironment;
import java.nio.file.Path;
import java.util.Locale;

public final class Cinders {
    static final String HELP="""
            CINDERS  ·  REQUIEM  ·  16:9

            java -jar Cinders.jar [--style ascii|pontilhismo|areia]
            java -jar Cinders.jar --out arte.mp4 [--style areia] [--size 1920] [--fps 30] [--time 0]
            A extensão escolhe o formato de saída. PNG e TXT salvam um quadro.
            MP4 e GIF usam FFmpeg e exportam um ciclo inteiro de 12 segundos.
            --size define a largura em pixels. A altura segue a proporção 16:9.
            --time escolhe o início em segundos. TXT aceita apenas ASCII.
            """;
    public static void main(String[] args) {
        try { run(args); }
        catch (Exception ex) {
            if (ex instanceof java.nio.file.FileAlreadyExistsException)
                System.err.println("O arquivo já existe. Escolha outro nome para a exportação.");
            else System.err.println("CINDERS · "+ex.getMessage());
            System.exit(1);
        }
    }
    static void run(String[] args) throws Exception {
        Prints.Style style = Prints.Style.ASCII;
        Path out = null;
        Integer size = null, fps = null;
        double time = 0;
        for (int i = 0; i<args.length; i++) {
            String key = args[i];
            if (key.equals("--help") || key.equals("-h")) { System.out.print(HELP); return; }
            if (i+1 == args.length) throw new IllegalArgumentException("Falta um valor para "+key);
            String value = args[++i];
            switch (key) {
                case "--style" -> style = Prints.Style.valueOf(value.toUpperCase(Locale.ROOT));
                case "--out" -> out = Path.of(value);
                case "--time" -> time = Double.parseDouble(value);
                case "--size" -> size = Integer.parseInt(value);
                case "--fps" -> fps = Integer.parseInt(value);
                default -> throw new IllegalArgumentException("Opção desconhecida. Use --help.");
            }
        }
        if (out == null) {
            if (GraphicsEnvironment.isHeadless()) {
                System.out.print(HELP); return;
            }
            Viewer.open(style);
            return;
        }
        boolean gif = Export.extension(out).equals("gif");
        System.out.println("CINDERS · "+style+" · "+out);
        Export.save(out, style, size == null?(gif?640:1920):size, fps == null?(gif?12:30):fps, time,
            percent -> { if (percent%10 == 0) System.out.println(percent+"%"); });
    }
}
