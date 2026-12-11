package id.zombieapocalypse;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /zombieapoc  -> status, level, mode, horde, speed, types, clear, reload (+ tab completion).
 */
public final class ApocCommand implements CommandExecutor, TabCompleter {

    private static final String PERM_ADMIN = "zombieapoc.admin";
    private static final String PERM_STATUS = "zombieapoc.status";
    private static final List<String> SUBCOMMANDS =
            List.of("status", "level", "mode", "horde", "speed", "types", "clear", "reload");

    private final ZombieApocalypse plugin;

    public ApocCommand(ZombieApocalypse plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            showHelp(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);

        // zombieapoc.status hanya boleh status; selebihnya wajib zombieapoc.admin
        boolean allowed = sender.hasPermission(PERM_ADMIN)
                || (sub.equals("status") && sender.hasPermission(PERM_STATUS));
        if (!allowed) {
            plugin.send(sender, "&cKamu tidak punya izin untuk command ini.");
            return true;
        }

        switch (sub) {
            case "status" -> showStatus(sender);
            case "level" -> setLevel(sender, args);
            case "mode" -> setMode(sender, args);
            case "horde" -> horde(sender, args);
            case "speed" -> setSpeed(sender, args);
            case "types" -> showTypes(sender);
            case "clear" -> clearZombies(sender);
            case "reload" -> {
                plugin.reloadAll();
                plugin.send(sender, "&aConfig dimuat ulang.");
            }
            default -> showHelp(sender);
        }
        return true;
    }

    // ------------------------------------------------------------------
    // Subcommand
    // ------------------------------------------------------------------

    private void showHelp(CommandSender sender) {
        plugin.raw(sender, "&8==== &cZombieApocalypse &8====");
        plugin.raw(sender, "&e/zombieapoc status &7- lihat status wabah");
        if (sender.hasPermission(PERM_ADMIN)) {
            plugin.raw(sender, "&e/zombieapoc level <1-10> &7- manual: level tetap; auto: level awal");
            plugin.raw(sender, "&e/zombieapoc mode <manual|auto> &7- ganti mode level");
            plugin.raw(sender, "&e/zombieapoc horde [start|stop] &7- paksa/hentikan Blood Moon");
            plugin.raw(sender, "&e/zombieapoc speed <pengali> &7- pengali kecepatan dasar zombie baru");
            plugin.raw(sender, "&e/zombieapoc types &7- distribusi dan stat tipe");
            plugin.raw(sender, "&e/zombieapoc clear &7- hapus semua zombie milik plugin");
            plugin.raw(sender, "&e/zombieapoc reload &7- muat ulang config");
        }
    }

    private void showStatus(CommandSender sender) {
        InfectionManager infection = plugin.infection();
        plugin.raw(sender, "&8==== &cStatus Wabah Zombie &8====");
        String modeText = infection.getMode() == InfectionManager.Mode.MANUAL ? "Manual" : "Auto";
        plugin.raw(sender, "&7Mode: &f" + modeText + " &7| Level siang: &f" + infection.getDayMode().name().toLowerCase(Locale.ROOT));

        List<World> worlds = plugin.activeWorlds();
        if (worlds.isEmpty()) {
            plugin.raw(sender, "&7Tidak ada dunia aktif yang sedang dimuat.");
            return;
        }
        for (World world : worlds) {
            boolean night = infection.isNight(world);
            boolean bloodMoon = plugin.horde().isBloodMoon(world);
            plugin.raw(sender, "&6" + world.getName() + "&7: hari ke-&f" + (infection.getDay(world) + 1)
                    + " &7(" + (night ? "malam" : "siang") + ")");
            plugin.raw(sender, "  &7Level dasar: &f" + infection.getBaseLevel(world)
                    + " &7| Level sekarang: &f" + infection.getEffectiveLevel(world, night));
            plugin.raw(sender, "  &7Zombie plugin: &f" + plugin.caps().getWorldCount(world)
                    + "&7/&f" + plugin.caps().effectiveGlobalCap(world)
                    + " &7| Antrean spawn: &f" + plugin.horde().queueSize());
            plugin.raw(sender, "  &7Blood Moon: " + (bloodMoon ? "&c&lAKTIF" : "&atidak aktif"));
        }
    }

    private void setLevel(CommandSender sender, String[] args) {
        if (args.length < 2) {
            plugin.send(sender, "&cPemakaian: /zombieapoc level <1-10>");
            return;
        }
        int level;
        try {
            level = Integer.parseInt(args[1]);
        } catch (NumberFormatException ex) {
            plugin.send(sender, "&cLevel harus berupa angka 1-10.");
            return;
        }
        if (level < 1 || level > InfectionManager.MAX_LEVEL) {
            plugin.send(sender, "&cLevel harus antara 1 dan " + InfectionManager.MAX_LEVEL + ".");
            return;
        }
        plugin.infection().setLevel(level);
        if (plugin.infection().getMode() == InfectionManager.Mode.MANUAL) {
            plugin.send(sender, "&aLevel tetap (manual) diatur ke &f" + level + "&a.");
        } else {
            plugin.send(sender, "&aLevel awal (auto) diatur ke &f" + level
                    + "&a; hitungan hari dimulai dari sekarang.");
        }
    }

