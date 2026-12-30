import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.locks.LockSupport;
import javax.swing.*;

@SuppressWarnings("serial")
final class Viewer extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final long PERIOD = 1_000_000_000L*Scene.SECONDS;
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("uuuuMMdd-HHmmss-SSS");
    private final Object swap = new Object();
    private BufferedImage screen;
    private volatile Prints.Style style;
    private volatile boolean running = true, paused;
    private volatile double cycle;
    private volatile long reset;
    private JFrame window;
    private Rectangle bounds;
    private boolean help, full, fit;
    private Thread export;
    private String status="";
    private long expires;
    private int percent;

    static void open(Prints.Style initial) {
        SwingUtilities.invokeLater(() -> new Viewer(initial).showWindow());
    }
    Viewer(Prints.Style initial) {
        style = initial;
        setBackground(new Color(Prints.INK));
        setFocusable(true);
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent event) {
                if (SwingUtilities.isRightMouseButton(event)) command(KeyEvent.VK_H);
                if (SwingUtilities.isLeftMouseButton(event)) command(KeyEvent.VK_SPACE);
            }
        });
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent event) {
                if (!event.isControlDown() && !event.isAltDown()) command(event.getKeyCode());
            }
        });
    }

    private void showWindow() {
        Rectangle area = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int units = Math.max(20, Math.min(80, Math.min((area.width-40)/16, (area.height-96)/9)));
        setPreferredSize(new Dimension(16*units, 9*units));
        window = new JFrame();
        window.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        window.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { close(); }
        });
        window.setContentPane(this);
        window.pack();
        window.setLocationRelativeTo(null);
        title();
        window.setVisible(true);
        requestFocusInWindow();
        Thread thread = new Thread(this::play,"cinders-render");
        thread.setDaemon(true);
        thread.start();
    }
    private void title() {
        if (window != null) window.setTitle("CINDERS   ·   REQUIEM   ·   16:9   /   "+style+(paused?"   /   Pausa":"")+"   /   H  Ajuda");
    }

    void command(int key) {
        switch (key) {
            case KeyEvent.VK_1, KeyEvent.VK_NUMPAD1 -> style = Prints.Style.ASCII;
            case KeyEvent.VK_2, KeyEvent.VK_NUMPAD2 -> style = Prints.Style.PONTILHISMO;
            case KeyEvent.VK_3, KeyEvent.VK_NUMPAD3 -> style = Prints.Style.AREIA;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_LEFT -> {
                Prints.Style[] all = Prints.Style.values();
                style = all[(style.ordinal()+(key == KeyEvent.VK_RIGHT?1:2))%3];
            }
            case KeyEvent.VK_SPACE -> paused = !paused;
            case KeyEvent.VK_R -> reset++;
            case KeyEvent.VK_H, KeyEvent.VK_F1 -> help = !help;
            case KeyEvent.VK_F, KeyEvent.VK_F11 -> fullscreen();
            case KeyEvent.VK_V -> fit = !fit;
            case KeyEvent.VK_P -> save("png");
            case KeyEvent.VK_M -> save("mp4");
            case KeyEvent.VK_G -> save("gif");
            case KeyEvent.VK_T -> save("txt");
            case KeyEvent.VK_X -> { if (export != null) export.interrupt(); }
            case KeyEvent.VK_ESCAPE -> {
                if (help) help = false;
                else if (full) fullscreen();
                else close();
            }
            default -> { return; }
        }
        title(); repaint();
    }
    private void fullscreen() {
        if (window == null) return;
        GraphicsConfiguration monitor = window.getGraphicsConfiguration();
        if (!full) bounds = window.getBounds();
        full = !full;
        window.dispose();
        window.setUndecorated(full);
        window.setBounds(full?monitor.getBounds():bounds);
        window.setVisible(true);
        requestFocusInWindow();
    }
    private void close() {
        if (export != null) export.interrupt();
        running = false;
        if (window != null) window.dispose();
    }

    private void save(String ext) {
        if (export != null) return;
        Prints.Style requested = ext.equals("txt")?Prints.Style.ASCII:style;
        double start = cycle*Scene.SECONDS;
        Path target = Path.of("exports","CINDERS-16x9-"+requested+"-"+STAMP.format(LocalDateTime.now())+"."+ext);
        boolean gif = ext.equals("gif");
        status="Exportando "+ext.toUpperCase(Locale.ROOT);
        percent = 0;
        export = new Thread(() -> {
            try {
                Export.save(target, requested, gif?640:1920, gif?12:30, start, p -> SwingUtilities.invokeLater(() -> {
                    percent = p; repaint();
                }));
                done("Salvo em "+target);
            } catch (InterruptedException ex) { done("Exportação cancelada."); }
            catch (Exception ex) {
                if (Thread.currentThread().isInterrupted()) done("Exportação cancelada.");
                else SwingUtilities.invokeLater(() -> {
                    export = null; status="";
                    if (running) JOptionPane.showMessageDialog(this, ex.getMessage(),"CINDERS", JOptionPane.ERROR_MESSAGE);
                });
            }
        },"cinders-export");
        export.start();
    }
    private void done(String message) {
        SwingUtilities.invokeLater(() -> {
            export = null; status = message;
            expires = System.nanoTime()+4_000_000_000L;
            Timer hide = new Timer(4100, e -> repaint());
            hide.setRepeats(false); hide.start(); repaint();
        });
    }

    void play() {
        Scene scene = new Scene(896);
        Prints text = new Prints(1920, scene.width);
        Prints grain = new Prints(1280, scene.width);
        BufferedImage work = null;
        long cursor = 0, previous = System.nanoTime(), seenReset = reset;
        Prints.Style seenStyle = null;
        boolean wasPaused = false;
        while (running) {
            long now = System.nanoTime();
            Prints.Style current = style;
            boolean stopped = paused, rewind = seenReset != reset;
            if (rewind) { seenReset = reset; cursor = 0; }
            else if (!stopped && !wasPaused && seenStyle != null) cursor = (cursor+now-previous)%PERIOD;
            previous = now;
            if (!stopped || !wasPaused || rewind || current != seenStyle) {
                double position = cursor/(double) PERIOD;
                Prints prints = current == Prints.Style.ASCII ? text : grain;
                if (work == null || work.getWidth() != prints.size) work = prints.blank();
                prints.draw(scene.frame(position), current, work);
                synchronized (swap) {
                    BufferedImage old = screen; screen = work; work = old;
                    cycle = position;
                }
                repaint(); seenStyle = current;
            }
            wasPaused = stopped;
            LockSupport.parkNanos(Math.max(1, 33_333_333L-(System.nanoTime()-now)));
        }
    }

    static Rectangle viewport(int w, int h, boolean fit) {
        double a = w / 16.0, b = h / 9.0;
        double unit = fit ? Math.min(a,b) : Math.max(a,b);
        int dw = (int)Math.round(unit*16), dh = (int)Math.round(unit*9);
        return new Rectangle((w-dw)/2,(h-dh)/2,dw,dh);
    }

    @Override protected void paintComponent(Graphics context) {
        super.paintComponent(context);
        Graphics2D g = (Graphics2D) context.create();
        int w = getWidth(), h = getHeight(), s = Math.min(w, h);

        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        boolean loading;
        synchronized (swap) {
            loading = screen == null;
            if (!loading) {
                Rectangle r = viewport(w,h,fit);
                g.drawImage(screen,r.x,r.y,r.width,r.height,null);
            }
        }
        g.translate((w-s)/2, (h-s)/2);
        g.scale(s/720., s/720.);
        if (loading) {
            g.setFont(new Font("Serif", Font.PLAIN, 34));
            g.setColor(new Color(0xffbf76)); g.drawString("C I N D E R S", 255, 367);
        }
        if (help) {
            g.setColor(new Color(6, 6, 14, 233)); g.fillRoundRect(122, 128, 476, 445, 18, 18);
            g.setColor(new Color(0xffac57)); g.setFont(new Font("Serif", Font.BOLD, 24));
            g.drawString("C I N D E R S", 163, 187);
            g.drawLine(164, 209, 553, 209);
            String[] labels = {"1   2   3","Espaço","R","F11","V","P   G   M","T","X","H","Esc"};
            String[] actions = {"ASCII, pontilhismo, areia","Pausar ou continuar","Voltar ao início",
                "Alternar tela cheia","Preencher ou ver a cena inteira","Exportar PNG, GIF ou MP4","Salvar ASCII em texto",
                "Cancelar exportação","Mostrar ou ocultar ajuda","Fechar ajuda, tela cheia ou janela"};
            for (int i = 0; i<labels.length; i++) {
                g.setFont(new Font("SansSerif", Font.BOLD, 15)); g.setColor(new Color(0xffbd73));
                g.drawString(labels[i], 164, 242+i*33);
                g.setFont(new Font("SansSerif", Font.PLAIN, 16)); g.setColor(new Color(0xffefd9));
                g.drawString(actions[i], 285, 242+i*33);
            }
        }
        if (export != null || expires>System.nanoTime()) {
            g.setColor(new Color(6, 6, 14, 232)); g.fillRect(0, 661, 720, 59);
            g.setFont(new Font("SansSerif", Font.PLAIN, 15)); g.setColor(new Color(0xffdeb0));
            g.drawString(status+(export != null?"   "+percent+"%":""), 23, 696);
            if (export != null) { g.setColor(new Color(0xff9d48)); g.fillRect(0, 716, (int)(7.2*percent), 4); }
        }
        g.dispose();
    }
}
