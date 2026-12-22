package mio;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.fabricmc.loader.api.metadata.ModMetadata;
import java.util.*;

public final class Detector {
    private static final String[][] CONFLICTOS = {
        {"optifabric", "sodium"}, {"optifabric", "iris"}, {"optifabric", "indium"},
        {"canvas", "sodium"}, {"canvas", "iris"},
        {"vulkanmod", "sodium"}, {"vulkanmod", "iris"},
        {"phosphor", "starlight"}
    };

    public static List<String> revisar() {
        FabricLoader loader = FabricLoader.getInstance();
        List<String> avisos = new ArrayList<>();

        for (String[] par : CONFLICTOS) {
            if (loader.isModLoaded(par[0]) && loader.isModLoaded(par[1]))
                avisos.add("CONFLICTO: " + par[0] + " con " + par[1] + ". Deja solo uno.");
        }

        Set<String> usados = new HashSet<>();
        for (ModContainer mod : loader.getAllMods()) {
            for (ModDependency dep : mod.getMetadata().getDependencies()) {
                ModDependency.Kind kind = dep.getKind();
                Optional<ModContainer> otro = loader.getModContainer(dep.getModId());
                if (otro.isEmpty()) continue;
                if (kind.isPositive()) {
                    usados.add(otro.get().getMetadata().getId());
                } else if (dep.matches(otro.get().getMetadata().getVersion())) {
                    avisos.add("CONFLICTO declarado: " + mod.getMetadata().getName()
                            + " con " + otro.get().getMetadata().getName());
                }
            }
        }

        // Librerias que ningun mod pide: probablemente sobran
        for (ModContainer mod : loader.getAllMods()) {
            ModMetadata meta = mod.getMetadata();
            if (mod.getContainingMod().isPresent() || meta.getId().equals("fabric-api")) continue;
            boolean libreria = esLibreria(meta);
            if (libreria && !usados.contains(meta.getId()))
                avisos.add("POSIBLE SOBRANTE: " + meta.getName() + " es una libreria que nadie pide.");
        }

        if (loader.isModLoaded("sodium") && !loader.isModLoaded("indium"))
            avisos.add("AVISO: con Sodium en 1.20.1 suele hacer falta Indium.");
        if (!loader.isModLoaded("sodium") && !loader.isModLoaded("optifabric"))
            avisos.add("CONSEJO: instala Sodium para ganar muchos FPS.");
        return avisos;
    }

    // Mod Menu marca las librerias con "modmenu": { "badges": ["library"] }
    private static boolean esLibreria(ModMetadata meta) {
        CustomValue modmenu = meta.getCustomValue("modmenu");
        if (modmenu == null || modmenu.getType() != CustomValue.CvType.OBJECT) return false;
        CustomValue lista = modmenu.getAsObject().get("badges");
        if (lista == null || lista.getType() != CustomValue.CvType.ARRAY) return false;
        for (CustomValue v : lista.getAsArray())
            if (v.getType() == CustomValue.CvType.STRING && v.getAsString().equals("library")) return true;
        return false;
    }
}
