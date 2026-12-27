import com.google.gson.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import javax.imageio.ImageIO;
import org.joml.*;
import java.lang.Math;

/** Draws the finished pack the way the game client does: transformation, then half a turn, then the model. */
public class Preview {
    static int W = 420, H = 420;
    public static void main(String[] a) throws Exception {
        Rig rig = new Rig(Files.readAllLines(Path.of("rig.txt")));
        ZipFile z = new ZipFile("moonling-java.zip");
        Object[][] shots = {
            {"rest", new Rig.State(0, 90, 0, 0, 0, 0), 35.0}, {"paw+tilt", new Rig.State(2.37, 90, 0, 0, 25, -15), -30.0}, {"side", new Rig.State(0, 90, 0, 0, 0, 0), 90.0},
            {"trot A", new Rig.State(1, 0, 1, 0, 0, 0), 60.0}, {"sitting, side", new Rig.State(0, 90, 0, 0, 0, 0, 1), 90.0}, {"sitting", new Rig.State(0, 90, 0, 0, 0, 0, 1), 35.0}};
        BufferedImage sheet = new BufferedImage(W * 3, H * 2, 1);
        for (int i = 0; i < shots.length; i++) {
            BufferedImage im = draw(rig, z, (Rig.State) shots[i][1], (Double) shots[i][2], (String) shots[i][0]);
            sheet.getGraphics().drawImage(im, W * (i % 3), H * (i / 3), null);
        }
        ImageIO.write(sheet, "png", new File(a[0]));
    }
    static String read(ZipFile z, String p) throws Exception {
        ZipEntry e = z.getEntry(p); if (e == null) throw new IOException("missing " + p);
        return new String(z.getInputStream(e).readAllBytes());
    }
    static BufferedImage draw(Rig rig, ZipFile z, Rig.State st, double cam, String label) throws Exception {
        BufferedImage im = new BufferedImage(W, H, 1); float[] zb = new float[W * H]; Arrays.fill(zb, -1e9f);
        for (int i = 0; i < W * H; i++) im.setRGB(i % W, i / W, 0x243040);
        // camera in front (+z), turned by cam degrees, looking slightly down
        Matrix4f view = new Matrix4f().rotateX((float) Math.toRadians(18)).rotateY((float) -Math.toRadians(cam));
        float lo = 99, hi = -99, front = 0;
        for (var e : rig.pose(st).entrySet()) {
            Rig.Bone b = rig.bones.stream().filter(q -> q.name().equals(e.getKey())).findFirst().get();
            if (!b.solid()) continue;
            JsonObject item = JsonParser.parseString(read(z, "assets/moonling/items/" + b.name() + ".json")).getAsJsonObject();
            String m = item.getAsJsonObject("model").get("model").getAsString().split(":")[1];
            JsonObject model = JsonParser.parseString(read(z, "assets/moonling/models/" + m + ".json")).getAsJsonObject();
            String tx = model.getAsJsonObject("textures").get("coat").getAsString().split(":")[1];
            BufferedImage tex = ImageIO.read(z.getInputStream(z.getEntry("assets/moonling/textures/" + tx + ".png")));
            Matrix4f M = new Matrix4f().translate(e.getValue().pos()).rotate(e.getValue().rot()).scale(Rig.SCALE).rotateY((float) Math.PI).translate(-.5f, -.5f, -.5f);
            for (JsonElement el : model.getAsJsonArray("elements")) {
                float[] f = new Gson().fromJson(el.getAsJsonObject().get("from"), float[].class), t = new Gson().fromJson(el.getAsJsonObject().get("to"), float[].class);
                float x1 = f[0], y1 = f[1], z1 = f[2], x2 = t[0], y2 = t[1], z2 = t[2];
                Map<String, float[][]> Q = Map.of( // top-left, bottom-left, bottom-right, top-right as seen from outside
                    "north", new float[][]{{x2,y2,z1},{x2,y1,z1},{x1,y1,z1},{x1,y2,z1}}, "south", new float[][]{{x1,y2,z2},{x1,y1,z2},{x2,y1,z2},{x2,y2,z2}},
                    "east", new float[][]{{x2,y2,z2},{x2,y1,z2},{x2,y1,z1},{x2,y2,z1}}, "west", new float[][]{{x1,y2,z1},{x1,y1,z1},{x1,y1,z2},{x1,y2,z2}},
                    "up", new float[][]{{x1,y2,z1},{x1,y2,z2},{x2,y2,z2},{x2,y2,z1}}, "down", new float[][]{{x1,y1,z2},{x1,y1,z1},{x2,y1,z1},{x2,y1,z2}});
                for (var q : Q.entrySet()) {
                    float[] uv = new Gson().fromJson(el.getAsJsonObject().getAsJsonObject("faces").getAsJsonObject(q.getKey()).get("uv"), float[].class);
                    Vector3f[] w = new Vector3f[4], v = new Vector3f[4];
                    for (int i = 0; i < 4; i++) { float[] c = q.getValue()[i]; w[i] = M.transformPosition(new Vector3f(c[0] / 16, c[1] / 16, c[2] / 16)); lo = Math.min(lo, w[i].y); hi = Math.max(hi, w[i].y); v[i] = view.transformPosition(new Vector3f(w[i])).sub(0, .3f, 0); }
                    if (b.name().equals("head") && q.getKey().equals("north")) front = w[0].z;
                    Vector3f n = new Vector3f(v[1]).sub(v[0]).cross(new Vector3f(v[3]).sub(v[0])).normalize();
                    if (n.z <= 0) continue;
                    Vector3f wn = new Vector3f(w[1]).sub(w[0]).cross(new Vector3f(w[3]).sub(w[0])).normalize();
                    float sh = .72f + .28f * Math.max(0, wn.y) + .1f * Math.abs(wn.z);
                    int N = 260;
                    for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) {
                        float s = (i + .5f) / N, r = (j + .5f) / N;
                        Vector3f p = new Vector3f(v[0]).add(new Vector3f(v[3]).sub(v[0]).mul(s)).add(new Vector3f(v[1]).sub(v[0]).mul(r));
                        int X = (int) (W / 2 + p.x * 420), Y = (int) (H / 2 - p.y * 420);
                        if (X < 0 || Y < 0 || X >= W || Y >= H || p.z <= zb[Y * W + X]) continue;
                        int c = tex.getRGB((int) ((uv[0] + (uv[2] - uv[0]) * s) * 8), (int) ((uv[1] + (uv[3] - uv[1]) * r) * 8));
                        if ((c >>> 24) < 26) c = 0xffff0000; // a hole in the coat shows up red
                        zb[Y * W + X] = p.z; int o = 0;
                        for (int k = 16; k >= 0; k -= 8) o |= Math.min(255, (int) (((c >> k) & 255) * sh)) << k;
                        im.setRGB(X, Y, o);
                    }
                }
            }
        }
        System.out.printf("%s: lowest %.3f, tallest %.3f, face at z=%.3f%n", label, lo, hi, front);
        im.getGraphics().drawString(label, 10, 20);
        return im;
    }
}
