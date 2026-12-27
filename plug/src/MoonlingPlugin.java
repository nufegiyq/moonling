import com.destroystokyo.paper.entity.Pathfinder;
import com.sun.net.httpserver.HttpServer;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import io.papermc.paper.world.MoonPhase;
import java.io.*;
import java.net.InetSocketAddress;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import org.geysermc.geyser.api.GeyserApi;

/** The Moonling: on some full moons she finds a player, leads them to a buried treasure, and vanishes if she is frightened. */
public class MoonlingPlugin extends JavaPlugin implements Listener {
    private enum Mood { WAITING, LEADING, TREASURE, GOODBYE }
    private static final UUID PACK = UUID.fromString("2d1c1f0e-7a54-4d0e-9f0b-6a1f1e5c9b10");
    private static final int PORT = 8765;          // only for java-pack-url: local, and only reachable from this computer
    private static final double TROT = .7, HURRY = .95, LAP = 1.15;

    private final Set<UUID> ids = ConcurrentHashMap.newKeySet();
    private final Set<UUID> hasPack = new HashSet<>();
    private final Map<UUID, Integer> sprint = new HashMap<>();
    private final Random random = new Random();
    private Rig rig;
    private HttpServer web;
    private byte[] pack, packHash;
    private volatile String packUrl;                     // set only once the address has been checked

    private Fox fox;
    private JavaBody body;
    private Treasure treasure;
    private Mood mood;
    private int ticks, laps, moodSince, lonely, stuck;
    private double heading, walked, goal;
    private boolean bornAtNight;
    private Location before, centre;
    private final Map<UUID, Integer> followed = new HashMap<>();
    private final Set<String> told = new HashSet<>();   // call-outs already shown
    private Story story;
    private boolean natural, saidWaiting, saidHome;
    private double tripMin, tripMax;
    private int comeback;                                // the task that brings a called Moonling back once

    // ---- starting and stopping ----

    @Override public void onEnable() {
        saveDefaultConfig();
        story = new Story(new File(getDataFolder(), "pages.yml"));
        try (InputStream r = getResource("rig.txt"); InputStream z = getResource("moonling-java.zip")) {
            rig = new Rig(new BufferedReader(new InputStreamReader(r)).lines().toList());
            pack = z.readAllBytes();
            packHash = MessageDigest.getInstance("SHA-1").digest(pack);
        } catch (Exception e) { throw new IllegalStateException("The Moonling's files are missing from the plugin", e); }
        System.getProperties().put("moonling.ids", ids);
        getServer().getPluginManager().registerEvents(this, this);
        if (Treasure.recover(chestFile())) getLogger().info("Tidied up a treasure left from before the restart");
        checkPack();
        getServer().getScheduler().runTaskTimer(this, this::tick, 20, 1);
        getServer().getScheduler().runTaskTimer(this, this::glimmer, 20, 2);
        getServer().getScheduler().runTaskTimer(this, this::watchTheMoon, 100, 100);
        getLogger().info("Ready: " + rig.bones.size() + " bones, natural visits " + (getConfig().getBoolean("natural-visits") ? "on" : "off"));
    }
    @Override public void onDisable() { if (web != null) web.stop(0); remove(); lights.keepOnly(Set.of()); lights.flush(); System.getProperties().remove("moonling.ids"); }
    private File chestFile() { return new File(getDataFolder(), "treasure.yml"); }

    // ---- full moons ----

    private static boolean night(World w) { long t = w.getTime(); return t >= 13000 && t < 23000; }

