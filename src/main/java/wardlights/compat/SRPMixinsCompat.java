package wardlights.compat;

import java.util.List;
import java.util.Map;

import srpmixins.config.ConfigHandler;

/**
 * Reads SRPMixins' adaptation config (its overhaul of Living/Sentient Armor
 * adaptation). Only call this when SRPMixins is installed (check
 * {@code Loader.isModLoaded} first), or its classes won't be there.
 */
public final class SRPMixinsCompat {

    private SRPMixinsCompat() {
    }

    /** Fire Multiplier Dmg Types, as SRPMixins parsed them. */
    public static List<String> getFireTypes() {
        return ConfigHandler.tweaks.adaptation.fireMultiDmgTypes;
    }

    /** Burning Adaptation Effectiveness. */
    public static double getBurningEffectiveness() {
        return ConfigHandler.tweaks.adaptation.burningAdaptationEffectiveness;
    }

    /** Adaptation Type Overrides, as SRPMixins parsed them (from -> to). */
    public static Map<String, String> getTypeOverrides() {
        return ConfigHandler.tweaks.adaptation.adaptationTypeOverrides;
    }

    /** Fix Blacklist Check: player and mob names are only checked against the Mobs list. */
    public static boolean isBlacklistCheckFixed() {
        return ConfigHandler.fixes.adaptation.fixBlacklistCheck;
    }
}
