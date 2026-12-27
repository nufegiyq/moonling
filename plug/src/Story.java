import java.io.*;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.*;
import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;

/** Her story, told in torn pages. Each player collects their own, and progress is saved as soon as it changes. */
public class Story {
    private static final String[] TITLES = {"Torn Page I: The Lonely Moon", "Torn Page II: The Drop of Light", "Torn Page III: The Collector", "Torn Page IV: The Rule", "Torn Page V: The Looking Back", "Torn Page VI: The Last Shiny Thing"};
    private static final String[] TEXT = {
        "Long ago, the moon grew lonely. Every night it watched the little lights below, and wished it could visit.",
        "So one full moon, it let a single drop of light fall. It landed in fresh snow, beside a sleeping fox kit. By morning, there were two.",
        "She gathers the small, shiny things that people lose. She buries them close together, so they won't be lonely either.",
        "Walk softly. She is made of moonlight, and moonlight can't be chased.",
        "She always stops to see if you're still there. Nobody knows who didn't follow, the first time.",
        "She remembers now what they were for. They were never lost. They were gifts, waiting for someone who would walk softly.\n\nThis one is yours."};
    private final File file;
    private final YamlConfiguration saved;

    public Story(File file) { this.file = file; saved = YamlConfiguration.loadConfiguration(file); }

    public List<Integer> pages(UUID who) { return new ArrayList<>(saved.getIntegerList(who.toString())); }
    public void forget(UUID who) throws IOException { saved.set(who.toString(), null); saved.save(file); }

    /** The pages this player earns from one treasure: two the first time, then one. The last comes only after the other five. */
    static List<Integer> next(List<Integer> have, Random r) {
        List<Integer> missing = new ArrayList<>(List.of(1, 2, 3, 4, 5));
        missing.removeAll(have);
        Collections.shuffle(missing, r);
        if (!missing.isEmpty()) return missing.subList(0, have.isEmpty() ? 2 : 1);
        return List.of(have.contains(6) ? 1 + r.nextInt(6) : 6);     // with the full set, an old page may turn up again
    }

    public List<Integer> give(Player p, Random r) throws IOException {
        List<Integer> have = pages(p.getUniqueId()), now = next(have, r);
        List<ItemStack> items = new ArrayList<>();
        for (int n : now) {
            items.add(page(n));
            if (n == 6 && !have.contains(6)) items.add(moonstone());
            if (!have.contains(n)) have.add(n);
        }
        Collections.sort(have);
        saved.set(p.getUniqueId().toString(), have); saved.save(file);   // saved first, so nothing can be earned twice
        for (ItemStack left : p.getInventory().addItem(items.toArray(ItemStack[]::new)).values())
            p.getWorld().dropItem(p.getLocation(), left, i -> { i.setOwner(p.getUniqueId()); i.setPickupDelay(0); });
        return now;
    }
    private static ItemStack page(int n) {
        ItemStack b = new ItemStack(Material.WRITTEN_BOOK);
        b.editMeta(BookMeta.class, m -> { 
            m.setTitle(TITLES[n - 1].substring(TITLES[n - 1].indexOf(": ") + 2));   // book titles stop at 32 letters, so the full one is the item's name
            m.customName(Component.text(TITLES[n - 1]).decoration(TextDecoration.ITALIC, false));
            m.setAuthor("Unknown"); m.addPages(Component.text(TEXT[n - 1])); });
        return b;
    }
    private static final NamespacedKey STONE = new NamespacedKey("moonling", "moonstone");
    /** Known by a hidden mark, so a renamed shard is only a renamed shard. */
    public static boolean isMoonstone(ItemStack i) { return i != null && i.getType() == Material.AMETHYST_SHARD && i.getPersistentDataContainer().has(STONE); }
    /** Its own picture, for everyone who has her pack. No enchanted shine: that would hide the moon inside. */
    private static void picture(org.bukkit.inventory.meta.ItemMeta m) {
        var c = m.getCustomModelDataComponent(); c.setFloats(List.of(7261f)); m.setCustomModelDataComponent(c);
        m.setEnchantmentGlintOverride(null);
    }
    /** Gives stones earned before the picture existed the same look. */
    public static void refresh(ItemStack i) { if (isMoonstone(i) && !i.getItemMeta().hasCustomModelDataComponent()) i.editMeta(Story::picture); }
    public static ItemStack moonstone() {
        ItemStack k = new ItemStack(Material.AMETHYST_SHARD);
        k.editMeta(m -> {
            m.customName(Component.text("Lumi's Moonstone", TextColor.color(0xccb8ff)).decoration(TextDecoration.ITALIC, false));
            m.lore(List.of(Component.text("Still warm. Still glowing.", NamedTextColor.GRAY), Component.text("She wanted you to have it.", NamedTextColor.GRAY)));
            m.setMaxStackSize(1);
            picture(m);
            m.getPersistentDataContainer().set(STONE, org.bukkit.persistence.PersistentDataType.BOOLEAN, true);
        });
        return k;
    }
}