    /**
     * Three full moons in four, and never two missed in a row. The decision is made at sunset and survives a restart.
     * If she is startled she comes back once that night; if nobody ever reached her, she simply tries again.
     */
    private void watchTheMoon() {
        if (!getConfig().getBoolean("natural-visits") || Bukkit.getOnlinePlayers().isEmpty()) return;
        World w = moonWorld();
        long t = w.getTime(), day = w.getFullTime() / 24000;
        if (w.getMoonPhase() == MoonPhase.WAXING_GIBBOUS && t >= 1000 && t < 12000 && told.add("eve" + day)) tellAll("The moon is almost full. Someone might be getting ready.");
        if (w.getMoonPhase() != MoonPhase.FULL_MOON || t < 12000 || t >= 23000) return;
        for (Player p : Bukkit.getOnlinePlayers()) if (told.add("dusk" + day + p.getUniqueId())) tell(p, "The moon feels close tonight... walk softly.");

        File f = new File(getDataFolder(), "moon.yml");
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        if (y.getLong("night", -1) != day) {
            boolean missedLast = y.contains("visited") && !y.getBoolean("visited");
            boolean comes = missedLast || random.nextDouble() < getConfig().getDouble("chance");
            long from = Math.max(13000, t);
            y.set("night", day); y.set("comes", comes); y.set("visited", false); y.set("returned", false);
            y.set("at", from + random.nextInt((int) Math.max(1, 18000 - from)));
            save(y, f);
            getLogger().info("Full moon: she " + (comes ? "will visit" : "stays away tonight"));
        }
        if (t >= 18000 && !y.getBoolean("comes") && !y.getBoolean("visited") && told.add("quiet" + day)) tellAll("The moon is quiet tonight. Maybe next time.");
        if (fox != null || !y.getBoolean("comes") || t < y.getLong("at") || t < 13000 || t > 21500) return;
        List<Player> outside = new ArrayList<>(w.getPlayers());
        outside.removeIf(p -> p.getGameMode() == GameMode.SPECTATOR || p.getLocation().getBlockY() < w.getHighestBlockYAt(p.getLocation(), HeightMap.MOTION_BLOCKING_NO_LEAVES));
        if (outside.isEmpty() || !visit(outside.get(random.nextInt(outside.size())), 14, 45, 70)) return;
        natural = true;
        y.set("comes", false); y.set("visited", true); save(y, f);
    }
    private static World moonWorld() { return Bukkit.getWorlds().stream().filter(w -> w.getEnvironment() == World.Environment.NORMAL).findFirst().orElseThrow(); }

    /** Lets her come again tonight. Only being startled uses up her one return. */
    private void again(boolean startled) {
        if (!natural) {
            Player p = nearest(64);
            if (!startled || comeback != 0 || p == null) return;
            double min = tripMin, max = tripMax;
            comeback = Bukkit.getScheduler().runTaskLater(this, () -> { if (fox == null && p.isOnline()) { visit(p, 14, min, max); comeback = -1; } }, 900 + random.nextInt(600)).getTaskId();
            return;
        }
        File f = new File(getDataFolder(), "moon.yml");
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        if (startled && y.getBoolean("returned")) return;
        if (startled) y.set("returned", true); else y.set("visited", false);
        y.set("comes", true); y.set("at", moonWorld().getTime() + (startled ? 1200 + random.nextInt(1200) : 400));
        save(y, f);
        getLogger().info(startled ? "She was startled, and may come back once tonight" : "Nobody reached her, so she will try again");
    }

    // ---- small words above the hotbar ----

    private void tell(Player p, String words) {
        Component c = Component.text(words, TextColor.color(0xb9d4ff));
        for (int i = 0; i < 3; i++) Bukkit.getScheduler().runTaskLater(this, () -> { if (p.isOnline()) p.sendActionBar(c); }, i * 40L + 1);
    }
    private void tellAll(String words) { getLogger().info("Told everyone: " + words); Bukkit.getOnlinePlayers().forEach(p -> tell(p, words)); }
    private void tellNear(String words) {
        for (Player p : fox.getWorld().getPlayers()) if (p.getLocation().distanceSquared(fox.getLocation()) < 48 * 48) tell(p, words);
    }

    // ---- the story ----

