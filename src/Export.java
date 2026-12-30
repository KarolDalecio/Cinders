import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.IntConsumer;
import javax.imageio.ImageIO;

final class Export {
    static String extension(Path file) {
        String s = file.getFileName().toString();
        return s.substring(s.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
    }
    static void save(Path file, Prints.Style style, int size, int fps, double seconds, IntConsumer update) throws IOException, InterruptedException {
        Path target = file.toAbsolutePath().normalize();
        String ext = extension(target);
        if (!Set.of("gif","mp4","png","txt").contains(ext))
            throw new IllegalArgumentException("Use uma das extensões .png, .gif, .mp4 ou .txt");
        if (ext.equals("txt") && style != Prints.Style.ASCII)
            throw new IllegalArgumentException("TXT requer o estilo ASCII.");
        if (size<320 || size>3840 || size%32 != 0) throw new IllegalArgumentException("Use uma largura múltipla de 32 entre 320 e 3840.");
        if (fps<1 || fps>60) throw new IllegalArgumentException("Use de 1 a 60 fps.");
        if (!Double.isFinite(seconds)) throw new IllegalArgumentException("Tempo inválido.");
        if (Files.exists(target)) throw new FileAlreadyExistsException(target.toString());
        Files.createDirectories(target.getParent());
        int source = ext.equals("gif")?1152:Math.max(1152, Math.min(1728, size));
        int working = ext.equals("gif")?Math.max(1920, size):size;
        Scene scene = new Scene(source);
        Prints prints = new Prints(working, source);
        BufferedImage output = prints.blank();
        Path part = Files.createTempFile(target.getParent(),".cinders-","."+ext);
        try {
            double start = seconds/Scene.SECONDS;
            if (ext.equals("png") || ext.equals("txt")) {
                prints.draw(scene.frame(start), style, output);
                if (ext.equals("txt")) Files.writeString(part, prints.text());
                else if (!ImageIO.write(output,"png", part.toFile())) throw new IOException("Falha ao escrever PNG.");
            } else {
                encode(part, ext, style, scene, prints, output, size, fps, start, update);
            }
            if (Files.size(part) == 0) throw new IOException("Arquivo vazio.");
            Files.move(part, target);
            update.accept(100);
        } finally {
            Files.deleteIfExists(part);
        }
    }
    private static void encode(Path part, String ext, Prints.Style style, Scene scene, Prints prints,
                               BufferedImage output, int size, int fps, double start, IntConsumer update) throws IOException, InterruptedException {
        int working = output.getWidth();
        String ffmpeg = System.getenv().getOrDefault("FFMPEG","ffmpeg");
        List<String> cmd = new ArrayList<>(List.of(ffmpeg,"-nostdin","-hide_banner","-loglevel","error","-y",
            "-f","rawvideo","-pixel_format","bgr0","-video_size", working+"x"+output.getHeight(),
            "-framerate", Integer.toString(fps),"-i","pipe:0","-an"));
        if (ext.equals("gif")) {
            boolean compact = (long) size*Art.height(size)*fps*Scene.SECONDS <= 65000000L;
            String mode = compact?"palettegen=max_colors=96[p];[b][p]paletteuse=diff_mode=rectangle":"palettegen=stats_mode=single:max_colors=128[p];[b][p]paletteuse=new=1";
            String filter="scale="+size+":"+Art.height(size)+":flags=lanczos,split[a][b];[a]"+mode+":dither=bayer:bayer_scale=4";
            cmd.addAll(List.of("-filter_complex_threads","2","-filter_complex", filter,"-loop","0"));
        } else {
            cmd.addAll(List.of("-vf","scale=out_color_matrix=bt709:out_range=tv,format=yuv420p",
                "-colorspace","bt709","-color_primaries","bt709","-color_trc","bt709",
                "-c:v","libx264","-crf",style == Prints.Style.ASCII ? "10" : style == Prints.Style.AREIA ? "12" : "14","-preset","fast",
                "-x264-params","keyint="+(fps*Scene.SECONDS)+":scenecut=0:ipratio=1.0:aq-mode=3:aq-strength=0.7:mbtree=0",
                "-threads","4","-movflags","+faststart"));
        }
        cmd.add(part.toString());
        Process proc;
        try {
            proc = new ProcessBuilder(cmd).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        } catch (IOException e) {
            throw new IOException("Não consegui iniciar o FFmpeg. Confira o PATH ou a variável FFMPEG.", e);
        }
        int frames = Scene.SECONDS*fps;
        byte[] bytes = new byte[working*output.getHeight()*4];
        IntBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer();
        int previous = -1;
        try {
            try (OutputStream pipe = proc.getOutputStream()) {
                for (int frame = 0; frame<frames; frame++) {
                    if (Thread.interrupted()) throw new InterruptedException();
                    prints.draw(scene.frame(start+frame/(double) frames), style, output);
                    buffer.clear().put(Art.pixels(output));
                    pipe.write(bytes);
                    int percent = frame*100/frames;
                    if (percent != previous) { update.accept(percent); previous = percent; }
                }
            }
            if (proc.waitFor() != 0) throw new IOException("O FFmpeg falhou. Confira os encoders e a pasta de destino.");
        } finally {
            if (proc.isAlive()) proc.destroyForcibly();
        }
    }
}
