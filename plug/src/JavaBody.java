import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.*;
import java.lang.Math;

/** Her body for Java players: eleven small pieces riding one invisible anchor that follows the fox. */
public class JavaBody {
    private final Rig rig;
    private final ItemDisplay anchor;
    private final Map<String, ItemDisplay> parts = new LinkedHashMap<>();
    private final Fox fox;
    private Location last;
    private double stride = 90, speed, move, body, headYaw, headPitch, sit;
    private final Interaction touch;            // the pieces are not solid, so this is what a Java player hits or pets
    private int age;
    public static int glow = 15;                 // 0 to 15

    public JavaBody(Fox fox, Rig rig) {
        this.fox = fox; this.rig = rig;
        last = fox.getLocation(); body = last.getYaw();
        Location at = flat(last);
        anchor = at.getWorld().spawn(at, ItemDisplay.class, d -> { base(d); d.setShadowRadius(.32f); d.setShadowStrength(.7f); });
        for (Rig.Bone b : rig.bones) {
            if (!b.solid()) continue;
            ItemStack item = new ItemStack(Material.PAPER);
            item.editMeta(m -> m.setItemModel(new NamespacedKey("moonling", b.name())));
            ItemDisplay part = at.getWorld().spawn(at, ItemDisplay.class, d -> {
                base(d); d.setItemStack(item); d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                d.setBrightness(new Display.Brightness(glow, 15));   // her soft glow
            });
            parts.put(b.name(), part);
            anchor.addPassenger(part);
        }
        touch = at.getWorld().spawn(at, Interaction.class, i -> {
            i.setVisibleByDefault(false); i.setPersistent(false); i.setInteractionWidth(.7f); i.setInteractionHeight(.8f); i.setResponsive(true); i.addScoreboardTag("moonling_part");
        });
        anchor.addPassenger(touch);
        pose();
    }
    public boolean is(Entity e) { return e.equals(touch); }
    private static void base(ItemDisplay d) {
        d.setVisibleByDefault(false); d.setPersistent(false); d.setTeleportDuration(2); d.setInterpolationDuration(4); d.addScoreboardTag("moonling_part");
    }
    private static Location flat(Location l) { l = l.clone(); l.setYaw(0); l.setPitch(0); return l; }
    private static double wrap(double d) { return ((d % 360) + 540) % 360 - 180; }

    public void show(Plugin p, Player who) { who.showEntity(p, anchor); parts.values().forEach(d -> who.showEntity(p, d)); who.showEntity(p, touch); }
    public void hide(Plugin p, Player who) { who.hideEntity(p, touch); parts.values().forEach(d -> who.hideEntity(p, d)); who.hideEntity(p, anchor); }
    public void glow(int level) { glow = level; parts.values().forEach(d -> d.setBrightness(new Display.Brightness(level, 15))); }
    public void remove() { touch.remove(); parts.values().forEach(Entity::remove); anchor.remove(); }

    public void tick(Player watching, boolean sitting) {
        sit += ((sitting ? 1 : 0) - sit) * .2;
        if (sit < .01) sit = 0;
        age++;
        Location now = fox.getLocation();
        double dx = now.getX() - last.getX(), dz = now.getZ() - last.getZ(), dist = Math.hypot(dx, dz);
        speed += (dist - speed) * .4;
        boolean walking = speed > .03;           // a nudge or a bump is not a step
        move += ((walking ? Math.min(1, dist * 8) : 0) - move) * .35;
        if (move < .02) move = 0;
        stride = move == 0 ? 90 : stride + Math.min(dist * 170, 36);
        double want = walking ? Math.toDegrees(Math.atan2(-dx, dz)) : body, hy = 0, hp = 0;
        if (!walking && watching != null) {
            Location e = watching.getEyeLocation();
            double x = e.getX() - now.getX(), y = e.getY() - now.getY() - .45, z = e.getZ() - now.getZ();
            double look = Math.toDegrees(Math.atan2(-x, z));
            if (Math.abs(wrap(look - body)) > 50) want = look;     // turn round if you walk behind her
            hy = Math.clamp(wrap(look - body), -55, 55);
            hp = Math.clamp(-Math.toDegrees(Math.atan2(y, Math.hypot(x, z))), -40, 30);
        }
        body = wrap(body + wrap(want - body) * .3);
        headYaw += (hy - headYaw) * .3; headPitch += (hp - headPitch) * .3;
        if (!now.toVector().equals(last.toVector())) anchor.teleport(flat(now));
        last = now;
        if (move > 0 || age % 2 == 0) pose();
    }
    private void pose() {
        var p = rig.pose(new Rig.State(age / 20.0, stride, move, body, headYaw, headPitch, sit));
        for (var e : parts.entrySet()) {
            Rig.Pose q = p.get(e.getKey());
            ItemDisplay d = e.getValue();
            Transformation to = new Transformation(q.pos(), q.rot(), new Vector3f(Rig.SCALE), new Quaternionf());
            if (to.equals(d.getTransformation())) continue;   // still pieces are left alone
            d.setInterpolationDuration(move > 0 ? 2 : 4);
            d.setInterpolationDelay(0);
            d.setTransformation(to);
        }
    }
}
