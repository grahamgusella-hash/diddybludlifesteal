package com.example.diddybludpaper;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.HashSet;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Reversible, server-only Life SMP Christmas theme. No money, heart totals,
 * auction, shop or rank data is changed by this feature.
 */
public final class ChristmasSeason implements Listener {
    private final JavaPlugin plugin;
    private final File file;
    private final YamlConfiguration settings;
    private final Set<UUID> snowHidden = new HashSet<>();
    private boolean enabled;
    private boolean snowEnabled;

    public ChristmasSeason(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "christmas.yml");
        this.settings = YamlConfiguration.loadConfiguration(file);
        this.enabled = settings.getBoolean("enabled", true);
        this.snowEnabled = settings.getBoolean("snow-particles", true);
        settings.set("enabled", enabled);
        settings.set("snow-particles", snowEnabled);
        save();
        Bukkit.getPluginManager().registerEvents(this, plugin);
        Bukkit.getScheduler().runTaskTimer(plugin, this::snowTick, 60L, 80L);
    }

    public boolean enabled() { return enabled; }

    public void save() {
        try {
            settings.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Unable to save christmas.yml: " + ex.getMessage());
        }
    }

    private void snowTick() {
        if (!enabled || !snowEnabled) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!snowHidden.contains(player.getUniqueId())) {
                player.spawnParticle(Particle.SNOWFLAKE, player.getLocation().clone().add(0, 3.2, 0),
                    9, 3.5, 2.4, 3.5, 0.02);
            }
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!enabled) return;
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline() || !enabled) return;
            player.sendMessage("§c§l❄ Life SMP §a§lChristmas Edition §f❄");
            player.sendMessage("§7Merry Christmas! §a/christmas §7opens the holiday menu.");
        }, 20L);
    }

    public boolean command(CommandSender sender, String[] args) {
        String option = args.length == 0 ? "menu" : args[0].toLowerCase(Locale.ROOT);
        if (option.equals("status")) {
            sender.sendMessage("§aLife SMP Christmas: " + (enabled ? "§aON" : "§cOFF")
                + "§7, snowfall: " + (snowEnabled ? "§aON" : "§cOFF"));
            return true;
        }
        if (option.equals("on") || option.equals("off")) {
            if (!sender.hasPermission("diddyblud.admin")) {
                sender.sendMessage("§cOnly admins can change Christmas mode.");
                return true;
            }
            enabled = option.equals("on");
            settings.set("enabled", enabled);
            save();
            sender.sendMessage("§aLife SMP Christmas mode is now " + (enabled ? "ON." : "OFF."));
            return true;
        }
        if (option.equals("reload")) {
            if (!sender.hasPermission("diddyblud.admin")) {
                sender.sendMessage("§cOnly admins can reload Christmas settings.");
                return true;
            }
            YamlConfiguration reloaded = YamlConfiguration.loadConfiguration(file);
            enabled = reloaded.getBoolean("enabled", true);
            snowEnabled = reloaded.getBoolean("snow-particles", true);
            sender.sendMessage("§aChristmas settings reloaded.");
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Player-only commands: /christmas or /christmas present.");
            return true;
        }
        if (option.equals("snow")) {
            if (snowHidden.remove(player.getUniqueId())) {
                player.sendMessage("§aLocal snowflake particles enabled.");
            } else {
                snowHidden.add(player.getUniqueId());
                player.sendMessage("§eLocal snowflake particles hidden.");
            }
            return true;
        }
        if (option.equals("present") || option.equals("gift")) {
            claimPresent(player);
            return true;
        }
        if (option.equals("menu")) {
            openMenu(player);
            return true;
        }
        player.sendMessage("§eUse /christmas, /christmas present, /christmas snow or /christmas status.");
        if (player.hasPermission("diddyblud.admin")) {
            player.sendMessage("§7Admins: /christmas on, /christmas off, /christmas reload");
        }
        return true;
    }

    private static final class HolidayMenu implements InventoryHolder {
        private Inventory inventory;
        @Override public Inventory getInventory() { return inventory; }
    }

    private static ItemStack icon(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (lore.length > 0) meta.setLore(List.of(lore));
            item.setItemMeta(meta);
        }
        return item;
    }

    private void openMenu(Player player) {
        HolidayMenu holder = new HolidayMenu();
        Inventory inventory = Bukkit.createInventory(holder, 27, "§c❄ §aLife SMP Christmas §c❄");
        holder.inventory = inventory;
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (slot < 9 || slot >= 18) {
                inventory.setItem(slot, icon(slot % 2 == 0 ? Material.RED_STAINED_GLASS_PANE
                    : Material.GREEN_STAINED_GLASS_PANE, "§c❄ §aChristmas §c❄"));
            }
        }
        inventory.setItem(11, icon(Material.BELL, "§eChristmas Edition",
            "§7Life SMP server-side winter theme",
            "§7Hearts, money, ranks and shops are unchanged"));
        inventory.setItem(13, icon(Material.CHEST, "§aClaim daily present!",
            "§7One festive present per player per UTC day",
            "§eClick to receive a small gift"));
        inventory.setItem(15, icon(Material.SNOWBALL, "§bToggle my snowfall",
            "§7Snowflakes are purely cosmetic"));
        inventory.setItem(22, icon(Material.SPRUCE_SAPLING, "§aMerry Christmas!",
            "§7Play with your friends on Life SMP"));
        player.openInventory(inventory);
    }

    @EventHandler
    public void onHolidayClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof HolidayMenu)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        if (event.getRawSlot() == 13) {
            claimPresent(player);
            player.closeInventory();
        } else if (event.getRawSlot() == 15) {
            command(player, new String[] { "snow" });
            player.closeInventory();
        }
    }

    @EventHandler
    public void onHolidayDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof HolidayMenu) event.setCancelled(true);
    }

    private void claimPresent(Player player) {
        if (!enabled) {
            player.sendMessage("§cThe Christmas event is currently disabled.");
            return;
        }
        String path = "last-present." + player.getUniqueId();
        long today = LocalDate.now(ZoneOffset.UTC).toEpochDay();
        if (settings.getLong(path, -1) >= today) {
            player.sendMessage("§eYou already claimed today's gift. Come back tomorrow!");
            return;
        }
        settings.set(path, today);
        save();
        int choice = ThreadLocalRandom.current().nextInt(4);
        ItemStack gift = switch (choice) {
            case 0 -> icon(Material.COOKIE, "§6Christmas Cookies");
            case 1 -> icon(Material.PUMPKIN_PIE, "§6Christmas Pie");
            case 2 -> icon(Material.SNOWBALL, "§bSnowball Pack");
            default -> icon(Material.EMERALD, "§aChristmas Emerald");
        };
        gift.setAmount(choice == 0 ? 12 : choice == 1 ? 4 : choice == 2 ? 16 : 2);
        var leftover = player.getInventory().addItem(gift);
        for (ItemStack remaining : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), remaining);
        }
        player.sendMessage("§a§lPresent claimed! §fYou received §e" + gift.getAmount()
            + "x " + gift.getItemMeta().getDisplayName() + "§f.");
    }
}