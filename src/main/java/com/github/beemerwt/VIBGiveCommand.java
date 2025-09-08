package com.github.beemerwt;

import java.util.*;
import java.util.stream.Collectors;

import io.papermc.paper.datacomponent.item.CustomModelData;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.jetbrains.annotations.Unmodifiable;

public final class VIBGiveCommand implements TabExecutor {
    private final VillagerInABucketPlugin plugin;

    // Map variant names -> CMD ints (keep in sync with your Geyser registrations)
    private static final Map<String, Integer> VARIANT_TO_CMD;
    static {
        Map<String, Integer> m = new LinkedHashMap<>();
        m.put("plains", 101);
        m.put("desert", 102);
        m.put("savanna", 103);
        m.put("snow", 104);
        m.put("swamp", 105);
        m.put("zombie_villager", 106);
        m.put("zombie", 106);            // alias
        m.put("wandering_trader", 107);
        m.put("trader", 107);            // alias
        VARIANT_TO_CMD = Collections.unmodifiableMap(m);
    }

    public VIBGiveCommand(VillagerInABucketPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("vib.give")) {
            sender.sendMessage("You do not have permission.");
            return true;
        }

        if (args.length < 1 || args.length > 3) {
            sender.sendMessage("Usage: /" + label + " <variant|cmd> [player] [amount]");
            return true;
        }

        // Parse variant or numeric CMD
        Integer cmd = parseCmd(args[0]);
        if (cmd == null) {
            sender.sendMessage("Unknown variant or number: " + args[0]);
            return true;
        }

        // Resolve player target
        Player target;
        if (args.length >= 2) {
            target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage("Player not found: " + args[1]);
                return true;
            }
        } else {
            if (!(sender instanceof Player)) {
                sender.sendMessage("From console, specify a player: /" + label + " <variant|cmd> <player> [amount]");
                return true;
            }
            target = (Player) sender;
        }

        // Amount (default 1)
        int amount = 1;
        if (args.length == 3) {
            try {
                amount = Math.max(1, Integer.parseInt(args[2]));
            } catch (NumberFormatException ignored) {
                sender.sendMessage("Invalid amount: " + args[2]);
                return true;
            }
        }

        // Create the bucket item(s)
        ItemStack stack = createBucket(cmd, args[0], amount);
        Map<Integer, ItemStack> leftovers = target.getInventory().addItem(stack);
        if (!leftovers.isEmpty()) {
            // Drop leftovers at feet
            leftovers.values().forEach(item -> target.getWorld().dropItemNaturally(target.getLocation(), item));
        }

        sender.sendMessage("Gave " + target.getName() + " " + amount + " bucket(s) with CMD " + cmd + ".");
        return true;
    }

    private static Integer parseCmd(String token) {
        // numeric?
        try {
            return Integer.parseInt(token);
        } catch (NumberFormatException ignored) {
            // fall through
        }
        // named variant?
        Integer byName = VARIANT_TO_CMD.get(token.toLowerCase(Locale.ROOT));
        return byName;
    }

    private static ItemStack createBucket(int cmd, String label, int amount) {
        ItemStack stack = new ItemStack(Material.BUCKET, Math.min(64, amount));
        ItemMeta meta = stack.getItemMeta();

        CustomModelDataComponent comp = meta.getCustomModelDataComponent(); // snapshot
        comp.setFloats(List.of((float)cmd));
        comp.setStrings(List.of(label));
        meta.setCustomModelDataComponent(comp);

        // COMPAT: legacy int (deprecated since 1.21.5 but still valid)
        // Integer legacy = cmd;
        // meta.setCustomModelData(legacy);

        // Optional: set a display name for visibility
        meta.displayName(Component.text("Villager Bucket (" + label + ")"));

        stack.setItemMeta(meta);

        // If you ALSO want to attach the new components data for strings/floats,
        // you can do it here if your API exposes it. Not required for Geyser mapping.
        return stack;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String p = args[0].toLowerCase(Locale.ROOT);
            List<String> all = new ArrayList<>(VARIANT_TO_CMD.keySet());
            all.addAll(Arrays.asList("101","102","103","104","105","106","107"));
            return all.stream().filter(s -> s.startsWith(p)).collect(Collectors.toList());
        }
        if (args.length == 2) {
            String p = args[1].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(p))
                    .collect(Collectors.toList());
        }
        if (args.length == 3) {
            return Arrays.asList("1","2","4","8","16","32","64").stream()
                    .filter(s -> s.startsWith(args[2]))
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }
}
