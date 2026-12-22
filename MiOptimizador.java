package mio;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

public class MiOptimizador implements ClientModInitializer {
    private List<String> avisos;
    private boolean toastMostrado;
    private Runnable restaurar;

    @Override
    public void onInitializeClient() {
        avisos = Detector.revisar();
        try {
            Files.write(FabricLoader.getInstance().getConfigDir().resolve("mioptimizador-reporte.txt"), avisos);
        } catch (IOException e) {
            System.err.println("No se pudo guardar el reporte: " + e.getMessage());
        }

        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof TitleScreen && !toastMostrado && !avisos.isEmpty()) {
                toastMostrado = true;
                SystemToast.add(client.getToastManager(), SystemToast.Type.PERIODIC_NOTIFICATION,
                        Text.literal("MiOptimizador: " + avisos.size() + " aviso(s)"),
                        Text.literal("Entra a un mundo para verlos"));
            }
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(() -> {
            if (client.player == null) return;
            for (String aviso : avisos)
                client.player.sendMessage(Text.literal("[MiOptimizador] " + aviso), false);
        }));

        KeyBinding tecla = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Modo FPS", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, "MiOptimizador"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (tecla.wasPressed()) alternar(client);
        });
    }

    private void alternar(MinecraftClient client) {
        GameOptions o = client.options;
        boolean activar = restaurar == null;
        if (activar) {
            int vista = o.getViewDistance().getValue();
            int simulacion = o.getSimulationDistance().getValue();
            ParticlesMode particulas = o.getParticles().getValue();
            boolean sombras = o.getEntityShadows().getValue();
            int bioma = o.getBiomeBlendRadius().getValue();
            CloudRenderMode nubes = o.getCloudRenderMode().getValue();
            restaurar = () -> {
                o.getViewDistance().setValue(vista);
                o.getSimulationDistance().setValue(simulacion);
                o.getParticles().setValue(particulas);
                o.getEntityShadows().setValue(sombras);
                o.getBiomeBlendRadius().setValue(bioma);
                o.getCloudRenderMode().setValue(nubes);
            };
            o.getViewDistance().setValue(Math.min(vista, 8));
            o.getSimulationDistance().setValue(Math.min(simulacion, 5));
            o.getParticles().setValue(ParticlesMode.MINIMAL);
            o.getEntityShadows().setValue(false);
            o.getBiomeBlendRadius().setValue(0);
            o.getCloudRenderMode().setValue(CloudRenderMode.OFF);
        } else {
            restaurar.run();
            restaurar = null;
        }
        o.write();
        if (client.player != null)
            client.player.sendMessage(Text.literal("Modo FPS: " + (activar ? "ACTIVADO" : "desactivado")), true);
    }
}
