package ir.naiolix.networkcore.util.builder;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class ItemBuilder {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private final ItemStack item;
    private final List<Component> lore;

    private ItemBuilder(Material material) {
        this.item = new ItemStack(material);
        this.lore = new ArrayList<>();
    }

    public static ItemBuilder of(Material material) {
        return new ItemBuilder(material == null ? Material.STONE : material);
    }

    public ItemBuilder name(String name) {
        ItemMeta meta = this.item.getItemMeta();
        Component component = MINI_MESSAGE.deserialize(name)
            .decoration(TextDecoration.ITALIC, false);
        meta.displayName(component);
        this.item.setItemMeta(meta);
        return this;
    }

    public ItemBuilder lore(String line) {
        Component component = MINI_MESSAGE.deserialize(line)
            .decoration(TextDecoration.ITALIC, false);
        this.lore.add(component);
        return this;
    }

    public ItemBuilder amount(int amount) {
        this.item.setAmount(Math.max(1, Math.min(64, amount)));
        return this;
    }

    public ItemStack build() {
        ItemStack result = this.item.clone();
        ItemMeta meta = result.getItemMeta();
        meta.lore(List.copyOf(this.lore));
        meta.addItemFlags(ItemFlag.values());
        result.setItemMeta(meta);
        return result;
    }
}