    /** Everyone still online who walked with her for at least a third of the way. */
    private List<Player> walkers() {
        int most = followed.values().stream().max(Integer::compare).orElse(0);
        return followed.entrySet().stream().filter(e -> e.getValue() * 3 >= most).map(e -> Bukkit.getPlayer(e.getKey())).filter(Objects::nonNull).toList();
    }
    /** Each of them gets their own page. */
    private void givePages() {
        walkers().forEach(p -> {
            try { getLogger().info(p.getName() + " received page " + story.give(p, random)); p.playSound(p.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1f, 1.1f); }
            catch (IOException e) { getLogger().warning("Could not save " + p.getName() + "'s pages: " + e.getMessage()); }
        });
        followed.clear();
    }
    private void save(YamlConfiguration y, File f) { try { y.save(f); } catch (IOException e) { getLogger().warning("Could not save " + f.getName()); } }

    // ---- arriving and leaving ----

    private boolean visit(Player p, double away, double min, double max) {
        for (int i = 0; i < 24; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            Location at = ground(p.getLocation().add(Math.cos(a) * away, 0, Math.sin(a) * away), 6);
            if (at == null || at.getBlock().getLightFromSky() < 10) continue;
            arrive(at, min, max);
            getLogger().info("She is visiting, " + (int) goal + " blocks from her treasure");
            return true;
        }
        return false;
    }
    private void arrive(Location at, double min, double max) {
        remove();
        tripMin = min; tripMax = max; saidWaiting = saidHome = natural = false; followed.clear();
        fox = at.getWorld().spawn(at, Fox.class, f -> {
            ids.add(f.getUniqueId());              // before any player is told about her
            f.setVisibleByDefault(false);          // each player is shown the body that suits their game
            f.setFoxType(Fox.Type.SNOW);
            f.setBaby(); f.setAgeLock(true);
            f.setPersistent(false); f.setRemoveWhenFarAway(false);
            f.setSilent(true); f.setCanPickupItems(false);
            f.getEquipment().clear();
        });
        Bukkit.getMobGoals().removeAllGoals(fox);
        body = new JavaBody(fox, rig);
        goal = min + random.nextDouble() * (max - min);
        walked = 0; stuck = 0; lonely = 0; ticks = 0; bornAtNight = night(at.getWorld());
        mood(Mood.WAITING);
        Bukkit.getOnlinePlayers().forEach(this::reveal);
        puff(12);
        tellNear("Something small just landed in the grass.");
    }
    private void mood(Mood m) { mood = m; moodSince = ticks; }

    private void puff(int n) {
        Location l = fox.getLocation().add(0, .4, 0);
        l.getWorld().spawnParticle(Particle.END_ROD, l, n, .25, .25, .25, .06);
        l.getWorld().playSound(l, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.5f);
    }
    /** She goes. Frightened or not, an unopened treasure goes with her. */
    private void startle(String why) { if (fox != null) { again(true); vanish(why); } }
    private void vanish(String why) {
        if (fox == null) return;
        getLogger().info("She vanished: " + why);
        puff(30);
        fox.getWorld().playSound(fox.getLocation(), Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, .5f, 1.8f);
        remove();
    }
    private void remove() {
        laps = 0; before = null; sprint.clear();
        lights.drop("lumi");
        if (treasure != null) { treasure.close(); treasure = null; }
        if (body != null) { body.remove(); body = null; }
        if (fox != null) { ids.remove(fox.getUniqueId()); fox.remove(); fox = null; }
    }

    // ---- who sees which body ----

    private static boolean bedrock(Player p) { return GeyserApi.api().connectionByUuid(p.getUniqueId()) != null; }

