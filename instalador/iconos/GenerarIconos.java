import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Genera el ícono genérico de la app en los formatos que necesita jpackage:
 * icono.png (Linux), icono.ico (Windows) e icono.icns (macOS).
 *
 * <p>Uso, desde esta carpeta: {@code java -Djava.awt.headless=true GenerarIconos.java}
 * Para usar un ícono propio, reemplazá los tres archivos (mismos nombres).
 */
public class GenerarIconos {

    private static final Color VERDE_CLARO = new Color(0x2E, 0xA8, 0x69);
    private static final Color VERDE_OSCURO = new Color(0x17, 0x6B, 0x42);

    public static void main(String[] args) throws IOException {
        Path carpeta = Path.of(args.length > 0 ? args[0] : ".");

        ImageIO.write(dibujar(512), "png", carpeta.resolve("icono.png").toFile());

        List<Integer> tamanosIco = List.of(16, 24, 32, 48, 64, 128, 256);
        List<byte[]> pngsIco = new ArrayList<>();
        for (int tamano : tamanosIco) {
            pngsIco.add(png(dibujar(tamano)));
        }
        Files.write(carpeta.resolve("icono.ico"), ico(tamanosIco, pngsIco));

        Files.write(carpeta.resolve("icono.icns"), icns(List.of(
                new Object[]{"ic07", png(dibujar(128))},
                new Object[]{"ic08", png(dibujar(256))},
                new Object[]{"ic09", png(dibujar(512))},
                new Object[]{"ic10", png(dibujar(1024))})));

        System.out.println("Íconos generados en " + carpeta.toAbsolutePath().normalize());
    }

    /** Cuadrado redondeado verde con una cruz blanca y una línea de pulso. */
    static BufferedImage dibujar(int tamano) {
        BufferedImage imagen = new BufferedImage(tamano, tamano, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = imagen.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        double margen = tamano * 0.06;
        double lado = tamano - 2 * margen;
        g.setPaint(new GradientPaint(0, 0, VERDE_CLARO, 0, tamano, VERDE_OSCURO));
        g.fill(new RoundRectangle2D.Double(margen, margen, lado, lado, lado * 0.42, lado * 0.42));

        g.setColor(Color.WHITE);
        double brazo = lado * 0.20;
        double largo = lado * 0.52;
        double centro = tamano / 2.0;
        double cruzY = centro - lado * 0.10;
        double radio = brazo * 0.35;
        g.fill(new RoundRectangle2D.Double(centro - brazo / 2, cruzY - largo / 2, brazo, largo, radio, radio));
        g.fill(new RoundRectangle2D.Double(centro - largo / 2, cruzY - brazo / 2, largo, brazo, radio, radio));

        if (tamano >= 48) {
            float grosor = (float) Math.max(1.5, lado * 0.035);
            g.setStroke(new BasicStroke(grosor, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double y = margen + lado * 0.84;
            double x0 = margen + lado * 0.16;
            double x1 = margen + lado * 0.84;
            double ancho = x1 - x0;
            int[] xs = {
                    (int) x0, (int) (x0 + ancho * 0.30), (int) (x0 + ancho * 0.40), (int) (x0 + ancho * 0.50),
                    (int) (x0 + ancho * 0.60), (int) (x0 + ancho * 0.70), (int) x1};
            int[] ys = {
                    (int) y, (int) y, (int) (y - lado * 0.065), (int) (y + lado * 0.05),
                    (int) (y - lado * 0.03), (int) y, (int) y};
            g.drawPolyline(xs, ys, xs.length);
        }
        g.dispose();
        return imagen;
    }

    private static byte[] png(BufferedImage imagen) throws IOException {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        ImageIO.write(imagen, "png", salida);
        return salida.toByteArray();
    }

    /** ICO con imágenes PNG adentro (válido desde Windows Vista). */
    private static byte[] ico(List<Integer> tamanos, List<byte[]> pngs) {
        int cabecera = 6 + 16 * pngs.size();
        int total = cabecera + pngs.stream().mapToInt(p -> p.length).sum();
        ByteBuffer buffer = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
        buffer.putShort((short) 0).putShort((short) 1).putShort((short) pngs.size());
        int desplazamiento = cabecera;
        for (int i = 0; i < pngs.size(); i++) {
            int tamano = tamanos.get(i);
            buffer.put((byte) (tamano >= 256 ? 0 : tamano)).put((byte) (tamano >= 256 ? 0 : tamano));
            buffer.put((byte) 0).put((byte) 0).putShort((short) 1).putShort((short) 32);
            buffer.putInt(pngs.get(i).length).putInt(desplazamiento);
            desplazamiento += pngs.get(i).length;
        }
        pngs.forEach(buffer::put);
        return buffer.array();
    }

    /** ICNS de macOS con entradas PNG. */
    private static byte[] icns(List<Object[]> entradas) throws IOException {
        ByteArrayOutputStream cuerpo = new ByteArrayOutputStream();
        DataOutputStream datos = new DataOutputStream(cuerpo);
        for (Object[] entrada : entradas) {
            byte[] png = (byte[]) entrada[1];
            datos.writeBytes((String) entrada[0]);
            datos.writeInt(8 + png.length);
            datos.write(png);
        }
        ByteArrayOutputStream archivo = new ByteArrayOutputStream();
        DataOutputStream salida = new DataOutputStream(archivo);
        salida.writeBytes("icns");
        salida.writeInt(8 + cuerpo.size());
        salida.write(cuerpo.toByteArray());
        return archivo.toByteArray();
    }
}
