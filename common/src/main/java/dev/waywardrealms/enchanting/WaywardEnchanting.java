package dev.waywardrealms.enchanting;

public final class WaywardEnchanting {
    public static final String MOD_ID = "wayward_realms_enchanting";

    private WaywardEnchanting() {
    }

    public static void initialize() {
        System.getLogger(MOD_ID).log(System.Logger.Level.INFO,
                "Wayward Realms Enchanting loaded.");
    }
}
