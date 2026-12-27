import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import org.cloudburstmc.math.vector.*;
import org.geysermc.mcprotocollib.network.Session;
import org.geysermc.mcprotocollib.network.event.session.*;
import org.geysermc.mcprotocollib.network.factory.ClientNetworkSessionFactory;
import org.geysermc.mcprotocollib.network.packet.Packet;
import org.geysermc.mcprotocollib.protocol.MinecraftProtocol;
import org.geysermc.mcprotocollib.protocol.data.game.ResourcePackStatus;
import org.geysermc.mcprotocollib.protocol.data.game.entity.object.Direction;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.*;
import org.geysermc.mcprotocollib.protocol.data.game.entity.type.*;
import org.geysermc.mcprotocollib.protocol.data.game.inventory.*;
import org.geysermc.mcprotocollib.protocol.packet.common.clientbound.*;
import org.geysermc.mcprotocollib.protocol.packet.common.serverbound.*;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.*;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.*;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.player.*;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.inventory.*;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.*;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.inventory.*;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.level.*;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.*;

/** A pretend Java player for testing on this Mac. Reads orders, one per line, from a file. */
public class Bot {
    static volatile int me, window = -1, state; static final Map<Integer, String> seen = new ConcurrentHashMap<>();
    static int find(String type) { return seen.entrySet().stream().filter(e -> e.getValue().equals(type)).mapToInt(Map.Entry::getKey).max().orElse(-1); }
    public static void main(String[] a) throws Exception {
        boolean pack = !a[1].equals("nopack");
        var s = ClientNetworkSessionFactory.factory().setAddress("127.0.0.1", 25565).setProtocol(new MinecraftProtocol(a[0])).create();
        s.addListener(new SessionAdapter() {
            @Override public void packetReceived(Session x, Packet p) {
                if (p instanceof ClientboundLoginPacket l) { me = l.getEntityId(); x.send(ServerboundPlayerLoadedPacket.INSTANCE); x.send(new org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.ServerboundClientCommandPacket(org.geysermc.mcprotocollib.protocol.data.game.ClientCommand.PERFORM_RESPAWN)); System.out.println("joined"); }
                else if (p instanceof ClientboundPlayerPositionPacket q) { Vector3d v = q.getPosition(); x.send(new ServerboundAcceptTeleportationPacket(q.getId(), v.getX(), v.getY(), v.getZ(), q.getYRot(), q.getXRot())); }
                else if (p instanceof ClientboundResourcePackPushPacket r) for (ResourcePackStatus t : pack ? List.of(ResourcePackStatus.ACCEPTED, ResourcePackStatus.DOWNLOADED, ResourcePackStatus.SUCCESSFULLY_LOADED) : List.of(ResourcePackStatus.DECLINED)) x.send(new ServerboundResourcePackPacket(r.getId(), t));
                else if (p instanceof ClientboundAddEntityPacket e) seen.put(e.getEntityId(), String.valueOf(e.getType()).replaceAll(".*[:.]", "").replaceAll("[^A-Za-z_]", "").toLowerCase());
                else if (p instanceof ClientboundRemoveEntitiesPacket e) for (int i : e.getEntityIds()) seen.remove(i);
                else if (p instanceof ClientboundOpenScreenPacket o) { window = o.getContainerId(); System.out.println("window open: " + o.getTitle()); }
                else if (p instanceof org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.title.ClientboundSetActionBarTextPacket t) System.out.println("bar: " + String.valueOf(t.getText()).replaceAll(".*?content='(.*?)', children.*", "$1"));
                else if (p instanceof org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.level.ClientboundBlockUpdatePacket u) System.out.println("block " + System.currentTimeMillis() % 1000000 + " " + u.getEntry());
                else if (p instanceof org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.level.ClientboundLevelParticlesPacket q) System.out.println("spark " + String.format("%.1f %.1f %.1f ", q.getX(), q.getY(), q.getZ()) + q.getParticle().getType());
                else if (p instanceof ClientboundContainerSetContentPacket c) state = c.getStateId();
            }
            @Override public void disconnected(DisconnectedEvent e) { System.out.println("disconnected: " + e.getReason() + (e.getCause() == null ? "" : " " + e.getCause())); System.exit(0); }
        });
        s.connect(true);
        Path f = Path.of(a[2]); int done = 0;
        while (true) {
            List<String> l = Files.exists(f) ? Files.readAllLines(f) : List.of();
            for (; done < l.size(); done++) {
                String[] w = l.get(done).split(" ");
                switch (w[0]) {
                    case "sprint" -> s.send(new ServerboundPlayerCommandPacket(me, w[1].equals("on") ? PlayerState.START_SPRINTING : PlayerState.STOP_SPRINTING));
                    case "hit" -> { System.out.println("hitting " + w[1] + " " + find(w[1])); s.send(new ServerboundAttackPacket(find(w[1]))); }
                    case "pet" -> s.send(new ServerboundInteractPacket(find(w[1]), Hand.MAIN_HAND, Vector3d.from(0, .4, 0), false));
                    case "open" -> s.send(new ServerboundUseItemOnPacket(Vector3i.from(Integer.parseInt(w[1]), Integer.parseInt(w[2]), Integer.parseInt(w[3])), Direction.UP, Hand.MAIN_HAND, .5f, 1, .5f, false, false, done + 1));
                    case "take" -> { for (int i = 0; i < 27; i++) s.send(new ServerboundContainerClickPacket(window, state, i, ContainerActionType.SHIFT_CLICK_ITEM, ShiftClickItemAction.LEFT_CLICK, null, Map.of())); }
                    case "close" -> s.send(new ServerboundContainerClosePacket(window));
                    case "seen" -> { Map<String, Integer> n = new TreeMap<>(); seen.values().forEach(t -> n.merge(t, 1, Integer::sum)); System.out.println("sees " + n); }
                    case "quit" -> { s.disconnect("bye"); return; }
                }
            }
            Thread.sleep(50);
        }
    }
}