    private void setMode(CommandSender sender, String[] args) {
        if (args.length < 2) {
            plugin.send(sender, "&cPemakaian: /zombieapoc mode <manual|auto>");
            return;
        }
        String value = args[1].toLowerCase(Locale.ROOT);
        switch (value) {
            case "manual" -> {
                plugin.infection().setMode(InfectionManager.Mode.MANUAL);
                plugin.send(sender, "&aMode diganti ke &fmanual&a (level tetap "
                        + plugin.infection().getManualLevel() + ").");
            }
            case "auto" -> {
                plugin.infection().setMode(InfectionManager.Mode.AUTO);
                plugin.send(sender, "&aMode diganti ke &fauto&a (mulai level "
                        + plugin.infection().getAutoStartLevel() + ", naik 1 level tiap "
                        + plugin.infection().getDaysPerLevel() + " hari).");
            }
            default -> plugin.send(sender, "&cPemakaian: /zombieapoc mode <manual|auto>");
        }
    }

    private void horde(CommandSender sender, String[] args) {
        String action = args.length >= 2 ? args[1].toLowerCase(Locale.ROOT) : "";
        if (!action.isEmpty() && !action.equals("start") && !action.equals("stop")) {
            plugin.send(sender, "&cPemakaian: /zombieapoc horde [start|stop]");
            return;
        }

        // Pemain di dunia aktif -> dunianya saja; selain itu -> semua dunia aktif
        List<World> targets = new ArrayList<>();
        if (sender instanceof Player player && plugin.isActiveWorld(player.getWorld())) {
            targets.add(player.getWorld());
        } else {
            targets.addAll(plugin.activeWorlds());
        }
        if (targets.isEmpty()) {
            plugin.send(sender, "&cTidak ada dunia aktif yang sedang dimuat.");
            return;
        }

        for (World world : targets) {
            boolean on = plugin.horde().isBloodMoon(world);
            // Tanpa argumen = bolak-balik (toggle)
            boolean wantStart = action.equals("start") || (action.isEmpty() && !on);
            if (wantStart) {
                if (plugin.horde().forceStart(world)) {
                    plugin.send(sender, "&cBlood Moon dimulai di &f" + world.getName() + "&c (sampai fajar).");
                } else {
                    plugin.send(sender, "&eBlood Moon sudah aktif di &f" + world.getName() + "&e.");
                }
            } else {
                if (plugin.horde().forceStop(world)) {
                    plugin.send(sender, "&aBlood Moon dihentikan di &f" + world.getName() + "&a.");
                } else {
                    plugin.send(sender, "&eBlood Moon tidak sedang aktif di &f" + world.getName() + "&e.");
                }
            }
        }
    }

    private void setSpeed(CommandSender sender, String[] args) {
        if (args.length < 2) {
            plugin.send(sender, "&cPemakaian: /zombieapoc speed <pengali>  (contoh: 1.0, 1.2, 1.5)");
            return;
        }
        double value;
        try {
            value = Double.parseDouble(args[1].replace(',', '.'));
        } catch (NumberFormatException ex) {
            plugin.send(sender, "&cPengali harus berupa angka, contoh 1.2");
            return;
        }
        if (Double.isNaN(value) || value < 0.1 || value > 5.0) {
            plugin.send(sender, "&cPengali harus antara 0.1 dan 5.0.");
            return;
        }
        plugin.getConfig().set("speed.global-multiplier", value);
        plugin.saveConfig();
        plugin.types().load();
        plugin.send(sender, "&aPengali kecepatan dasar diatur ke &f" + value
                + "&a. Berlaku untuk zombie yang spawn setelah ini.");
    }

    private void showTypes(CommandSender sender) {
        plugin.raw(sender, "&8==== &cTipe Zombie &8====");
        for (ZombieTypeManager.ZombieType t : plugin.types().all()) {
            plugin.raw(sender, "&6" + t.name() + " &7- peluang &f" + format(t.chance()) + "%"
                    + "&7, kecepatan &f" + format(t.speed()) + "x"
                    + "&7, HP &f" + format(t.health())
                    + "&7, damage &f" + format(t.damage())
                    + "&7, KB resist &f" + format(t.knockback())
                    + "&7, ukuran &f" + format(t.scale())
                    + "&7, siang hari: " + (t.sunImmune() ? "&aKEBAL" : "&cTERBAKAR"));
        }
    }

    private void clearZombies(CommandSender sender) {
        int removed = 0;
        for (World world : Bukkit.getWorlds()) {
            for (Zombie zombie : world.getEntitiesByClass(Zombie.class)) {
                if (plugin.types().isPluginZombie(zombie)) {
                    zombie.remove();
                    removed++;
                }
            }
        }
        plugin.horde().clearQueue();
        plugin.send(sender, "&aMenghapus &f" + removed + "&a zombie milik plugin dan mengosongkan antrean spawn.");
    }

    private static String format(double value) {
        if (value == Math.rint(value)) return String.valueOf((long) value);
        return String.format(Locale.ROOT, "%.2f", value);
    }

    // ------------------------------------------------------------------
    // Tab completion
    // ------------------------------------------------------------------

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        boolean admin = sender.hasPermission(PERM_ADMIN);
        boolean status = sender.hasPermission(PERM_STATUS);

        if (args.length == 1) {
            List<String> options = new ArrayList<>();
            for (String sub : SUBCOMMANDS) {
                if (admin || (sub.equals("status") && status)) options.add(sub);
            }
            return filter(options, args[0]);
        }
        if (args.length == 2 && admin) {
            return switch (args[0].toLowerCase(Locale.ROOT)) {
                case "level" -> filter(List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10"), args[1]);
                case "mode" -> filter(List.of("manual", "auto"), args[1]);
                case "horde" -> filter(List.of("start", "stop"), args[1]);
                case "speed" -> filter(List.of("0.8", "1.0", "1.2", "1.5", "2.0"), args[1]);
                default -> List.of();
            };
        }
        return List.of();
    }

    private static List<String> filter(List<String> options, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(lower)) result.add(option);
        }
        return result;
    }
}
