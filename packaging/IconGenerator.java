import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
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
import javax.imageio.ImageIO;

/**
 * Draws the app icon and writes every format it is needed in. Not part of the build: the outputs
 * are committed, so only run this after changing the drawing, from the project root:
 * {@code java packaging/IconGenerator.java}
 */
public final class IconGenerator {

    private static final int[] SIZES = {16, 24, 32, 48, 64, 128, 256};
    private static final int LARGE_DETAIL = 48; // from this size up, draw the grid and thinner walls

    private static final Color TILE_TOP = new Color(0x2f6fed);
    private static final Color TILE_BOTTOM = new Color(0x1d4fc0);
    private static final Color INK = new Color(0x1f2a44);
    private static final Color GRID = new Color(0xd5e0f7);
    private static final Color PENCIL = new Color(0xff8a3d);
    private static final Color WOOD = new Color(0xffe2c2);

    public static void main(String[] args) throws IOException {
        Path resources = Files.createDirectories(Path.of("src/main/resources/icon"));
        for (int size : SIZES) {
            Files.write(resources.resolve("icon-" + size + ".png"), png(draw(size, 1)));
        }
        Path packaging = Path.of("packaging");
        Files.write(packaging.resolve("LevelSketcher.ico"), ico());
        Files.write(packaging.resolve("LevelSketcher.icns"), icns());
        Files.write(packaging.resolve("LevelSketcher.png"), png(draw(512, 1)));
    }

    // ----- drawing (on a 256-unit canvas) -----

    /** {@code fill} is how much of the canvas the tile takes; macOS icons leave a wider margin. */
    private static BufferedImage draw(int size, double fill) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.scale(size / 256.0, size / 256.0);
        g.translate(128 * (1 - fill), 128 * (1 - fill));
        g.scale(fill, fill);
        boolean detailed = size >= LARGE_DETAIL;

        g.setPaint(new GradientPaint(0, 8, TILE_TOP, 0, 248, TILE_BOTTOM));
        g.fill(new RoundRectangle2D.Double(8, 8, 240, 240, 56, 56));

        g.setColor(Color.WHITE); // the sheet
        g.fill(new RoundRectangle2D.Double(44, 52, 160, 160, 20, 20));
        if (detailed) {
            g.setColor(GRID);
            g.setStroke(new BasicStroke(3));
            for (int i = 1; i < 4; i++) {
                g.draw(new Line2D.Double(44 + i * 40, 54, 44 + i * 40, 210));
                g.draw(new Line2D.Double(46, 52 + i * 40, 202, 52 + i * 40));
            }
        }

        Path2D room = new Path2D.Double(); // the walls drawn so far, ending at the pencil tip
        room.moveTo(122, 176);
        room.lineTo(72, 176);
        room.lineTo(72, 84);
        room.lineTo(136, 84);
        g.setColor(INK);
        g.setStroke(new BasicStroke(detailed ? 14 : 20, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(room);

        drawPencil(g, 122, 176, 128, 36);
        g.dispose();
        return img;
    }

    private static void drawPencil(Graphics2D g, double tipX, double tipY, double length, double w) {
        g.translate(tipX, tipY);
        g.rotate(Math.toRadians(45)); // the body rises to the right of the tip
        g.setColor(WOOD);
        g.fill(triangle(w / 2, w * 1.05));
        g.setColor(INK);
        g.fill(triangle(w * 0.2, w * 0.42));
        g.setColor(PENCIL);
        g.fill(new Rectangle2D.Double(-w / 2, -length, w, length - w * 1.05));
        g.setColor(INK);
        g.fill(new RoundRectangle2D.Double(-w / 2, -length - w * 0.45, w, w * 0.6, w * 0.3, w * 0.3));
    }

    /** A triangle with its point at the origin, opening upwards. */
    private static Path2D triangle(double halfWidth, double height) {
        Path2D p = new Path2D.Double();
        p.moveTo(0, 0);
        p.lineTo(-halfWidth, -height);
        p.lineTo(halfWidth, -height);
        p.closePath();
        return p;
    }

    // ----- file formats -----

    private static byte[] png(BufferedImage img) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    /** Windows: 256px is stored as PNG, smaller sizes as the classic 32-bit bitmaps. */
    private static byte[] ico() throws IOException {
        List<byte[]> images = new ArrayList<>();
        for (int size : SIZES) {
            BufferedImage img = draw(size, 1);
            images.add(size >= 256 ? png(img) : bitmap(img));
        }
        int offset = 6 + 16 * SIZES.length;
        int total = offset + images.stream().mapToInt(b -> b.length).sum();
        ByteBuffer out = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
        out.putShort((short) 0).putShort((short) 1).putShort((short) SIZES.length);
        for (int i = 0; i < SIZES.length; i++) {
            byte side = (byte) SIZES[i]; // 256 wraps to 0, which is how the format spells it
            out.put(side).put(side).put((byte) 0).put((byte) 0);
            out.putShort((short) 1).putShort((short) 32);
            out.putInt(images.get(i).length).putInt(offset);
            offset += images.get(i).length;
        }
        images.forEach(out::put);
        return out.array();
    }

    /** A header, bottom-up BGRA rows, then an empty 1-bit mask (alpha does the masking). */
    private static byte[] bitmap(BufferedImage img) {
        int size = img.getWidth();
        int maskBytes = (size + 31) / 32 * 4 * size;
        ByteBuffer out = ByteBuffer.allocate(40 + size * size * 4 + maskBytes).order(ByteOrder.LITTLE_ENDIAN);
        out.putInt(40).putInt(size).putInt(size * 2); // the height counts the mask too
        out.putShort((short) 1).putShort((short) 32).putInt(0).putInt(size * size * 4 + maskBytes);
        out.position(40);
        for (int y = size - 1; y >= 0; y--) {
            for (int x = 0; x < size; x++) {
                out.putInt(img.getRGB(x, y)); // ARGB written little-endian is BGRA
            }
        }
        return out.array();
    }

    /** macOS: a container of PNGs, each tagged with the size it stands for. */
    private static byte[] icns() throws IOException {
        String[] types = {"ic11", "ic12", "ic07", "ic08", "ic09", "ic10"};
        int[] sizes = {32, 64, 128, 256, 512, 1024};
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        DataOutputStream data = new DataOutputStream(body);
        for (int i = 0; i < types.length; i++) {
            byte[] png = png(draw(sizes[i], 0.86));
            data.writeBytes(types[i]);
            data.writeInt(png.length + 8);
            data.write(png);
        }
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(file);
        out.writeBytes("icns");
        out.writeInt(body.size() + 8);
        out.write(body.toByteArray());
        return file.toByteArray();
    }
}
