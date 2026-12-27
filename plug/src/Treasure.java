import java.io.*;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.*;
import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.*;

/** A little chest sunk into the ground. The ground is always put back afterwards, even after a restart. */
public class Treasure {
    private static final Set<Material> NATURAL = EnumSet.of(Material.GRASS_BLOCK, Material.DIRT, Material.COARSE_DIRT, Material.ROOTED_DIRT, Material.PODZOL, Material.MYCELIUM,
        Material.MOSS_BLOCK, Material.MUD, Material.SAND, Material.RED_SAND, Material.GRAVEL, Material.STONE, Material.SNOW_BLOCK, Material.TERRACOTTA);
    private static final Set<Material> CLEARABLE = EnumSet.of(Material.AIR, Material.SNOW, Material.SHORT_GRASS);
    private static final List<Tag<Material>> BUILT = List.of(Tag.PLANKS, Tag.DOORS, Tag.BEDS, Tag.FENCES, Tag.FENCE_GATES, Tag.WALLS, Tag.STAIRS, Tag.SLABS, Tag.WOOL, Tag.WOOL_CARPETS,
        Tag.RAILS, Tag.CROPS, Tag.ALL_SIGNS, Tag.STONE_BRICKS, Tag.TRAPDOORS, Tag.CAMPFIRES, Tag.CONCRETE, Tag.IMPERMEABLE, Tag.BUTTONS, Tag.PRESSURE_PLATES, Tag.CANDLES, Tag.LANTERNS);
    private static final Set<Material> BUILT_TOO = EnumSet.of(Material.TORCH, Material.WALL_TORCH, Material.COBBLESTONE, Material.FARMLAND, Material.DIRT_PATH, Material.BRICKS, Material.GLASS, Material.LADDER, Material.CRAFTING_TABLE);

    private final Block block;
    private final BlockData ground, above;
    private final File file;
    public boolean opened;

    private Treasure(Block b, BlockData ground, BlockData above, File file) { block = b; this.ground = ground; this.above = above; this.file = file; }
    public Location middle() { return block.getLocation().add(.5, 1, .5); }
    public boolean is(Block b) { return block.equals(b); }

    /** Only untouched ground under open sky, with nothing anyone built nearby. */
    public static boolean suits(Block b) {
        if (!NATURAL.contains(b.getType()) || !CLEARABLE.contains(b.getRelative(0, 1, 0).getType()) || !b.getRelative(0, 2, 0).isEmpty() || !b.getRelative(0, -1, 0).isSolid()) return false;
        if (b.getWorld().getHighestBlockYAt(b.getX(), b.getZ(), HeightMap.MOTION_BLOCKING_NO_LEAVES) > b.getY() + 1) return false;
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) for (int y = -2; y <= 4; y++) {
            Block o = b.getRelative(x, y, z);
            Material m = o.getType();
            if (m.isAir()) continue;
            if (BUILT_TOO.contains(m) || o.getState(false) instanceof TileState) return false;
            for (Tag<Material> t : BUILT) if (t.isTagged(m)) return false;
        }
        return true;
    }

    public static Treasure bury(Block b, File file, int people, Random r) throws IOException {
        Treasure t = new Treasure(b, b.getBlockData(), b.getRelative(0, 1, 0).getBlockData(), file);
        YamlConfiguration y = new YamlConfiguration();   // written before the ground is touched
        y.set("world", b.getWorld().getName()); y.set("x", b.getX()); y.set("y", b.getY()); y.set("z", b.getZ());
        y.set("ground", t.ground.getAsString()); y.set("above", t.above.getAsString()); y.save(file);
        b.getRelative(0, 1, 0).setType(Material.AIR, false);
        b.setBlockData(Material.CHEST.createBlockData(), false);
        Chest c = (Chest) b.getState(false);
        c.customName(Component.text("Moonling's Treasure", TextColor.color(0x9ed1ff)));
        List<ItemStack> loot = loot(people, b.getLocation(), r);
        List<Integer> slots = new ArrayList<>(); for (int i = 0; i < 27; i++) slots.add(i);
        Collections.shuffle(slots, r);
        for (int i = 0; i < loot.size(); i++) c.getInventory().setItem(slots.get(i), loot.get(i));
        return t;
    }

    public static List<ItemStack> loot(int people, Location where, Random r) {
        List<ItemStack> l = new ArrayList<>(List.of(new ItemStack(Material.EMERALD, 3 + r.nextInt(4)), new ItemStack(Material.GLOW_BERRIES, 4 + r.nextInt(5))));
        if (r.nextInt(100) < 50) l.add(new ItemStack(Material.AMETHYST_SHARD, 2 + r.nextInt(4)));
        l.addAll(Lost.find(people, where, r));
        if (r.nextInt(100) < 25) l.add(new ItemStack(Material.NAME_TAG));
        if (r.nextInt(100) < 15) l.add(new ItemStack(List.of(Material.MUSIC_DISC_CAT, Material.MUSIC_DISC_FAR, Material.MUSIC_DISC_WAIT, Material.MUSIC_DISC_MALL).get(r.nextInt(4))));
        return l;
    }

    public boolean empty() { return !(block.getState(false) instanceof Chest c) || c.getInventory().isEmpty(); }

    /** Puts the ground back. An unopened treasure goes with her; anything left in an opened one is dropped for you. */
    public void close() {
        if (block.getState(false) instanceof Chest c) {
            List<ItemStack> left = new ArrayList<>();
            for (ItemStack i : c.getInventory().getContents()) if (i != null) left.add(i.clone());
            for (var v : new ArrayList<>(c.getInventory().getViewers())) v.closeInventory();
            c.getInventory().clear();
            block.setBlockData(ground, false);
            if (block.getRelative(0, 1, 0).isEmpty()) block.getRelative(0, 1, 0).setBlockData(above, false);
            if (opened) left.forEach(i -> block.getWorld().dropItem(middle().add(0, .2, 0), i));
        }
        file.delete();
    }

    /** Tidies up a chest left behind by a crash or restart. */
    public static boolean recover(File file) {
        if (!file.exists()) return false;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        World w = Bukkit.getWorld(y.getString("world", ""));
        if (w == null) return false;
        Treasure t = new Treasure(w.getBlockAt(y.getInt("x"), y.getInt("y"), y.getInt("z")), Bukkit.createBlockData(y.getString("ground")), Bukkit.createBlockData(y.getString("above")), file);
        t.opened = y.getBoolean("opened"); t.close();
        return true;
    }
    public void markOpened() {
        if (opened) return;
        opened = true;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file); y.set("opened", true);
        try { y.save(file); } catch (IOException e) { Bukkit.getLogger().warning("Moonling: could not save the treasure's state"); }
    }
}
