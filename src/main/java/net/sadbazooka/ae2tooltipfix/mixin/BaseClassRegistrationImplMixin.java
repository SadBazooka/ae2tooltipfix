package net.sadbazooka.ae2tooltipfix.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Dedupes AE2's tooltip base-class list so each fixed provider id (ae2:power_storage,
 * ae2:grid_node, ae2:debug, ...) is only registered once.
 *
 * <p>AE2's {@code TooltipProviders} iterates every entry returned by
 * {@code BaseClassRegistrationImpl.getBaseClasses()} and registers the <em>same fixed</em> provider
 * ids ({@code ae2:power_storage}, {@code ae2:grid_node}, {@code ae2:debug}) for each entry's
 * block-entity class "and sub-classes" — the id does not vary by class. Jade dedupes providers by id
 * globally, so as soon as a second mod (e.g. ModularBees' {@code TileAENetworkHost}, which is NOT an
 * {@code AEBaseBlockEntity} subclass — it only implements {@code IGridConnectedBlockEntity}) adds its
 * own base class, two providers share {@code ae2:power_storage} and Jade keeps one nondeterministically
 * per launch. The real AE machines (all {@code appeng.*} subclasses of {@code AEBaseBlockEntity}) only
 * get their "Stored: X AE" line on launches where Jade happens to keep AE2's own entry.
 *
 * <p>We modify {@code getBaseClasses()}'s return value to keep only AE2's own base-class entries
 * (block-entity class in the {@code appeng.} package) and drop foreign ones. That leaves exactly one
 * provider per fixed id — the {@code AEBaseBlockEntity} entry, which already covers every real AE
 * machine — so the line renders deterministically. A foreign AE block that happens to subclass an AE2
 * base class is still covered by AE2's kept entry; one that doesn't (like the ModularBees host) simply
 * loses AE2's generic grid/power/debug tooltip lines, which it only showed ~half the time anyway.
 *
 * <p>Targeted by name with {@code remap = false} and the entry's class read reflectively via the
 * public {@code blockEntity()} record accessor, so this compiles against only NeoForge + MixinExtras
 * with no dependency on AE2. {@code @ModifyReturnValue} takes no receiver argument, avoiding the
 * strict receiver-type requirement that {@code @WrapOperation}/{@code @Redirect} impose.
 */
@Mixin(targets = "appeng.integration.modules.igtooltip.BaseClassRegistrationImpl", remap = false)
public class BaseClassRegistrationImplMixin {

    @ModifyReturnValue(method = "getBaseClasses", at = @At("RETURN"))
    private List<Object> ae2tooltipfix$dedupeBaseClasses(List<Object> baseClasses) {
        if (baseClasses == null || baseClasses.size() < 2) {
            return baseClasses;
        }

        // Keep only AE2's own base classes; foreign ones collide on AE2's fixed provider ids.
        int n = baseClasses.size();
        boolean[] isAe2 = new boolean[n];
        boolean anyAe2 = false;
        for (int i = 0; i < n; i++) {
            Class<?> c = ae2tooltipfix$blockEntityClass(baseClasses.get(i));
            isAe2[i] = c != null && c.getName().startsWith("appeng.");
            anyAe2 |= isAe2[i];
        }

        // Safety: if we can't identify AE2's canonical entry, change nothing.
        if (!anyAe2) {
            return baseClasses;
        }

        List<Object> kept = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            if (isAe2[i]) {
                kept.add(baseClasses.get(i));
            }
        }
        return kept;
    }

    /**
     * Reads the public {@code blockEntity()} record accessor on an AE2
     * {@code BaseClassRegistrationImpl.BaseClass} entry without needing its type at compile time.
     * Returns {@code null} on any failure so a surprising AE2 internal change degrades to a no-op
     * rather than a crash.
     */
    private static Class<?> ae2tooltipfix$blockEntityClass(Object baseClass) {
        if (baseClass == null) {
            return null;
        }
        try {
            Method accessor = baseClass.getClass().getMethod("blockEntity");
            Object value = accessor.invoke(baseClass);
            return (value instanceof Class<?>) ? (Class<?>) value : null;
        } catch (Throwable ignored) {
            return null;
        }
    }
}
