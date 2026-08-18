package ir.naiolix.networkcore.util.builder;

import ir.naiolix.networkcore.util.compat.LegacyText;
import ir.naiolix.networkcore.util.compat.MaterialCompat;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class ItemBuilder {

    private final ItemStack item;
    private final List<String> lore;

    private ItemBuilder(ItemStack item) {
        this.item = item == null ? new ItemStack(Material.STONE) : item.clone();
        this.lore = new ArrayList<>();
    }

    public static ItemBuilder of(Material material) {
        return new ItemBuilder(new ItemStack(material == null ? Material.STONE : material));
    }

    public static ItemBuilder of(ItemStack item) {
        return new ItemBuilder(item);
    }

    public static ItemBuilder of(String materialName) {
        return new ItemBuilder(MaterialCompat.item(materialName));
    }

    public ItemBuilder name(String name) {
        ItemMeta meta = this.item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(LegacyText.miniMessage(name));
            this.item.setItemMeta(meta);
        }

        return this;
    }

    public ItemBuilder lore(String line) {
        this.lore.add(LegacyText.miniMessage(line));
        return this;
    }

    public ItemBuilder amount(int amount) {
        this.item.setAmount(Math.max(1, Math.min(64, amount)));
        return this;
    }

    public ItemStack build() {
        ItemStack result = this.item.clone();
        ItemMeta meta = result.getItemMeta();

        if (meta != null) {
            meta.setLore(new ArrayList<>(this.lore));
            meta.addItemFlags(ItemFlag.values());
            result.setItemMeta(meta);
        }

        return result;
    }
}