    /** Bedrock gets the fox, which Geyser swaps for her custom body. Java gets the pieces, or a plain fox without the pack. */
    private void reveal(Player p) {
        if (fox == null) return;
        boolean pieces = !bedrock(p) && hasPack.contains(p.getUniqueId());
        if (pieces) { p.hideEntity(this, fox); body.show(this, p); } else { body.hide(this, p); p.showEntity(this, fox); }
    }
    @EventHandler public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        hasPack.remove(p.getUniqueId());
        reveal(p);
        offerPack(p);
    }
    private void offerPack(Player p) {
        String url = packUrl;
        if (url != null && !bedrock(p)) p.addResourcePack(PACK, url, packHash, "This lets you see Lumi the Moonling properly.", false);
    }
    /** Java players are only sent to the address if it holds exactly the pack this plugin was built with. Until then they see a plain baby fox. */
    private void checkPack() {
        String url = getConfig().getString("java-pack-url", "").trim();
        packUrl = null;
        if (web != null) { web.stop(0); web = null; }
        if (url.isEmpty()) { getLogger().info("No java-pack-url, so Java players see a plain baby fox"); return; }
        if (url.equals("local")) try {
            web = HttpServer.create(new InetSocketAddress("127.0.0.1", PORT), 0);
            web.createContext("/moonling.zip", x -> { x.getResponseHeaders().set("Content-Type", "application/zip"); x.sendResponseHeaders(200, pack.length); try (OutputStream o = x.getResponseBody()) { o.write(pack); } });
            web.start();
            url = "http://127.0.0.1:" + PORT + "/moonling.zip";
        } catch (IOException e) { getLogger().warning("Could not serve the Java pack: " + e.getMessage()); return; }
        String at = url;
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            String wrong;
            try (var http = java.net.http.HttpClient.newBuilder().followRedirects(java.net.http.HttpClient.Redirect.NORMAL).connectTimeout(java.time.Duration.ofSeconds(15)).build()) {
                var r = http.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create(at)).timeout(java.time.Duration.ofSeconds(30)).build(), java.net.http.HttpResponse.BodyHandlers.ofByteArray());
                wrong = r.statusCode() != 200 ? "it answered " + r.statusCode() : Arrays.equals(r.body(), pack) ? null : "it holds a different file";
            } catch (Exception e) { wrong = e.getClass().getSimpleName() + " " + e.getMessage(); }
            String why = wrong;
            if (!isEnabled()) return;
            Bukkit.getScheduler().runTask(this, () -> {
                if (why == null) { packUrl = at; getLogger().info("Java pack checked and ready"); Bukkit.getOnlinePlayers().stream().filter(p -> !hasPack.contains(p.getUniqueId())).forEach(this::offerPack); }
                else getLogger().warning("Java pack not used: " + why + ". Java players see a plain baby fox. Fix it, then type: moonling pack");
            });
        });
    }
    @EventHandler public void onPack(PlayerResourcePackStatusEvent e) {
        if (!PACK.equals(e.getID())) return;
        if (e.getStatus() == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED) { hasPack.add(e.getPlayer().getUniqueId()); reveal(e.getPlayer()); }
    }
    // ---- Lumi's Moonstone ----

    private static final class Holding { Location last; int still; boolean near; }
    private final Lights lights = new Lights();
    private final Map<UUID, Holding> holding = new HashMap<>();
    private int glimmers;

    /** Whoever holds the stone glows softly and leaves a faint trail. On a full moon it shimmers when she is near. Putting it away, leaving or dying ends it. */
    private void glimmer() {
        glimmers++;
        Set<UUID> now = new HashSet<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.isDead() || p.isInvisible() || p.getGameMode() == GameMode.SPECTATOR) continue;
            if (!Story.isMoonstone(p.getInventory().getItemInMainHand()) && !Story.isMoonstone(p.getInventory().getItemInOffHand())) continue;
            now.add(p.getUniqueId());
            Story.refresh(p.getInventory().getItemInMainHand()); Story.refresh(p.getInventory().getItemInOffHand());
            Holding h = holding.computeIfAbsent(p.getUniqueId(), k -> new Holding());
            Location l = p.getLocation();
            World w = l.getWorld();
            boolean near = fox != null && fox.getWorld() == w && w.getMoonPhase() == MoonPhase.FULL_MOON && night(w) && fox.getLocation().distanceSquared(l) < 64 * 64;
            if (near && !h.near) p.playSound(l, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, .7f, 1.5f);
            h.near = near;
            Vector step = h.last == null || h.last.getWorld() != w ? new Vector() : l.toVector().subtract(h.last.toVector());
            h.last = l;
            double pace = step.setY(0).length();
            boolean moving = pace > .04 && pace < 3;
            if (moving) {                           // a trail behind their feet
                Location behind = l.clone().add(step.normalize().multiply(-.7)).add(0, .15, 0);
                if (glimmers % 2 == 0) w.spawnParticle(Particle.END_ROD, behind, 1, .18, .1, .18, .003);
                w.spawnParticle(Particle.DUST, behind, 2, .2, .1, .2, 0, new Particle.DustOptions(silver(), .7f));
            } else if (glimmers % 6 == 0) w.spawnParticle(Particle.END_ROD, l.clone().add(0, .4, 0), 1, .5, .3, .5, .008);
            // two little lights circling them, kept below eye level so they never block the view
            double turn = glimmers * .28, height = .65 + Math.sin(glimmers * .11) * .35;
            for (int i = 0; i < (near ? 3 : 2); i++) {
                double g = turn + i * Math.PI * 2 / (near ? 3 : 2);
                w.spawnParticle(Particle.DUST, l.clone().add(Math.cos(g) * .8, height, Math.sin(g) * .8), 1, 0, 0, 0, 0, new Particle.DustOptions(i == 0 ? Color.fromRGB(158, 209, 255) : i == 1 ? Color.fromRGB(204, 184, 255) : Color.WHITE, near ? .9f : .7f));
            }
            if (near && glimmers % 4 == 0) w.spawnParticle(Particle.END_ROD, l.clone().add(0, .7, 0), 1, .6, .4, .6, .015);
            Block b = l.getBlock().getRelative(0, 1, 0);
            if (!b.getType().isAir()) b = l.getBlock();
            lights.set(p.getUniqueId(), b, near ? 13 + (glimmers / 8) % 2 * 2 : 11);
        }
        for (UUID id : holding.keySet()) if (!now.contains(id)) lights.drop(id);
        holding.keySet().retainAll(now);
        lights.flush();
    }
    private Color silver() { return random.nextBoolean() ? Color.fromRGB(158, 209, 255) : Color.fromRGB(204, 184, 255); }

    // ---- every tick ----

    private Player nearest(double within) {
        Player best = null; double d = within * within;
        for (Player p : fox.getWorld().getPlayers()) {
            double q = p.getLocation().distanceSquared(fox.getLocation());
            if (q < d && p.getGameMode() != GameMode.SPECTATOR) { d = q; best = p; }
        }
        return best;
    }

    private void tick() {
        if (fox == null) return;
        if (!fox.isValid()) { if (natural && mood == Mood.WAITING) again(false); remove(); return; }
        ticks++;
        Player near = nearest(48);
        body.tick(near, fox.isSitting());
        if (laps == 0) for (Player p : fox.getWorld().getPlayers()) {   // half a second of running at her is enough
            boolean scary = p.isSprinting() && p.getGameMode() != GameMode.SPECTATOR && p.getLocation().distanceSquared(fox.getLocation()) < 49;
            int n = scary ? sprint.merge(p.getUniqueId(), 1, Integer::sum) : 0;
            if (!scary) sprint.remove(p.getUniqueId());
            if (n >= 10) { startle(p.getName() + " ran at her"); return; }
        }
        if (ticks % 2 != 0) return;
        Location l = fox.getLocation();
        World w = l.getWorld();
        if (bornAtNight && !night(w)) { vanish("the sun came up"); return; }
        Vector step = before == null ? new Vector() : l.toVector().subtract(before.toVector()).setY(0);
        before = l.clone();
        if (mood == Mood.LEADING) walked += step.length();
        sparkle(l, w, step);
        Block b = l.getBlock().getRelative(0, 1, 0);
        if (b.getType().isAir()) lights.set("lumi", b, 11);
        boolean moving = fox.getPathfinder().hasPath();
        if (laps > 0) { lap(l, moving); return; }
        if (ticks % 10 != 0) return;
        lonely = near == null ? lonely + 10 : 0;
        if (lonely > 1200) { if (natural && mood == Mood.WAITING) again(false); vanish("nobody was near"); return; }
        if (bornAtNight && !saidHome && w.getTime() >= 22400) { saidHome = true; tellNear("The moon is calling her home."); }
        if (bornAtNight && !saidWaiting && mood == Mood.WAITING && w.getTime() >= 18000 && ticks > 1200) { saidWaiting = true; tellNear("She's still out there, waiting."); }
        if (mood == Mood.LEADING) for (Player p : w.getPlayers()) if (p.getGameMode() != GameMode.SPECTATOR && p.getLocation().distanceSquared(l) < 400) followed.merge(p.getUniqueId(), 1, Integer::sum);
        if (near == null) return;
        double d = near.getLocation().distance(l);
        int age = ticks - moodSince;
        switch (mood) {
            case WAITING -> {
                if (age % 60 == 0) w.playSound(l, Sound.BLOCK_AMETHYST_BLOCK_CHIME, .8f, 1.6f);   // a soft chime, so you notice her
                fox.lookAt(near);
                if (d < 6) {
                    Vector v = l.toVector().subtract(near.getLocation().toVector());
                    heading = Math.atan2(v.getZ(), v.getX());
                    mood(Mood.LEADING);
                } else if (!natural && age > 6000) vanish("nobody followed her");
            }
            case LEADING -> lead(near, d, l, moving);
            case TREASURE -> {
                fox.lookAt(near);
                if (ticks % 20 == 0) w.spawnParticle(Particle.END_ROD, treasure.middle(), 1, .25, .1, .25, .01);
                if (age > 6000) vanish("the treasure was left alone");
            }
            case GOODBYE -> { fox.lookAt(near); if (age > 160) vanish("goodbye"); }
        }
    }

    private void lead(Player near, double d, Location l, boolean moving) {
        if (ticks - moodSince > 12000) { vanish("the walk took too long"); return; }
        if (walked >= goal) {
            Block spot = spot(l);
            if (spot != null) { bury(spot); return; }
            if (walked > goal + 60) {               // no good ground anywhere: she leaves a gift instead
                Treasure.loot(walkers().size(), l, random).forEach(i -> l.getWorld().dropItem(l.clone().add(0, .4, 0), i));
                getLogger().info("No good ground, so she left a gift");
                givePages();
                fox.getPathfinder().stopPathfinding(); mood(Mood.GOODBYE); return;
            }
        }
        if (moving) { if (d > 14) fox.getPathfinder().stopPathfinding(); return; }
        if (d > 20) { fox.getPathfinder().moveTo(near, HURRY); return; }       // you fell behind: she comes back for you
        if (d > 7) {                                                            // she waits and watches you
            fox.lookAt(near);
            if (ticks % 60 == 0) l.getWorld().playSound(l, Sound.BLOCK_AMETHYST_BLOCK_CHIME, .8f, 1.6f);
            return;
        }
        for (int turn : new int[]{0, 25, -25, 50, -50, 80, -80, 120, -120, 180}) {
            double a = heading + Math.toRadians(turn);
            Location to = ground(l.clone().add(Math.cos(a) * 9, 0, Math.sin(a) * 9), 5);
            if (to == null) continue;
            Pathfinder.PathResult path = fox.getPathfinder().findPath(to);
            if (path == null || !path.canReachFinalPoint()) continue;
            heading = a + (random.nextDouble() - .5) * .5; stuck = 0;
            fox.getPathfinder().moveTo(path, TROT);
            return;
        }
        if (++stuck > 20) vanish("she had nowhere to go");
    }

    private void bury(Block spot) {
        fox.getPathfinder().stopPathfinding();
        try { treasure = Treasure.bury(spot, chestFile(), walkers().size(), random); }
        catch (IOException e) { getLogger().warning("Could not bury the treasure: " + e.getMessage()); vanish("no treasure tonight"); return; }
        fox.setSitting(true);
        mood(Mood.TREASURE);
        Location m = treasure.middle();
        m.getWorld().spawnParticle(Particle.END_ROD, m, 14, .3, .2, .3, .04);
        m.getWorld().playSound(m, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 1.4f);
        getLogger().info("Treasure at " + spot.getX() + " " + spot.getY() + " " + spot.getZ() + " after " + (int) walked + " blocks");
    }

    /** Ground one to three blocks from her. */
    private static Block spot(Location l) {
        for (int r = 1; r <= 3; r++) for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            if (Math.max(Math.abs(x), Math.abs(z)) != r) continue;
            for (int y = 0; y >= -2; y--) { Block b = l.getBlock().getRelative(x, y, z); if (Treasure.suits(b)) return b; }
        }
        return null;
    }
    /** Somewhere to stand near this height: solid below, two clear blocks, no water. */
    private static Location ground(Location l, int reach) {
        World w = l.getWorld();
        if (!w.isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) return null;
        for (int i = 0; i <= reach * 2; i++) {
            Block b = l.getBlock().getRelative(0, i % 2 == 0 ? -i / 2 : (i + 1) / 2, 0);
            if (b.isPassable() && !b.isLiquid() && b.getRelative(0, 1, 0).isPassable() && !b.getRelative(0, 1, 0).isLiquid() && b.getRelative(0, -1, 0).isSolid() && !Tag.LEAVES.isTagged(b.getRelative(0, -1, 0).getType()))
                return b.getLocation().add(.5, 0, .5);
        }
        return null;
    }

    /** A sparse, low trail behind her, so she is never hidden by it. */
    private void sparkle(Location l, World w, Vector step) {
        boolean running = step.length() > .04;
        Location trail = l.clone().add(running ? step.clone().normalize().multiply(-.7) : new Vector()).add(0, .1, 0);
        if (running ? ticks % 8 == 0 : ticks % 16 == 0) w.spawnParticle(Particle.END_ROD, running ? trail : l.clone().add(0, .9, 0), 1, running ? .12 : .3, .05, running ? .12 : .3, 0);
        Color c = silver();
        if (running && ticks % 4 == 0) w.spawnParticle(Particle.DUST, trail, 1, .15, .04, .15, 0, new Particle.DustOptions(c, .5f));
    }
    /** Showing off: a circle, so you can watch her from the side. */
    private void lap(Location l, boolean moving) {
        if (moving && ticks % 10 != 0) return;
        laps--;
        double g = Math.atan2(l.getZ() - centre.getZ(), l.getX() - centre.getX()) + .9;
        Location to = ground(centre.clone().add(Math.cos(g) * 5, 0, Math.sin(g) * 5), 5);
        if (to != null) fox.getPathfinder().moveTo(to, LAP);
    }

    // ---- what players do to her and her treasure ----

    private boolean her(Entity e) { return fox != null && (e.equals(fox) || body.is(e)); }

    @EventHandler public void onHit(PrePlayerAttackEntityEvent e) {
        if (!her(e.getAttacked())) return;
        e.setCancelled(true);
        startle(e.getPlayer().getName() + " hit her");
    }
    @EventHandler public void onDamage(EntityDamageEvent e) {
        if (!her(e.getEntity())) return;
        e.setCancelled(true);
        if (e instanceof EntityDamageByEntityEvent by && by.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player p)
            Bukkit.getScheduler().runTask(this, () -> startle(p.getName() + " shot at her"));
    }
    @EventHandler public void onPet(PlayerInteractEntityEvent e) {
        if (!her(e.getRightClicked())) return;
        e.setCancelled(true);
        if (e.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        Location l = fox.getLocation().add(0, .8, 0);
        l.getWorld().spawnParticle(Particle.HEART, l, 1, .15, .1, .15, 0);
        l.getWorld().playSound(l, Sound.BLOCK_AMETHYST_BLOCK_CHIME, .6f, 1.9f);
    }
    private boolean chest(Inventory i) { return treasure != null && i.getLocation() != null && treasure.is(i.getLocation().getBlock()); }
    private void done() {
        if (treasure != null) { puffAt(treasure.middle()); treasure.close(); treasure = null; }
        if (fox != null) { fox.setSitting(false); mood(Mood.GOODBYE); }
    }
    private void puffAt(Location l) { l.getWorld().spawnParticle(Particle.END_ROD, l, 10, .3, .2, .3, .03); l.getWorld().playSound(l, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.2f); }

    @EventHandler public void onOpen(InventoryOpenEvent e) {
        if (!chest(e.getInventory())) return;
        if (!treasure.opened) { getLogger().info(e.getPlayer().getName() + " opened the treasure"); givePages(); }
        treasure.markOpened();
        if (fox != null) fox.getWorld().spawnParticle(Particle.HEART, fox.getLocation().add(0, .9, 0), 3, .3, .2, .3, 0);
    }
    @EventHandler public void onClose(InventoryCloseEvent e) {
        if (chest(e.getInventory())) Bukkit.getScheduler().runTaskLater(this, () -> { if (treasure != null && treasure.empty()) done(); }, 10);
    }
    @EventHandler(ignoreCancelled = true) public void onBreak(BlockBreakEvent e) {
        if (treasure == null || !treasure.is(e.getBlock())) return;
        e.setCancelled(true); if (!treasure.opened) givePages(); treasure.markOpened(); done();         // the contents drop, the ground comes back
    }
    @EventHandler public void onBlast(EntityExplodeEvent e) { if (treasure != null) e.blockList().removeIf(treasure::is); }
    @EventHandler public void onBlast(BlockExplodeEvent e) { if (treasure != null) e.blockList().removeIf(treasure::is); }

    // ---- commands ----

    @Override public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        String what = a.length == 0 ? "" : a[0].toLowerCase(Locale.ROOT);
        Player p = s instanceof Player me ? me : a.length > 1 ? Bukkit.getPlayerExact(a[a.length - 1]) : null;
        switch (what) {
            case "remove" -> { if (comeback > 0) Bukkit.getScheduler().cancelTask(comeback); comeback = 0; remove(); s.sendMessage("Moonling removed"); }
            case "glow" -> {
                if (a.length < 2 || !a[1].matches("\\d{1,2}") || Integer.parseInt(a[1]) > 15) return false;
                JavaBody.glow = Integer.parseInt(a[1]);
                if (body != null) body.glow(JavaBody.glow);
                s.sendMessage("Moonling's Java glow is now " + JavaBody.glow);
            }
            case "lap" -> {
                if (fox == null) { s.sendMessage("Moonling isn't here. Type /moonling first"); return true; }
                if (treasure != null) { treasure.close(); treasure = null; }
                fox.setSitting(false); mood(Mood.WAITING);
                centre = p != null ? p.getLocation() : fox.getLocation(); laps = 30;
                s.sendMessage("Moonling is running a lap");
            }
            case "", "short", "visit" -> {
                if (p == null) { s.sendMessage("Name a player"); return true; }
                if (comeback > 0) Bukkit.getScheduler().cancelTask(comeback);
                comeback = 0;
                boolean ok = what.equals("short") ? visit(p, 7, 12, 18) : visit(p, what.isEmpty() ? 8 : 14, 45, 70);
                s.sendMessage(ok ? "Moonling is nearby. Walk up to her gently" : "No open ground for her here. Try somewhere outside");
            }
            case "treasures" -> {
                if (p == null) { s.sendMessage("Name a player"); return true; }
                p.getInventory().addItem(Lost.everything(p.getLocation()).toArray(org.bukkit.inventory.ItemStack[]::new));
                s.sendMessage("One of every lost thing, for a look");
            }
            case "moonstone" -> {
                if (p == null) { s.sendMessage("Name a player"); return true; }
                p.getInventory().addItem(Story.moonstone());
                s.sendMessage("A Moonstone, to try. Hold it");
            }
            case "pack" -> { reloadConfig(); checkPack(); s.sendMessage("Checking the Java pack address. The result goes to the server log"); }
            case "natural" -> {
                if (a.length > 1) { getConfig().set("natural-visits", a[1].equals("on")); saveConfig(); }
                s.sendMessage("Natural visits are " + (getConfig().getBoolean("natural-visits") ? "on" : "off"));
            }
            case "pages" -> {
                if (p == null) { s.sendMessage("Name a player"); return true; }
                try { if (a.length > 1 && a[1].equals("reset")) story.forget(p.getUniqueId()); } catch (IOException e) { s.sendMessage("Could not save that"); }
                s.sendMessage(p.getName() + " has pages " + story.pages(p.getUniqueId()));
            }
            default -> { return false; }
        }
        return true;
    }
}
