import java.util.Set;
import org.geysermc.event.subscribe.Subscribe;
import org.geysermc.geyser.api.entity.custom.CustomEntityDefinition;
import org.geysermc.geyser.api.entity.data.GeyserEntityDataTypes;
import org.geysermc.geyser.api.event.java.ServerSpawnEntityEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineEntitiesEvent;
import org.geysermc.geyser.api.extension.Extension;
import org.geysermc.geyser.api.util.Identifier;

/** Shows Bedrock players the Moonling's own body instead of a fox. */
public class MoonlingExtension implements Extension {
    private final CustomEntityDefinition moonling = CustomEntityDefinition.of(Identifier.of("moonling:moonling"));

    @Subscribe
    public void onDefine(GeyserDefineEntitiesEvent event) {
        event.register(moonling);
        logger().info("Moonling body registered");
    }

    @Subscribe
    public void onSpawn(ServerSpawnEntityEvent event) {
        // The Paper plugin lists the UUIDs that are Moonlings here; every other fox is left alone.
        if (System.getProperties().get("moonling.ids") instanceof Set<?> ids && ids.contains(event.uuid())) {
            event.definition(moonling);
            event.preSpawnConsumer(entity -> entity.override(GeyserEntityDataTypes.SCALE, 1.0f));
            logger().info("Showing the Moonling to a Bedrock player");
        }
    }
}
