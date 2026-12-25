package me.aternos.neoraxmc;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * PRAWA AUTORSKIE (C) 2026 neoraxMC.aternos.me
 * Kompletny plugin All-In-One na serwer BoxPvP
 */
public class NeoraxBoxPvP extends JavaPlugin implements Listener, CommandExecutor {

    private final Map<UUID, Integer> antyLogout = new ConcurrentHashMap<>();
    private final Map<UUID, Location> sprawdzaniPowrot = new ConcurrentHashMap<>();
    private final Map<UUID, String> sprawdzaniAdmin = new ConcurrentHashMap<>();
    private Location klatkaSprawdzania;

    private final Map<UUID, Integer> zetony = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> kille = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> smierci = new ConcurrentHashMap<>();
    private final Set<String> odebraneNagrodyIP = ConcurrentHashMap.newKeySet();

    private final Map<String, Integer> kodyUzycia = new ConcurrentHashMap<>();
    private final Map<String, String> kodyKomendy = new ConcurrentHashMap<>();
    private final Map<String, Set<UUID>> kodyOdebrane = new ConcurrentHashMap<>();

    private final Map<String, Set<UUID>> klanyCzlonkowie = new ConcurrentHashMap<>();
    private final Map<String, UUID> klanyLiderzy = new ConcurrentHashMap<>();
    private final Map<UUID, String> graczKlan = new ConcurrentHashMap<>();
    private final Map<UUID, String> klanZaproszenia = new ConcurrentHashMap<>();

    private Inventory otchlanInv;
    private boolean otchlanOtwarta = false;

    private final List<Location> punktyZrzutow = new ArrayList<>();
    private Location aktywnyZrzut = null;

    private boolean czatWlaczony = true;
    private int czatSlowSekundy = 3;
    private final Map<UUID, Long> czatOstatniaWiadomosc = new ConcurrentHashMap<>();

    private final List<String> autoWiadomosci = new ArrayList<>(Arrays.asList(
            "&7Dolacz na naszego Discorda: &bdiscord.gg/neoraxmc &7i odbierz darmowego VIPa pod &e/nagroda&7!",
            "&7Zabijaj graczy i kop w kopalni, aby zdobywac &eZetony &8(&e/zeton&8)!",
            "&7Zaloz wlasny klan ze znajomymi wpisujac &e/klan zaloz <TAG>&7!",
            "&7Wszystkie komendy serwera znajdziesz w przejrzystym menu pod &e/pomoc&7!"
    ));
    private final Set<UUID> wylaczoneAutoMsg = ConcurrentHashMap.newKeySet();
    private int autoMsgIndex = 0;

    private Location duelPos1, duelPos2, duelSpawn;
    private boolean duelWTrakcie = false;
    private UUID duelGracz1, duelGracz2;
    private final Map<UUID, UUID> duelWyzwania = new ConcurrentHashMap<>();

    private final Set<UUID> trybBudowaniaKopalnia = ConcurrentHashMap.newKeySet();

    public static Component color(String text) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(text);
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Bukkit.getPluginManager().registerEvents(this, this);

        String[] cmds = {"sprawdz", "ustawsprawdzanie", "czysty", "cheater", "przyznajesie",
                "voucher", "kod", "kodadmin", "zeton", "otchlan", "zrzut", "cc", "chat",
                "nagroda", "klan", "kc", "topka", "staty", "automsg", "pomoc", "duel",
                "dueladmin", "kosz", "kopalniabuduj"};
        for (String cmd : cmds) {
            if (getCommand(cmd) != null) getCommand(cmd).setExecutor(this);
        }

