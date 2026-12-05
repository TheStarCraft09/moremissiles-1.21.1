package dev.lumareth.moremissiles.compat.aeroengine.mixin;

import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Applies the AeroEngine mixins only when AeroEngine is installed, so the game starts cleanly without it.
 */
public class AeroEngineMixinPlugin implements IMixinConfigPlugin {
    private static final String AERO_ENGINE_MOD_ID = "aeroengineering";

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        // ModList isn't ready this early, but the loader's loading mod list is
        return LoadingModList.get().getModFileById(AERO_ENGINE_MOD_ID) != null;
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
