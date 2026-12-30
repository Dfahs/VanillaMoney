package ru.vanillahunt.eco;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.UUID;

public class VanillaEconomy extends JavaPlugin {
    private final MiniMessage mm = MiniMessage.miniMessage();
    private File dataFile;
    private YamlConfiguration data;
    private final DecimalFormat df = new DecimalFormat("#,###");

    @Override
    public void onEnable() {
        if (!getDataFolder().exists()) getDataFolder().mkdirs();
        dataFile = new File(getDataFolder(), "balances.yml");
        if (!dataFile.exists()) {
            try { dataFile.createNewFile(); } catch (IOException ignored) {}
        }
        data = YamlConfiguration.loadConfiguration(dataFile);

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new EcoExpansion(this).register();
        }
    }

    public long getKrona(UUID uuid) { return data.getLong(uuid + ".krona", 0L); }
    public void setKrona(UUID uuid, long amount) { data.set(uuid + ".krona", Math.max(0, amount)); saveData(); }
    public long getCrystals(UUID uuid) { return data.getLong(uuid + ".crystals", 0L); }
    public void setCrystals(UUID uuid, long amount) { data.set(uuid + ".crystals", Math.max(0, amount)); saveData(); }

    private void saveData() {
        try { data.save(dataFile); } catch (IOException ignored) {}
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        String name = cmd.getName().toLowerCase();

        if (name.equals("bal")) {
            if (!(sender instanceof Player p)) return true;
            p.sendMessage(mm.deserialize("<gold>▎ <white>Ваш баланс: <yellow>" + df.format(getKrona(p.getUniqueId())) + " ⛃"));
            return true;
        }

        if (name.equals("crystals")) {
            if (!(sender instanceof Player p)) return true;
            p.sendMessage(mm.deserialize("<gold>▎ <white>Ваши кристаллы: <aqua>" + df.format(getCrystals(p.getUniqueId())) + " ❖"));
            return true;
        }

        if (name.equals("pay")) {
            if (!(sender instanceof Player p)) return true;
            if (args.length < 2) {
                p.sendMessage(mm.deserialize("<red>Использование: /pay <игрок> <сумма>"));
                return true;
            }
            Player target = Bukkit.getPlayer(args[0]);
            if (target == null || target.equals(p)) {
                p.sendMessage(mm.deserialize("<red>Игрок не в сети или указан неверно!"));
                return true;
            }
            long amount;
            try { amount = Long.parseLong(args[1]); } catch (NumberFormatException e) {
                p.sendMessage(mm.deserialize("<red>Укажите целое число!"));
                return true;
            }
            if (amount <= 0 || getKrona(p.getUniqueId()) < amount) {
                p.sendMessage(mm.deserialize("<red>Недостаточно Крон для перевода!"));
                return true;
            }
            setKrona(p.getUniqueId(), getKrona(p.getUniqueId()) - amount);
            setKrona(target.getUniqueId(), getKrona(target.getUniqueId()) + amount);
            p.sendMessage(mm.deserialize("<green>Вы перевели <yellow>" + df.format(amount) + " ⛃ <green>игроку <white>" + target.getName()));
            target.sendMessage(mm.deserialize("<green>Игрок <white>" + p.getName() + " <green>перевёл вам <yellow>" + df.format(amount) + " ⛃"));
            return true;
        }

        if (name.equals("eco")) {
            if (!sender.hasPermission("vanillaeco.admin")) {
                sender.sendMessage(mm.deserialize("<red>Нет прав!"));
                return true;
            }
            if (args.length < 4) {
                sender.sendMessage(mm.deserialize("<red>Использование: /eco <krona|crystals> <give|take|set> <игрок> <сумма>"));
                return true;
            }
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[2]);
            UUID uuid = target.getUniqueId();
            long amount;
            try { amount = Long.parseLong(args[3]); } catch (NumberFormatException e) {
                sender.sendMessage(mm.deserialize("<red>Неверная сумма!"));
                return true;
            }
            boolean isKrona = args[0].equalsIgnoreCase("krona");
            long cur = isKrona ? getKrona(uuid) : getCrystals(uuid);
            long next = switch (args[1].toLowerCase()) {
                case "give" -> cur + amount;
                case "take" -> cur - amount;
                case "set" -> amount;
                default -> cur;
            };
            if (isKrona) setKrona(uuid, next); else setCrystals(uuid, next);
            sender.sendMessage(mm.deserialize("<green>Баланс обновлён! Текущее значение: <yellow>" + df.format(next)));
            return true;
        }
        return true;
    }

    private static class EcoExpansion extends PlaceholderExpansion {
        private final VanillaEconomy plugin;
        public EcoExpansion(VanillaEconomy plugin) { this.plugin = plugin; }
        @Override public @NotNull String getIdentifier() { return "vanillaeco"; }
        @Override public @NotNull String getAuthor() { return "VanillaHunt"; }
        @Override public @NotNull String getVersion() { return "1.0"; }
        @Override public boolean persist() { return true; }
        @Override
        public String onRequest(OfflinePlayer p, @NotNull String params) {
            if (p == null) return "0";
            if (params.equalsIgnoreCase("krona")) return plugin.df.format(plugin.getKrona(p.getUniqueId()));
            if (params.equalsIgnoreCase("crystals")) return plugin.df.format(plugin.getCrystals(p.getUniqueId()));
            return null;
        }
    }
}
