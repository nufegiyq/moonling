import java.util.*;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.*;
import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.*;

/** The things people lost. All are ordinary items with a name and a memory: charming first, useful second, never overpowered. */
public class Lost {
    private record Thing(int weight, String name, String memory, Material item, int count, Consumer<ItemMeta> extra) {}
    private static final Color MOON = Color.fromRGB(158, 209, 255), VIOLET = Color.fromRGB(204, 184, 255);
    private static final List<Thing> ALL = List.of(
        // common
        new Thing(12, "A Coat Button", "It fell off a very good coat.", Material.IRON_NUGGET, 1, m -> {}),
        new Thing(12, "The Wrong Key", "It must open something.", Material.TRIPWIRE_HOOK, 1, m -> {}),
        new Thing(12, "Half a Love Letter", "\"...and if the moon is out, I'll wait.\"", Material.PAPER, 1, m -> {}),
        new Thing(12, "Stopped Watch", "Someone was late, once.", Material.CLOCK, 1, m -> {}),
        new Thing(12, "Lantern for the Way Home", "Nobody came back for it.", Material.SOUL_LANTERN, 1, m -> {}),
        // uncommon
        new Thing(8, "Stargazer's Spyglass", "Point it up.", Material.SPYGLASS, 1, m -> {}),
        new Thing(8, "Pocketful of Comets", "Best saved for a clear night.", Material.FIREWORK_ROCKET, 5, m -> {
            FireworkMeta f = (FireworkMeta) m; f.setPower(2);
            f.addEffect(FireworkEffect.builder().with(FireworkEffect.Type.STAR).withColor(MOON, Color.WHITE).withFade(VIOLET).withTrail().withFlicker().build()); }),
        new Thing(8, "The Compass That Remembers", "It points to where she found it.", Material.COMPASS, 1, m -> {}),
        new Thing(6, "Moonlight Line", "The fish think it's the moon.", Material.FISHING_ROD, 1, m -> { m.addEnchant(Enchantment.LUCK_OF_THE_SEA, 2, true); m.addEnchant(Enchantment.LURE, 1, true); }),
        // rare
        new Thing(4, "Softstep Boots", "Walk softly.", Material.LEATHER_BOOTS, 1, m -> { ((LeatherArmorMeta) m).setColor(MOON); m.addEnchant(Enchantment.FEATHER_FALLING, 3, true); m.addEnchant(Enchantment.UNBREAKING, 2, true); }),
        new Thing(3, "The Quiet Pick", "It never breaks what it can carry.", Material.GOLDEN_PICKAXE, 1, m -> { m.addEnchant(Enchantment.SILK_TOUCH, 1, true); m.addEnchant(Enchantment.UNBREAKING, 3, true); }),
        new Thing(3, "The Collector's Pouch", "She had too many to carry.", Material.LIGHT_BLUE_BUNDLE, 1, m -> {
            for (ItemStack i : List.of(new ItemStack(Material.DIAMOND), new ItemStack(Material.GOLD_NUGGET, 7), new ItemStack(Material.PRISMARINE_CRYSTALS, 3), new ItemStack(Material.NAUTILUS_SHELL))) ((BundleMeta) m).addItem(i); }));

    private static ItemStack make(Thing t, Location where) {
        ItemStack i = new ItemStack(t.item, t.count);
        i.editMeta(m -> {
            TextColor c = t.weight >= 12 ? TextColor.color(0x9ed1ff) : t.weight >= 6 ? TextColor.color(0xccb8ff) : TextColor.color(0xffe9a8);
            m.customName(Component.text(t.name, c).decoration(TextDecoration.ITALIC, false));
            m.lore(List.of(Component.text(t.memory, NamedTextColor.GRAY)));
            t.extra.accept(m);
            if (m instanceof CompassMeta k) { k.setLodestone(where); k.setLodestoneTracked(false); }
        });
        return i;
    }
    /** One lost thing for each person who walked with her, all different. */
    public static List<ItemStack> find(int people, Location where, Random r) {
        List<Thing> left = new ArrayList<>(ALL);
        List<ItemStack> out = new ArrayList<>();
        for (int n = Math.clamp(people, 1, 6); n > 0; n--) {
            int roll = r.nextInt(left.stream().mapToInt(Thing::weight).sum());
            for (Thing t : left) if ((roll -= t.weight) < 0) { out.add(make(t, where)); left.remove(t); break; }
        }
        return out;
    }
    public static List<ItemStack> everything(Location where) { return ALL.stream().map(t -> make(t, where)).toList(); }
}
