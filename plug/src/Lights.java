import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Light;
import org.bukkit.entity.Player;

/**
 * Light that only players' screens know about: nothing is ever placed in the world.
 * Lumi and each Moonstone are separate sources. Where they overlap the brightest wins, and a block only goes dark when the last one leaves.
 */
public class Lights {
    private record Source(Block block, int level) {}
    private final Map<Object, Source> sources = new HashMap<>();
    private final Map<Block, Integer> shown = new HashMap<>();
    private int age;

    public void set(Object who, Block at, int level) { sources.put(who, new Source(at, level)); }
    public void drop(Object who) { sources.remove(who); }
    public void keepOnly(Set<Object> who) { sources.keySet().retainAll(who); }

    public void flush() {
        Map<Block, Integer> want = new HashMap<>();
        for (Source s : sources.values()) if (s.block.getType().isAir()) want.merge(s.block, s.level, Math::max);
        boolean again = ++age % 20 == 0;                       // for anyone who has just come into view
        want.forEach((b, level) -> { if (again || !level.equals(shown.get(b))) send(b, level); });
        for (Block b : shown.keySet()) if (!want.containsKey(b)) send(b, 0);
        shown.clear(); shown.putAll(want);
    }
    private static void send(Block b, int level) {
        var data = b.getBlockData();
        if (level > 0) { Light l = (Light) Material.LIGHT.createBlockData(); l.setLevel(level); data = l; }
        for (Player p : b.getWorld().getPlayers()) p.sendBlockChange(b.getLocation(), data);
    }
}
