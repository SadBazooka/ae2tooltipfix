package net.sadbazooka.ae2tooltipfix;

import net.neoforged.fml.common.Mod;

/**
 * Entry point for the AE2 Tooltip Fix mod.
 *
 * <p>All behaviour lives in {@code net.sadbazooka.ae2tooltipfix.mixin.TooltipProvidersMixin};
 * this class exists only so NeoForge has a {@code @Mod} target for the mod id.
 */
@Mod(AE2TooltipFix.MOD_ID)
public final class AE2TooltipFix {
    public static final String MOD_ID = "ae2tooltipfix";

    public AE2TooltipFix() {
        // No initialization required — the fix is applied entirely via mixin at class load.
    }
}