        otchlanInv = Bukkit.createInventory(null, 54, color("&8» &5&lOTCHLAN SERWEROWA"));
        uruchomTimery();
        getLogger().info("NeoraxBoxPvP (All-in-One) zostal pomyslnie uruchomiony!");
    }

    private void uruchomTimery() {
        // AntyLogout 1s
        new BukkitRunnable() {
            @Override
            public void run() {
                for (UUID uuid : new ArrayList<>(antyLogout.keySet())) {
                    Player p = Bukkit.getPlayer(uuid);
                    if (p == null) { antyLogout.remove(uuid); continue; }
                    int czas = antyLogout.get(uuid);
                    if (czas > 0) {
                        p.sendActionBar(color("&c⚔ &lANTYLOGOUT &8» &7Nie wylogowuj sie przez: &e&l" + czas + "s &c⚔"));
                        antyLogout.put(uuid, czas - 1);
                    } else {
                        antyLogout.remove(uuid);
                        p.sendActionBar(color("&a✔ &lANTYLOGOUT &8» &7Mozesz sie juz bezpiecznie wylogowac!"));
                        p.sendMessage(color("&8[&c&lANTYLOGOUT&8] &aWalka zakonczona!"));
                    }
                }
            }
        }.runTaskTimer(this, 20L, 20L);

        // Otchlan co 5 minut
        new BukkitRunnable() {
            @Override
            public void run() {
                wyczyscZiemieIOtworzOtchlan();
            }
        }.runTaskTimer(this, 20L * 300, 20L * 300);

        // Zrzuty co 30 minut
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!punktyZrzutow.isEmpty() && Bukkit.getOnlinePlayers().size() >= 2) {
                    wywolajZrzutPvP();
                }
            }
        }.runTaskTimer(this, 20L * 1800, 20L * 1800);

        // Auto-wiadomosci co 3 minuty
        new BukkitRunnable() {
            @Override
            public void run() {
                if (autoWiadomosci.isEmpty()) return;
                if (autoMsgIndex >= autoWiadomosci.size()) autoMsgIndex = 0;
                String msg = autoWiadomosci.get(autoMsgIndex++);
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (!wylaczoneAutoMsg.contains(p.getUniqueId())) {
                        p.sendMessage(color("&8&m----------------------------------------"));
                        p.sendMessage(color("&8[&6&lINFO&8] " + msg));
                        p.sendMessage(color("&8&m----------------------------------------"));
                    }
                }
            }
        }.runTaskTimer(this, 20L * 180, 20L * 180);
    }

    private void wyczyscZiemieIOtworzOtchlan() {
        otchlanInv.clear();
        int zebrane = 0;
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) {
                if (e instanceof Item item) {
                    if (zebrane < 54) {
                        otchlanInv.addItem(item.getItemStack());
                        zebrane++;
                    }
                    e.remove();
                }
            }
        }
        otchlanOtwarta = true;
        Bukkit.broadcast(color("&8[&5&lOTCHLAN&8] &aZebrano &e" + zebrane + " &aprzedmiotow! Wpisz &e/otchlan &a(30s)!"));
        new BukkitRunnable() {
            @Override
            public void run() {
                otchlanOtwarta = false;
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (p.getOpenInventory().getTopInventory().equals(otchlanInv)) p.closeInventory();
                }
                otchlanInv.clear();
                Bukkit.broadcast(color("&8[&5&lOTCHLAN&8] &cOtchlan zostala zamknieta!"));
            }
        }.runTaskLater(this, 20L * 30);
    }

    private void wywolajZrzutPvP() {
        if (punktyZrzutow.isEmpty()) return;
        Location loc = punktyZrzutow.get(new Random().nextInt(punktyZrzutow.size()));
        aktywnyZrzut = loc;
        loc.getWorld().strikeLightningEffect(loc);
        loc.getBlock().setType(Material.ENDER_CHEST);
        Bukkit.broadcast(color("&8[&6&lZRZUT PVP&8] &eSkrzynia zaopatrzenia spadla na Strefie PvP! X: " + loc.getBlockX() + " Y: " + loc.getBlockY() + " Z: " + loc.getBlockZ()));
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent e) {
        if (e.getEntity() instanceof Player victim && e.getDamager() instanceof Player attacker) {
            if (victim.equals(attacker)) return;
            if (sprawdzaniPowrot.containsKey(victim.getUniqueId()) || sprawdzaniPowrot.containsKey(attacker.getUniqueId())) {
                e.setCancelled(true);
                return;
            }
            // Klan Friendly Fire
            String k1 = graczKlan.get(victim.getUniqueId());
            String k2 = graczKlan.get(attacker.getUniqueId());
            if (k1 != null && k1.equals(k2)) {
                e.setCancelled(true);
                attacker.sendActionBar(color("&cNie mozesz bic czlonka swojego klanu!"));
                return;
            }
            int czas = getConfig().getInt("antylogout.czas-sekundy", 20);
            antyLogout.put(victim.getUniqueId(), czas);
            antyLogout.put(attacker.getUniqueId(), czas);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        UUID u = p.getUniqueId();
        if (antyLogout.remove(u) != null) {
            p.setHealth(0.0);
            Bukkit.broadcast(color("&8[&c&lANTYLOGOUT&8] &cGracz &e" + p.getName() + " &cwylogowal sie podczas walki i zginal!"));
        }
        if (sprawdzaniPowrot.remove(u) != null) {
            Bukkit.broadcast(color("&8[&4&lSPRAWDZANIE&8] &4Gracz &e" + p.getName() + " &4wylogowal sie podczas sprawdzania!"));
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tempban " + p.getName() + " 30d Wylogowanie sie podczas sprawdzania");
        }
        if (duelWTrakcie && (u.equals(duelGracz1) || u.equals(duelGracz2))) {
            duelWTrakcie = false;
            p.setHealth(0.0);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        Player victim = e.getEntity();
        antyLogout.remove(victim.getUniqueId());
        smierci.merge(victim.getUniqueId(), 1, Integer::sum);

        Player killer = victim.getKiller();
        if (killer != null && !killer.equals(victim)) {
            kille.merge(killer.getUniqueId(), 1, Integer::sum);
            int nagrodaZetony = getConfig().getInt("zetony.za-killa", 5);
            zetony.merge(killer.getUniqueId(), nagrodaZetony, Integer::sum);
            killer.sendActionBar(color("&a+1 Kill &8| &e+" + nagrodaZetony + " Zetonow!"));
        }

        if (duelWTrakcie && (victim.getUniqueId().equals(duelGracz1) || victim.getUniqueId().equals(duelGracz2))) {
            duelWTrakcie = false;
            UUID winId = victim.getUniqueId().equals(duelGracz1) ? duelGracz2 : duelGracz1;
            Player winner = Bukkit.getPlayer(winId);
            if (winner != null) {
                Bukkit.broadcast(color("&8[&c&lDUEL 1V1&8] &6&l" + winner.getName() + " &awygral pojedynek 1v1!"));
                if (duelSpawn != null) {
                    new BukkitRunnable() {
                        @Override
                        public void run() { winner.teleport(duelSpawn); }
                    }.runTaskLater(this, 20L * 10);
                }
            }
        }
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (p.getGameMode() == GameMode.CREATIVE || trybBudowaniaKopalnia.contains(p.getUniqueId())) return;
        Material type = e.getBlock().getType();
        if (type.name().endsWith("_ORE") || type.name().endsWith("_BLOCK") || type == Material.STONE || type == Material.ANCIENT_DEBRIS) {
            e.setDropItems(false);
            for (ItemStack drop : e.getBlock().getDrops(p.getInventory().getItemInMainHand())) {
                p.getInventory().addItem(drop).values().forEach(rem -> e.getBlock().getWorld().dropItemNaturally(e.getBlock().getLocation(), rem));
            }
            if (new Random().nextInt(100) < getConfig().getInt("zetony.szansa-kopanie-procent", 15)) {
                zetony.merge(p.getUniqueId(), 1, Integer::sum);
                p.sendActionBar(color("&e&l+1 Zeton &7za kopanie w kopalni!"));
            }
            Location loc = e.getBlock().getLocation();
            Bukkit.getScheduler().runTaskLater(this, () -> loc.getBlock().setType(Material.BEDROCK), 1L);
            int regenSec = getConfig().getInt("kopalnia.czas-regeneracji-sekundy", 5);
            Bukkit.getScheduler().runTaskLater(this, () -> loc.getBlock().setType(type), 20L * regenSec);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK && e.getClickedBlock() != null && aktywnyZrzut != null) {
            if (e.getClickedBlock().getLocation().equals(aktywnyZrzut)) {
                e.setCancelled(true);
                aktywnyZrzut.getBlock().setType(Material.AIR);
                aktywnyZrzut = null;
                p.getInventory().addItem(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 4), new ItemStack(Material.DIAMOND_BLOCK, 16));
                Bukkit.broadcast(color("&8[&6&lZRZUT PVP&8] &eGracz &6" + p.getName() + " &ezebral Zrzut Zaopatrzenia!"));
            }
        }
        if ((e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK) && e.getItem() != null) {
            if (e.getItem().getType() == Material.PAPER && e.getItem().hasItemMeta() && e.getItem().getItemMeta().hasDisplayName()) {
                String name = LegacyComponentSerializer.legacySection().serialize(e.getItem().getItemMeta().displayName());
                if (name.contains("VOUCHER NA RANGE")) {
                    e.setCancelled(true);
                    e.getItem().setAmount(e.getItem().getAmount() - 1);
                    String ranga = name.contains("SPONSOR") ? "sponsor" : (name.contains("SVIP") ? "svip" : "vip");
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp user " + p.getName() + " parent set " + ranga);
                    Bukkit.broadcast(color("&8[&6&lVOUCHER&8] &eGracz &6" + p.getName() + " &eaktywowal voucher na range &6" + ranga.toUpperCase() + "&e!"));
                }
            }
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent e) {
        Player p = e.getPlayer();
        if (!czatWlaczony && !p.hasPermission("neorax.czat.bypass")) {
            e.setCancelled(true);
            p.sendMessage(color("&8[&c&lCZAT&8] &cCzat jest obecnie wylaczony!"));
            return;
        }
        String msg = e.getMessage().toLowerCase();
        if (!p.hasPermission("neorax.czat.bypass") && (msg.contains(".aternos.me") || msg.contains("discord.gg"))) {
            e.setCancelled(true);
            p.sendMessage(color("&8[&4&lANTY-REKLAMA&8] &cZakaz reklamowania innych serwerow!"));
            return;
        }
        if (!p.hasPermission("neorax.czat.bypass") && czatSlowSekundy > 0) {
            long now = System.currentTimeMillis();
            long last = czatOstatniaWiadomosc.getOrDefault(p.getUniqueId(), 0L);
            if (now - last < czatSlowSekundy * 1000L) {
                e.setCancelled(true);
                p.sendMessage(color("&8[&c&lCZAT&8] &cOdczekaj chwile przed kolejna wiadomoscia!"));
                return;
            }
            czatOstatniaWiadomosc.put(p.getUniqueId(), now);
        }
    }

    @EventHandler
    public void onCommandPreprocess(PlayerCommandPreprocessEvent e) {
        Player p = e.getPlayer();
        String cmd = e.getMessage().substring(1).split(" ")[0].toLowerCase();
        if (antyLogout.containsKey(p.getUniqueId()) && !p.hasPermission("neorax.antylogout.bypass")) {
            List<String> allowed = getConfig().getStringList("antylogout.dozwolone-komendy");
            if (!allowed.contains(cmd)) {
                e.setCancelled(true);
                p.sendMessage(color("&8[&c&lANTYLOGOUT&8] &cNie mozesz uzywac tej komendy podczas walki!"));
            }
        }
        if (sprawdzaniPowrot.containsKey(p.getUniqueId()) && !cmd.equals("przyznajesie") && !cmd.equals("msg")) {
            e.setCancelled(true);
            p.sendMessage(color("&8[&4&lSPRAWDZANIE&8] &cPodczas sprawdzania mozesz wpisac tylko /przyznajesie!"));
        }
    }

    @EventHandler
    public void onInvClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        String title = LegacyComponentSerializer.legacySection().serialize(e.getView().title());
        if (title.contains("SKLEP ZA ZETONY")) {
            e.setCancelled(true);
            int stan = zetony.getOrDefault(p.getUniqueId(), 0);
            if (e.getSlot() == 11 && stan >= 50) {
                zetony.put(p.getUniqueId(), stan - 50);
                p.getInventory().addItem(new ItemStack(Material.TRIPWIRE_HOOK, 1));
                p.sendMessage(color("&8[&6&lZETONY&8] &aZakupiles Klucz Zwykly!"));
                p.closeInventory();
            } else if (e.getSlot() == 13 && stan >= 100) {
                zetony.put(p.getUniqueId(), stan - 100);
                p.getInventory().addItem(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 3));
                p.sendMessage(color("&8[&6&lZETONY&8] &aZakupiles 3x Kox!"));
                p.closeInventory();
            }
        } else if (title.contains("POMOC SERWEROWA") || title.contains("TOPKA")) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onInvClose(InventoryCloseEvent e) {
        String title = LegacyComponentSerializer.legacySection().serialize(e.getView().title());
        if (title.contains("KOSZ SERWEROWY")) {
            e.getPlayer().sendMessage(color("&8[&c&lKOSZ&8] &aWrzuczone przedmioty zostaly usuniete!"));
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        String name = cmd.getName().toLowerCase();
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Komenda tylko dla graczy!");
            return true;
        }

        switch (name) {
            case "kosz" -> {
                Inventory kosz = Bukkit.createInventory(null, 36, color("&8» &c&lKOSZ SERWEROWY"));
                p.openInventory(kosz);
            }
            case "cc" -> {
                if (!p.hasPermission("neorax.czat.admin")) return true;
                for (int i = 0; i < 100; i++) Bukkit.broadcast(Component.empty());
                Bukkit.broadcast(color("&8[&c&lCZAT&8] &7Czat zostal wyczyszczony przez &e" + p.getName() + "&7!"));
            }
            case "chat" -> {
                if (!p.hasPermission("neorax.czat.admin") || args.length == 0) return true;
                if (args[0].equalsIgnoreCase("on")) { czatWlaczony = true; Bukkit.broadcast(color("&8[&c&lCZAT&8] &aCzat zostal wlaczony!")); }
                if (args[0].equalsIgnoreCase("off")) { czatWlaczony = false; Bukkit.broadcast(color("&8[&c&lCZAT&8] &cCzat zostal wylaczony!")); }
            }
            case "otchlan" -> {
                if (args.length > 0 && args[0].equalsIgnoreCase("wyczysc") && p.hasPermission("neorax.otchlan.admin")) {
                    wyczyscZiemieIOtworzOtchlan();
                    return true;
                }
                if (!otchlanOtwarta) { p.sendMessage(color("&8[&5&lOTCHLAN&8] &cOtchlan jest obecnie zamknieta!")); return true; }
                p.openInventory(otchlanInv);
            }
            case "ustawsprawdzanie" -> {
                if (!p.hasPermission("neorax.sprawdz.admin")) return true;
                klatkaSprawdzania = p.getLocation();
                p.sendMessage(color("&8[&4&lSPRAWDZANIE&8] &aUstawiono klatke sprawdzania!"));
            }
            case "sprawdz" -> {
                if (!p.hasPermission("neorax.sprawdz.use") || args.length == 0) return true;
                Player target = Bukkit.getPlayer(args[0]);
                if (target == null || klatkaSprawdzania == null) return true;
                sprawdzaniPowrot.put(target.getUniqueId(), target.getLocation());
                sprawdzaniAdmin.put(target.getUniqueId(), p.getName());
                target.teleport(klatkaSprawdzania);
                p.teleport(klatkaSprawdzania);
                target.showTitle(Title.title(color("&4&lJESTES SPRAWDZANY!"), color("&7Wejdz na Discord!"), Title.Times.times(Duration.ofSeconds(1), Duration.ofSeconds(8), Duration.ofSeconds(1))));
                Bukkit.broadcast(color("&8[&4&lSPRAWDZANIE&8] &cGracz &e" + target.getName() + " &cjest sprawdzany przez &e" + p.getName() + "&c!"));
            }
            case "czysty" -> {
                if (!p.hasPermission("neorax.sprawdz.use") || args.length == 0) return true;
                Player target = Bukkit.getPlayer(args[0]);
                if (target == null) return true;
                Location back = sprawdzaniPowrot.remove(target.getUniqueId());
                if (back != null) target.teleport(back);
                Bukkit.broadcast(color("&8[&4&lSPRAWDZANIE&8] &aGracz &e" + target.getName() + " &aokazal sie CZYSTY!"));
            }
            case "cheater" -> {
                if (!p.hasPermission("neorax.sprawdz.use") || args.length == 0) return true;
                Player target = Bukkit.getPlayer(args[0]);
                if (target == null) return true;
                sprawdzaniPowrot.remove(target.getUniqueId());
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tempban " + target.getName() + " 30d Wykryto cheaty");
            }
            case "przyznajesie" -> {
                if (!sprawdzaniPowrot.containsKey(p.getUniqueId())) return true;
                sprawdzaniPowrot.remove(p.getUniqueId());
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tempban " + p.getName() + " 7d Przyznanie sie do cheatow");
            }
            case "voucher" -> {
                if (!p.hasPermission("neorax.voucher.admin") || args.length < 3) return true;
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) return true;
                ItemStack item = new ItemStack(Material.PAPER);
                ItemMeta meta = item.getItemMeta();
                meta.displayName(color("&6&lVOUCHER NA RANGE " + args[2].toUpperCase()));
                item.setItemMeta(meta);
                target.getInventory().addItem(item);
                p.sendMessage(color("&8[&6&lVOUCHER&8] &aNadano voucher graczowi " + target.getName()));
            }
            case "kodadmin" -> {
                if (!p.hasPermission("neorax.kody.admin") || args.length < 4) return true;
                if (args[0].equalsIgnoreCase("stworz")) {
                    String kod = args[1].toUpperCase();
                    int uzycia = Integer.parseInt(args[2]);
                    String cmdNagroda = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
                    kodyUzycia.put(kod, uzycia);
                    kodyKomendy.put(kod, cmdNagroda);
                    kodyOdebrane.put(kod, ConcurrentHashMap.newKeySet());
                    Bukkit.broadcast(color("&8[&d&lKODY&8] &aNowy kod: &e&l" + kod + " &7(Uzyc: &e" + uzycia + "&7) - wpisz &e/kod " + kod));
                }
            }
            case "kod" -> {
                if (args.length == 0) return true;
                String kod = args[0].toUpperCase();
                if (!kodyUzycia.containsKey(kod) || kodyUzycia.get(kod) <= 0) {
                    p.sendMessage(color("&8[&d&lKODY&8] &cTen kod nie istnieje lub wygasl!"));
                    return true;
                }
                if (kodyOdebrane.get(kod).contains(p.getUniqueId())) {
                    p.sendMessage(color("&8[&d&lKODY&8] &cJuz odebrales ten kod!"));
                    return true;
                }
                kodyOdebrane.get(kod).add(p.getUniqueId());
                kodyUzycia.put(kod, kodyUzycia.get(kod) - 1);
                String run = kodyKomendy.get(kod).replace("{PLAYER}", p.getName());
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), run);
                p.sendMessage(color("&8[&d&lKODY&8] &aOdebrales nagrode z kodu &e" + kod + "&a!"));
            }
            case "zeton" -> {
                if (args.length >= 3 && args[0].equalsIgnoreCase("daj") && p.hasPermission("neorax.zetony.admin")) {
                    Player t = Bukkit.getPlayer(args[1]);
                    if (t != null) zetony.merge(t.getUniqueId(), Integer.parseInt(args[2]), Integer::sum);
                    return true;
                }
                Inventory inv = Bukkit.createInventory(null, 27, color("&8» &6&lSKLEP ZA ZETONY"));
                ItemStack klucz = new ItemStack(Material.TRIPWIRE_HOOK);
                ItemMeta km = klucz.getItemMeta();
                km.displayName(color("&a&lKLUCZ ZWYKLY &8(&e50 Zetonow&8)"));
                klucz.setItemMeta(km);
                inv.setItem(11, klucz);

                ItemStack kox = new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 3);
                ItemMeta koxm = kox.getItemMeta();
                koxm.displayName(color("&6&l3x KOX &8(&e100 Zetonow&8)"));
                kox.setItemMeta(koxm);
                inv.setItem(13, kox);
                p.openInventory(inv);
            }
            case "zrzut" -> {
                if (args.length > 0 && p.hasPermission("neorax.zrzut.admin")) {
                    if (args[0].equalsIgnoreCase("dodajpunkt")) {
                        punktyZrzutow.add(p.getLocation().getBlock().getLocation());
                        p.sendMessage(color("&8[&6&lZRZUT PVP&8] &aDodano punkt zrzutu na Strefie PvP!"));
                    } else if (args[0].equalsIgnoreCase("wywolaj")) {
                        wywolajZrzutPvP();
                    }
                }
            }
            case "nagroda" -> {
                String ip = p.getAddress() != null ? p.getAddress().getAddress().getHostAddress() : p.getUniqueId().toString();
                if (odebraneNagrodyIP.contains(ip)) {
                    p.sendMessage(color("&8[&9&lNAGRODA&8] &cNagroda zostala juz odebrana z tego IP!"));
                    return true;
                }
                odebraneNagrodyIP.add(ip);
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp user " + p.getName() + " parent addtemp vip 3d");
                p.sendMessage(color("&8[&9&lNAGRODA&8] &aOdebrales darmowa range VIP na 3 dni!"));
            }
            case "klan" -> {
                if (args.length >= 2 && args[0].equalsIgnoreCase("zaloz")) {
                    String tag = args[1].toUpperCase();
                    if (graczKlan.containsKey(p.getUniqueId())) return true;
                    klanyLiderzy.put(tag, p.getUniqueId());
                    Set<UUID> m = ConcurrentHashMap.newKeySet();
                    m.add(p.getUniqueId());
                    klanyCzlonkowie.put(tag, m);
                    graczKlan.put(p.getUniqueId(), tag);
                    Bukkit.broadcast(color("&8[&6&lKLANY&8] &eGracz &6" + p.getName() + " &ezalozyl klan &8[&6&l" + tag + "&8]&e!"));
                } else if (args.length >= 2 && args[0].equalsIgnoreCase("zapros")) {
                    String tag = graczKlan.get(p.getUniqueId());
                    Player t = Bukkit.getPlayer(args[1]);
                    if (tag != null && t != null && p.getUniqueId().equals(klanyLiderzy.get(tag))) {
                        klanZaproszenia.put(t.getUniqueId(), tag);
                        t.sendMessage(color("&8[&6&lKLANY&8] &eOtrzymales zaproszenie do klanu &6" + tag + "&e! Wpisz &a/klan dolacz " + tag));
                    }
                } else if (args.length >= 2 && args[0].equalsIgnoreCase("dolacz")) {
                    String tag = args[1].toUpperCase();
                    if (tag.equals(klanZaproszenia.get(p.getUniqueId()))) {
                        klanZaproszenia.remove(p.getUniqueId());
                        klanyCzlonkowie.get(tag).add(p.getUniqueId());
                        graczKlan.put(p.getUniqueId(), tag);
                        p.sendMessage(color("&8[&6&lKLANY&8] &aDolaczyles do klanu &e" + tag + "&a!"));
                    }
                }
            }
            case "kc" -> {
                String tag = graczKlan.get(p.getUniqueId());
                if (tag == null || args.length == 0) return true;
                String msg = String.join(" ", args);
                for (UUID u : klanyCzlonkowie.get(tag)) {
                    Player m = Bukkit.getPlayer(u);
                    if (m != null) m.sendMessage(color("&8[&6&lKLAN " + tag + "&8] &e" + p.getName() + "&8: &f" + msg));
                }
            }
            case "staty" -> {
                int k = kille.getOrDefault(p.getUniqueId(), 0);
                int s = smierci.getOrDefault(p.getUniqueId(), 0);
                p.sendMessage(color("&8[&6&lSTATY&8] &7Zabojstwa: &a" + k + " &8| &7Smierci: &c" + s + " &8| &7Zetony: &e" + zetony.getOrDefault(p.getUniqueId(), 0)));
            }
            case "topka" -> {
                Inventory inv = Bukkit.createInventory(null, 27, color("&8» &6&lTOPKA ZABOJSTW"));
                List<Map.Entry<UUID, Integer>> sorted = kille.entrySet().stream()
                        .sorted((a, b) -> b.getValue().compareTo(a.getValue())).limit(10).collect(Collectors.toList());
                int slot = 10;
                for (Map.Entry<UUID, Integer> entry : sorted) {
                    if (slot > 16) break;
                    OfflinePlayer op = Bukkit.getOfflinePlayer(entry.getKey());
                    ItemStack item = new ItemStack(Material.GOLD_BLOCK);
                    ItemMeta meta = item.getItemMeta();
                    meta.displayName(color("&e" + (op.getName() != null ? op.getName() : "Gracz") + " &8- &a" + entry.getValue() + " zabojstw"));
                    item.setItemMeta(meta);
                    inv.setItem(slot++, item);
                }
                p.openInventory(inv);
            }
            case "pomoc" -> {
                Inventory inv = Bukkit.createInventory(null, 27, color("&8» &6&lPOMOC SERWEROWA"));
                ItemStack info = new ItemStack(Material.BEACON);
                ItemMeta im = info.getItemMeta();
                im.displayName(color("&4&lNEORAXMC.ATERNOS.ME"));
                im.lore(List.of(color("&7Komendy: &e/klan, /zeton, /kod, /topka, /otchlan, /duel, /kosz")));
                info.setItemMeta(im);
                inv.setItem(13, info);
                p.openInventory(inv);
            }
            case "dueladmin" -> {
                if (!p.hasPermission("neorax.duel.admin") || args.length == 0) return true;
                if (args[0].equalsIgnoreCase("pos1")) duelPos1 = p.getLocation();
                if (args[0].equalsIgnoreCase("pos2")) duelPos2 = p.getLocation();
                if (args[0].equalsIgnoreCase("spawn")) duelSpawn = p.getLocation();
                p.sendMessage(color("&8[&c&lDUEL 1V1&8] &aZapisano punkt: " + args[0]));
            }
            case "duel" -> {
                if (args.length == 0 || duelPos1 == null || duelPos2 == null) return true;
                if (args[0].equalsIgnoreCase("akceptuj") && args.length >= 2) {
                    Player wyzywajacy = Bukkit.getPlayer(args[1]);
                    if (wyzywajacy != null && p.getUniqueId().equals(duelWyzwania.get(wyzywajacy.getUniqueId()))) {
                        duelWyzwania.remove(wyzywajacy.getUniqueId());
                        duelWTrakcie = true;
                        duelGracz1 = wyzywajacy.getUniqueId();
                        duelGracz2 = p.getUniqueId();
                        wyzywajacy.teleport(duelPos1);
                        p.teleport(duelPos2);
                        Bukkit.broadcast(color("&8[&c&lDUEL 1V1&8] &e" + wyzywajacy.getName() + " &7vs &e" + p.getName() + "&7!"));
                    }
                    return true;
                }
                Player target = Bukkit.getPlayer(args[0]);
                if (target != null && !target.equals(p)) {
                    duelWyzwania.put(p.getUniqueId(), target.getUniqueId());
                    target.sendMessage(color("&8[&c&lDUEL 1V1&8] &e" + p.getName() + " &7wyzywa Cie na 1v1! Wpisz &a/duel akceptuj " + p.getName()));
                }
            }
            case "kopalniabuduj" -> {
                if (!p.hasPermission("neorax.kopalnia.admin")) return true;
                if (trybBudowaniaKopalnia.contains(p.getUniqueId())) {
                    trybBudowaniaKopalnia.remove(p.getUniqueId());
                    p.sendMessage(color("&8[&b&lKOPALNIA&8] &cWylaczono tryb budowania!"));
                } else {
                    trybBudowaniaKopalnia.add(p.getUniqueId());
                    p.sendMessage(color("&8[&b&lKOPALNIA&8] &aWlaczono tryb budowania!"));
                }
            }
        }
        return true;
    }
}
