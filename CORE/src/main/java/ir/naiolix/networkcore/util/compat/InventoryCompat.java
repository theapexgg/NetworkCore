package ir.naiolix.networkcore.util.compat;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.lang.reflect.Method;

public final class InventoryCompat {

    private InventoryCompat() {
    }

    public static ItemStack[] storageContents(PlayerInventory inventory) {
        return inventory.getContents();
    }

    public static void storageContents(PlayerInventory inventory, ItemStack[] contents) {
        inventory.setContents(contents);
    }

    public static ItemStack mainHand(PlayerInventory inventory) {
        return inventory.getItemInHand();
    }

    public static void mainHand(PlayerInventory inventory, ItemStack item) {
        inventory.setItemInHand(item);
    }

    public static ItemStack[] extraContents(PlayerInventory inventory) {
        try {
            Method method = inventory.getClass().getMethod("getExtraContents");
            Object value = method.invoke(inventory);
            if (value instanceof ItemStack[] items) {
                return items;
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }

        return new ItemStack[0];
    }

    public static void extraContents(PlayerInventory inventory, ItemStack[] contents) {
        try {
            Method method = inventory.getClass().getMethod("setExtraContents", ItemStack[].class);
            method.invoke(inventory, (Object) contents);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
    }
}
