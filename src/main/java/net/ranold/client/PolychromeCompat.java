package net.ranold.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import net.minecraft.world.item.ItemStack;
import net.ranold.torchlit;

// Polychrome's public api by reflection, nothing linked. item lights in menus take its colors.
// must match net.ranold.polychrome.api.PolychromeApi
public final class PolychromeCompat {

    private static final String API_CLASS = "net.ranold.polychrome.api.PolychromeApi";

    private static final MethodHandle ENABLED;
    private static final MethodHandle ITEM_COLOR;

    static {
        MethodHandle enabled = null;
        MethodHandle itemColor = null;
        try {
            Class<?> api = Class.forName(API_CLASS);
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            enabled = lookup.findStatic(api, "enabled", MethodType.methodType(boolean.class));
            itemColor = lookup.findStatic(api, "itemColor", MethodType.methodType(int.class, ItemStack.class));
            torchlit.LOGGER.info("Polychrome found; item light in menus will be colored");
        } catch (ClassNotFoundException e) {
        } catch (Throwable t) {
            torchlit.LOGGER.warn("Polychrome is present but its api could not be resolved; item light in menus stays white", t);
            enabled = null;
            itemColor = null;
        }
        ENABLED = enabled;
        ITEM_COLOR = itemColor;
    }

    private PolychromeCompat() {
    }

    public static boolean isAvailable() {
        return ITEM_COLOR != null;
    }

    // 0xRRGGBB, white without Polychrome or with its colors off
    public static int itemColor(ItemStack stack) {
        if (ITEM_COLOR == null) {
            return DarknessField.WHITE;
        }
        try {
            if (!(boolean) ENABLED.invokeExact()) {
                return DarknessField.WHITE;
            }
            return (int) ITEM_COLOR.invokeExact(stack) & DarknessField.WHITE;
        } catch (Throwable t) {
            return DarknessField.WHITE;
        }
    }
}
