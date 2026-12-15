import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

// Draws the icon as PNG files: the head of Fiore the Boar, read from the master, on black with no transparency.
// A home screen takes no SVG icon. Run by derive.py:
//     Png.java [--check] fiore.svg (file pixels x y side)...
// Each file shows the square of the master that starts at x,y and is side units wide.
// A file named .ico or .icns, the icon of the desktop app's installer for Windows or macOS, holds one PNG for each of the
// sizes its pixels list, as 16,32,48,256.
// With --check nothing is written, and a file whose pixels differ from what would be written is named.
// Pixels are compared, not bytes: the bytes of a PNG depend on the compression library of the machine.
// Draws the shapes and attributes the master uses and fails on any other, so a new one is not drawn wrong.
public class Png {
    static double[] numbers(String s) {
        return Arrays.stream(s.trim().split("[\\s,]+")).filter(t -> !t.isEmpty()).mapToDouble(Double::parseDouble).toArray();
    }

    static Path2D path(String d, boolean polygon) {
        Path2D p = new Path2D.Double();
        if (polygon) {
            double[] c = numbers(d);
            p.moveTo(c[0], c[1]);
            for (int i = 2; i < c.length; i += 2) p.lineTo(c[i], c[i + 1]);
            p.closePath();
            return p;
        }
        Matcher m = Pattern.compile("(.)([^A-Za-z]*)").matcher(d);
        while (m.find()) {
            double[] c = numbers(m.group(2));
            String command = m.group(1) + c.length;
            switch (command) {
                case "M2" -> p.moveTo(c[0], c[1]);
                case "L2" -> p.lineTo(c[0], c[1]);
                case "Q4" -> p.quadTo(c[0], c[1], c[2], c[3]);
                case "Z0" -> p.closePath();
                default -> throw new IllegalArgumentException("path command " + m.group(0));
            }
        }
        return p;
    }

    static double number(Element e, String name) { return Double.parseDouble(e.getAttribute(name)); }

    static Shape shape(Element e) {
        switch (e.getTagName()) {
            case "polygon": return path(e.getAttribute("points"), true);
            case "path": return path(e.getAttribute("d"), false);
            case "circle": case "ellipse":
                boolean circle = e.getTagName().equals("circle");
                double rx = number(e, circle ? "r" : "rx"), ry = number(e, circle ? "r" : "ry");
                return new Ellipse2D.Double(number(e, "cx") - rx, number(e, "cy") - ry, 2 * rx, 2 * ry);
            default: throw new IllegalArgumentException("shape " + e.getTagName());
        }
    }

    static final Set<String> ATTRIBUTES = Set.of("points", "d", "cx", "cy", "r", "rx", "ry", "fill", "stroke", "stroke-width", "stroke-linecap");

    static void draw(Graphics2D g, Element e) {
        for (int i = 0; i < e.getAttributes().getLength(); i++) {
            String name = e.getAttributes().item(i).getNodeName();
            if (!ATTRIBUTES.contains(name)) throw new IllegalArgumentException("attribute " + name);
        }
        Shape s = shape(e);
        if (!e.getAttribute("fill").equals("none")) {
            g.setColor(Color.decode(e.getAttribute("fill")));
            g.fill(s);
        }
        if (e.hasAttribute("stroke")) {
            int cap = switch (e.getAttribute("stroke-linecap")) {
                case "" -> BasicStroke.CAP_BUTT;
                case "round" -> BasicStroke.CAP_ROUND;
                default -> throw new IllegalArgumentException("stroke-linecap " + e.getAttribute("stroke-linecap"));
            };
            // SVG joins strokes with a mitre, limit 4, unless told otherwise.
            g.setStroke(new BasicStroke((float) number(e, "stroke-width"), cap, BasicStroke.JOIN_MITER, 4f));
            g.setColor(Color.decode(e.getAttribute("stroke")));
            g.draw(s);
        }
    }

    // The chunk of an ICNS that holds a PNG of each size.
    static final Map<Integer, String> ICNS = Map.of(128, "ic07", 256, "ic08", 512, "ic09", 1024, "ic10");

