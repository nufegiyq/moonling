import java.util.*;
import org.joml.*;
import java.lang.Math;

/** The Moonling's skeleton: works out where each piece goes, copying the Bedrock animations. Facing +z at yaw 0. */
public class Rig {
    public static final float SCALE = .55f;
    public record Bone(String name, String parent, Vector3f pivot, Vector3f rot, boolean solid) {}
    public record Pose(Vector3f pos, Quaternionf rot) {}
    public final List<Bone> bones = new ArrayList<>();

    /** t: seconds; stride: leg angle in degrees; move: 0 still to 1 trotting; yaws and pitch in degrees. */
    public record State(double t, double stride, double move, double bodyYaw, double headYaw, double headPitch, double sit) {
        public State(double t, double stride, double move, double bodyYaw, double headYaw, double headPitch) { this(t, stride, move, bodyYaw, headYaw, headPitch, 0); }
    }

    public Rig(List<String> lines) {
        for (String l : lines) {
            String[] a = l.trim().split(" ");
            if (a.length < 9) continue;
            float[] f = new float[7];
            for (int i = 0; i < 7; i++) f[i] = Float.parseFloat(a[i + 2]);
            bones.add(new Bone(a[0], a[1], new Vector3f(f[0], f[1], -f[2]), new Vector3f(f[3], f[4], f[5]), f[6] > 0));
        }
    }
    private static double sin(double deg) { return Math.sin(Math.toRadians(deg)); }

    public Map<String, Pose> pose(State s) {
        double t = s.t, still = 1 - s.move, swing = 54 * s.move;
        double k = Math.clamp((sin(t * 38) - .45) / .5, 0, 1);
        k = k * k * (3 - 2 * k) * still;          // eases in and out, so the paw never jerks
        double tilt = 13 * k, paw = -38 * k;
        Map<String, Pose> out = new LinkedHashMap<>();
        Map<String, Bone> by = new HashMap<>();
        for (Bone b : bones) {
            by.put(b.name, b);
            Vector3f r = new Vector3f(b.rot), move = new Vector3f();
            switch (b.name) {
                case "root" -> { r.y -= (float) s.bodyYaw; move.y = (float) (Math.abs(sin(s.stride)) * 1.5 * s.move); }
                case "body" -> move.y = (float) (sin(t * 110) * .12);
                case "head" -> r.add((float) s.headPitch, (float) -s.headYaw, (float) tilt);
                case "ear_l" -> r.z += (float) (sin(t * 47) > .96 ? sin(t * 1400) * 9 : 0);
                case "ear_r" -> r.z += (float) (sin(t * 61 + 50) > .96 ? sin(t * 1400) * 9 : 0);
                case "tail1" -> r.add((float) (sin(t * 70) * 4), (float) (sin(t * 95) * 14), 0);
                case "tail2" -> r.add((float) (sin(t * 70 - 40) * 5), (float) (sin(t * 95 - 45) * 12), 0);
                case "tail3" -> r.y += (float) (sin(t * 95 - 90) * 10);
                case "leg_fl", "leg_br" -> r.x += (float) (sin(s.stride + 90) * swing);
                case "leg_fr" -> r.x += (float) (-sin(s.stride + 90) * swing + paw);
                case "leg_bl" -> r.x -= (float) (sin(s.stride + 90) * swing);
                default -> { }
            }
            switch (b.name) {                       // sitting: haunches down, chest up, head level
                case "body" -> { r.x -= (float) (28 * s.sit); move.y -= (float) (2.6 * s.sit); }
                case "head" -> r.x += (float) (26 * s.sit);
                case "leg_bl", "leg_br" -> { r.x -= (float) (78 * s.sit); move.y -= (float) (4.2 * s.sit); }
                case "tail1" -> r.x += (float) (10 * s.sit);
                default -> { }
            }
            Quaternionf q = new Quaternionf().rotationZYX((float) Math.toRadians(r.z), (float) Math.toRadians(r.y), (float) Math.toRadians(r.x));
            Pose p = out.get(b.parent);
            if (p == null) out.put(b.name, new Pose(new Vector3f(b.pivot).add(move).mul(SCALE / 16), q));
            else {
                Vector3f off = new Vector3f(b.pivot).sub(by.get(b.parent).pivot).add(move).mul(SCALE / 16);
                out.put(b.name, new Pose(p.rot.transform(off).add(p.pos), new Quaternionf(p.rot).mul(q)));
            }
        }
        return out;
    }
}