    // The bytes of a file from the PNG of each of its sizes: the PNG itself, or the directory of an ICO or the chunks of an ICNS around them.
    static byte[] pack(String kind, int[] sizes, List<byte[]> pngs) {
        int n = sizes.length, length = pngs.stream().mapToInt(p -> p.length).sum();
        switch (kind) {
            case "png": return pngs.get(0);
            case "ico": {
                ByteBuffer b = ByteBuffer.allocate(6 + 16 * n + length).order(ByteOrder.LITTLE_ENDIAN);
                b.putShort((short) 0).putShort((short) 1).putShort((short) n);
                int at = b.capacity() - length;
                for (int i = 0; i < n; i++) {
                    // The width and the height, where a byte of 0 says 256, no palette, one plane, 32 bits a pixel, and where the PNG is.
                    b.put((byte) sizes[i]).put((byte) sizes[i]).putShort((short) 0).putShort((short) 1).putShort((short) 32);
                    b.putInt(pngs.get(i).length).putInt(at);
                    at += pngs.get(i).length;
                }
                pngs.forEach(b::put);
                return b.array();
            }
            case "icns": {
                ByteBuffer b = ByteBuffer.allocate(8 + 8 * n + length);
                b.put("icns".getBytes(StandardCharsets.US_ASCII)).putInt(b.capacity());
                for (int i = 0; i < n; i++) {
                    if (!ICNS.containsKey(sizes[i])) throw new IllegalArgumentException("an .icns of " + sizes[i] + " pixels");
                    b.put(ICNS.get(sizes[i]).getBytes(StandardCharsets.US_ASCII)).putInt(8 + pngs.get(i).length).put(pngs.get(i));
                }
                return b.array();
            }
            default: throw new IllegalArgumentException("file ." + kind);
        }
    }

    // The PNGs a written file holds, in its order.
    static List<byte[]> unpack(String kind, byte[] file) {
        List<byte[]> pngs = new ArrayList<>();
        ByteBuffer b = ByteBuffer.wrap(file);
        switch (kind) {
            case "ico":
                b.order(ByteOrder.LITTLE_ENDIAN);
                for (int entry = 6; entry < 6 + 16 * b.getShort(4); entry += 16) {
                    pngs.add(Arrays.copyOfRange(file, b.getInt(entry + 12), b.getInt(entry + 12) + b.getInt(entry + 8)));
                }
                return pngs;
            case "icns":
                for (int at = 8; at < file.length; at += b.getInt(at + 4)) pngs.add(Arrays.copyOfRange(file, at + 8, at + b.getInt(at + 4)));
                return pngs;
            default: return List.of(file);
        }
    }

    // Whether the written file is what pack() gives for PNGs with the pixels of these images.
    static boolean same(File file, String kind, int[] sizes, List<BufferedImage> images) throws IOException {
        if (!file.exists()) return false;
        byte[] bytes = Files.readAllBytes(file.toPath());
        try {
            List<byte[]> pngs = unpack(kind, bytes);
            if (pngs.size() != sizes.length || !Arrays.equals(bytes, pack(kind, sizes, pngs))) return false;
            for (int i = 0; i < sizes.length; i++) {
                BufferedImage image = images.get(i), written = ImageIO.read(new ByteArrayInputStream(pngs.get(i)));
                int pixels = sizes[i];
                if (written == null || written.getWidth() != pixels || written.getHeight() != pixels
                        || written.getColorModel().hasAlpha() != image.getColorModel().hasAlpha()
                        || !Arrays.equals(written.getRGB(0, 0, pixels, pixels, null, 0, pixels), image.getRGB(0, 0, pixels, pixels, null, 0, pixels))) {
                    return false;
                }
            }
            return true;
        } catch (RuntimeException e) { // a file that is no ICO or ICNS
            return false;
        }
    }

    public static void main(String[] a) throws Exception {
        boolean check = a[0].equals("--check");
        int first = check ? 1 : 0;
        NodeList groups = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new File(a[first])).getElementsByTagName("g");
        Element head = null;
        for (int i = 0; i < groups.getLength(); i++) {
            if (((Element) groups.item(i)).getAttribute("id").equals("fiore-head")) head = (Element) groups.item(i);
        }
        boolean stale = false;
        for (int i = first + 1; i < a.length; i += 5) {
            File file = new File(a[i]);
            String kind = a[i].substring(a[i].lastIndexOf('.') + 1);
            int[] sizes = Arrays.stream(a[i + 1].split(",")).mapToInt(Integer::parseInt).toArray();
            List<BufferedImage> images = new ArrayList<>();
            List<byte[]> pngs = new ArrayList<>();
            for (int pixels : sizes) {
                double scale = pixels / Double.parseDouble(a[i + 4]);
                // Black, and no transparency. In an ICO or an ICNS the PNG has an alpha channel all the same: Windows takes no other PNG in an ICO.
                BufferedImage image = new BufferedImage(pixels, pixels, kind.equals("png") ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = image.createGraphics();
                g.setColor(Color.BLACK);
                g.fillRect(0, 0, pixels, pixels);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g.scale(scale, scale);
                g.translate(-Double.parseDouble(a[i + 2]), -Double.parseDouble(a[i + 3]));
                for (Node n = head.getFirstChild(); n != null; n = n.getNextSibling()) {
                    if (n instanceof Element e) draw(g, e);
                }
                images.add(image);
                ByteArrayOutputStream png = new ByteArrayOutputStream();
                ImageIO.write(image, "png", png);
                pngs.add(png.toByteArray());
            }
            if (!check) {
                Files.write(file.toPath(), pack(kind, sizes, pngs));
            } else if (!same(file, kind, sizes, images)) {
                System.err.println(file + " differs from what scripts/brand/derive.py writes");
                stale = true;
            }
        }
        if (stale) System.exit(1);
    }
}
