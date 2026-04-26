package com.fomakink.huntersgame;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class GameManager {

    private GameState state = GameState.WAITING;
    private final Set<UUID> hunters = new HashSet<>();
    private final Set<UUID> survivors = new HashSet<>();
    private int countdownTimer;
    private int gameTimer;
    private BukkitTask countdownTask;
    private BukkitTask gameTimerTask;
    private BukkitTask glowTask;

    // ==================== НАСТРОЙКИ ====================
    private static final int MAX_HUNTERS = 1;
    private static final int MAX_SURVIVORS = 4;
    private static final int MIN_SURVIVORS_TO_START = 4;
    private static final int GAME_DURATION = 900;
    private static final int COUNTDOWN_SECONDS = 10;
    private static final double SURVIVOR_SPEED = 0.105;
    private static final double SURVIVOR_SCALE = 0.75;

    // Подсветка выживших
    private static final int GLOW_INTERVAL = 300;   // 5 минут
    private static final int GLOW_DURATION = 3;     // 3 секунды
    // ===================================================

    private Location spawnLocation;
    private Location hunterRoom;
    private Location survivorSpawn;

    // ==================== SETUP ====================

    public void setup(Player admin) {
        if (state == GameState.PLAYING || state == GameState.COUNTDOWN) {
            admin.sendMessage(Component.text("❌ Игра уже идёт! Сначала /hunters stop")
                .color(NamedTextColor.RED));
            return;
        }

        World world = admin.getWorld();
        spawnLocation = new Location(world, 0, 64, 0);
        hunterRoom = new Location(world, -50, 64, 0);
        survivorSpawn = new Location(world, 50, 64, 0);

        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setGameRule(GameRule.DO_IMMEDIATE_RESPAWN, true);
        world.setTime(18000);
        world.setStorm(false);
        world.setThundering(false);
        world.setSpawnLocation(spawnLocation);

        for (Player player : Bukkit.getOnlinePlayers()) {
            resetPlayer(player);
            player.teleport(spawnLocation);
            giveBook(player);
        }

        state = GameState.WAITING;
        hunters.clear();
        survivors.clear();

        admin.sendMessage(Component.text("✅ Арена подготовлена! Игроки получили книги.")
            .color(NamedTextColor.GREEN));
    }

    // ==================== КНИГА ====================

    public void giveBook(Player player) {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        ItemMeta meta = book.getItemMeta();
        meta.displayName(Component.text("Выбор роли").color(NamedTextColor.AQUA));

        List<Component> pages = new ArrayList<>();
        Component page = Component.text()
            .append(Component.text("Выберите роль:\n\n").color(NamedTextColor.GOLD)
                .decorate(TextDecoration.BOLD))
            .append(Component.text("[ОХОТНИК]").color(NamedTextColor.RED)
                .decorate(TextDecoration.BOLD)
                .clickEvent(net.kyori.adventure.text.event.ClickEvent.runCommand("/hunters choose hunter"))
                .hoverEvent(net.kyori.adventure.text.event.HoverEvent.showText(
                    Component.text("Нажми, чтобы стать Охотником"))))
            .append(Component.text("\n☠ Убивает с одного удара\n").color(NamedTextColor.GRAY))
            .append(Component.text("🌑 Видит на 2.5 блока\n").color(NamedTextColor.GRAY))
            .append(Component.text("👤 Только 1 игрок\n\n").color(NamedTextColor.GRAY))
            .append(Component.text("[ВЫЖИВШИЙ]").color(NamedTextColor.GREEN)
                .decorate(TextDecoration.BOLD)
                .clickEvent(net.kyori.adventure.text.event.ClickEvent.runCommand("/hunters choose survivor"))
                .hoverEvent(net.kyori.adventure.text.event.HoverEvent.showText(
                    Component.text("Нажми, чтобы стать Выжившим"))))
            .append(Component.text("\n⚡ Бегает на 5% быстрее\n").color(NamedTextColor.GRAY))
            .append(Component.text("📏 Рост 0.65 (маленький)\n").color(NamedTextColor.GRAY))
            .append(Component.text("⏳ Выжить 15 минут\n").color(NamedTextColor.GRAY))
            .append(Component.text("👥 Только 4 игрока").color(NamedTextColor.GRAY))
            .build();

        pages.add(page);
        meta.addPages(pages);
        book.setItemMeta(meta);
        player.getInventory().addItem(book);
    }

    // ==================== ВЫБОР РОЛЕЙ ====================

    public void chooseHunter(Player player) {
        if (state == GameState.PLAYING || state == GameState.COUNTDOWN) {
            player.sendMessage(Component.text("❌ Игра уже началась! Нельзя выбрать роль.")
                .color(NamedTextColor.RED));
            return;
        }
        if (state != GameState.WAITING) {
            player.sendMessage(Component.text("❌ Сейчас нельзя выбрать роль.")
                .color(NamedTextColor.RED));
            return;
        }
        if (survivors.contains(player.getUniqueId())) {
            player.sendMessage(Component.text("❌ Вы уже выживший!")
                .color(NamedTextColor.RED));
            return;
        }
        if (hunters.contains(player.getUniqueId())) {
            player.sendMessage(Component.text("⚠ Вы уже охотник!")
                .color(NamedTextColor.YELLOW));
            return;
        }
        if (hunters.size() >= MAX_HUNTERS) {
            player.sendMessage(Component.text("❌ Охотник уже выбран! Только 1 человек.")
                .color(NamedTextColor.RED));
            return;
        }

        hunters.add(player.getUniqueId());
        player.getInventory().remove(Material.WRITTEN_BOOK);
        player.sendMessage(Component.text("🔴 Вы стали ОХОТНИКОМ! Ждите начала игры.")
            .color(NamedTextColor.RED));
        Bukkit.broadcast(Component.text("🔴 " + player.getName() + " стал охотником! (1/1)")
            .color(NamedTextColor.RED));
        checkStart();
    }

    public void chooseSurvivor(Player player) {
        if (state == GameState.PLAYING || state == GameState.COUNTDOWN) {
            player.sendMessage(Component.text("❌ Игра уже началась! Нельзя выбрать роль.")
                .color(NamedTextColor.RED));
            return;
        }
        if (state != GameState.WAITING) {
            player.sendMessage(Component.text("❌ Сейчас нельзя выбрать роль.")
                .color(NamedTextColor.RED));
            return;
        }
        if (hunters.contains(player.getUniqueId())) {
            player.sendMessage(Component.text("❌ Вы уже охотник!")
                .color(NamedTextColor.RED));
            return;
        }
        if (survivors.contains(player.getUniqueId())) {
            player.sendMessage(Component.text("⚠ Вы уже выживший!")
                .color(NamedTextColor.YELLOW));
            return;
        }
        if (survivors.size() >= MAX_SURVIVORS) {
            player.sendMessage(Component.text("❌ Все места заняты! Только 4 выживших.")
                .color(NamedTextColor.RED));
            return;
        }

        survivors.add(player.getUniqueId());
        player.getInventory().remove(Material.WRITTEN_BOOK);
        player.sendMessage(Component.text("🟢 Вы стали ВЫЖИВШИМ! Ждите начала игры.")
            .color(NamedTextColor.GREEN));
        Bukkit.broadcast(Component.text("🟢 " + player.getName() + " стал выжившим! (" +
            survivors.size() + "/4)").color(NamedTextColor.GREEN));
        checkStart();
    }

    private void checkStart() {
        if (hunters.size() != MAX_HUNTERS) return;
        if (survivors.size() < MIN_SURVIVORS_TO_START) {
            int need = MIN_SURVIVORS_TO_START - survivors.size();
            Bukkit.broadcast(Component.text("⏳ Ждём ещё " + need + " выживших...")
                .color(NamedTextColor.YELLOW));
            return;
        }
        startCountdown();
    }

    // ==================== ОТСЧЁТ ====================

    private void startCountdown() {
        state = GameState.COUNTDOWN;
        countdownTimer = COUNTDOWN_SECONDS;

        Bukkit.broadcast(Component.text("══════════════════════").color(NamedTextColor.GOLD));
        Bukkit.broadcast(Component.text("Все роли выбраны!")
            .color(NamedTextColor.GOLD).decorate(TextDecoration.BOLD));
        Bukkit.broadcast(Component.text("Игра начнётся через " + COUNTDOWN_SECONDS + " сек...")
            .color(NamedTextColor.YELLOW));
        Bukkit.broadcast(Component.text("══════════════════════").color(NamedTextColor.GOLD));

        countdownTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (countdownTimer <= 0) {
                    cancel();
                    startGame();
                    return;
                }
                if (countdownTimer <= 3) {
                    Bukkit.broadcast(Component.text("⚡ " + countdownTimer + "...")
                        .color(NamedTextColor.RED).decorate(TextDecoration.BOLD));
                    for (Player p : Bukkit.getOnlinePlayers())
                        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1f, 1f);
                } else if (countdownTimer % 2 == 0) {
                    Bukkit.broadcast(Component.text("⏳ " + countdownTimer + "...")
                        .color(NamedTextColor.YELLOW));
                }
                countdownTimer--;
            }
        }.runTaskTimer(HuntersGame.getInstance(), 0L, 20L).getTaskId();
    }

    // ==================== СТАРТ ИГРЫ ====================

    private void startGame() {
        state = GameState.PLAYING;
        gameTimer = GAME_DURATION;

        // Охотник
        for (UUID uuid : hunters) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null) continue;
            p.teleport(hunterRoom);
            p.setGameMode(GameMode.SURVIVAL);
            p.getInventory().clear();

            ItemStack sword = new ItemStack(Material.NETHERITE_SWORD);
            ItemMeta sm = sword.getItemMeta();
            sm.displayName(Component.text("☠ Коса Охотника").color(NamedTextColor.RED));
            sm.setUnbreakable(true);
            sword.setItemMeta(sm);
            p.getInventory().addItem(sword);
            p.getInventory().addItem(new ItemStack(Material.COMPASS));

            ItemStack helm = new ItemStack(Material.LEATHER_HELMET);
            ItemMeta hm = helm.getItemMeta();
            hm.displayName(Component.text("Маска Охотника").color(NamedTextColor.DARK_RED));
            helm.setItemMeta(hm);
            p.getInventory().setHelmet(helm);

            p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS,
                PotionEffect.INFINITE_DURATION, 0, false, false, false));
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,
                PotionEffect.INFINITE_DURATION, 255, false, false, false));
            Objects.requireNonNull(p.getAttribute(Attribute.ATTACK_DAMAGE)).setBaseValue(999.0);
        }

        // Выжившие
        int i = 0;
        for (UUID uuid : survivors) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null) continue;
            p.teleport(survivorSpawn.clone().add(i * 3, 0, 0));
            p.setGameMode(GameMode.SURVIVAL);
            p.getInventory().clear();
            Objects.requireNonNull(p.getAttribute(Attribute.MOVEMENT_SPEED)).setBaseValue(SURVIVOR_SPEED);
            Objects.requireNonNull(p.getAttribute(Attribute.SCALE)).setBaseValue(SURVIVOR_SCALE);
            i++;
        }

        // Подсветка выживших каждые 5 минут
        glowTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (state != GameState.PLAYING) { cancel(); return; }

                for (UUID uuid : survivors) {
                    Player s = Bukkit.getPlayer(uuid);
                    if (s != null && s.getGameMode() == GameMode.SURVIVAL) {
                        s.setGlowing(true);
                        s.sendMessage(Component.text("⚠ Вас заметили! Вы светитесь 3 секунды!")
                            .color(NamedTextColor.RED));
                    }
                }
                for (UUID uuid : hunters) {
                    Player h = Bukkit.getPlayer(uuid);
                    if (h != null) {
                        h.sendMessage(Component.text("👁 Выжившие подсвечены! Ищи их!")
                            .color(NamedTextColor.GOLD));
                        h.playSound(h.getLocation(), Sound.ENTITY_WOLF_HOWL, 1f, 1f);
                    }
                }

                new BukkitRunnable() {
                    @Override
                    public void run() {
                        for (UUID uuid : survivors) {
                            Player s = Bukkit.getPlayer(uuid);
                            if (s != null) s.setGlowing(false);
                        }
                    }
                }.runTaskLater(HuntersGame.getInstance(), GLOW_DURATION * 20L);
            }
        }.runTaskTimer(HuntersGame.getInstance(), GLOW_INTERVAL * 20L, GLOW_INTERVAL * 20L).getTaskId();

        // Таймер
        gameTimerTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (state != GameState.PLAYING) { cancel(); return; }
                gameTimer--;
                if (gameTimer <= 0) { cancel(); endGame(true); }
            }
        }.runTaskTimer(HuntersGame.getInstance(), 20L, 20L).getTaskId();

        // Сообщения
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showTitle(Title.title(
                Component.text("ИГРА НАЧАЛАСЬ!").color(NamedTextColor.GOLD).decorate(TextDecoration.BOLD),
                Component.text("Охотник: 15 минут").color(NamedTextColor.GRAY)));
            p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.5f, 1f);
        }
        Bukkit.broadcast(Component.text("══════════════════════").color(NamedTextColor.GOLD));
        Bukkit.broadcast(Component.text("ИГРА НАЧАЛАСЬ!").color(NamedTextColor.GOLD).decorate(TextDecoration.BOLD));
        Bukkit.broadcast(Component.text("☠ Охотник: ваншот + темнота").color(NamedTextColor.RED));
        Bukkit.broadcast(Component.text("⚡ Выжившие: +5% скорости, рост 0.65").color(NamedTextColor.GREEN));
        Bukkit.broadcast(Component.text("══════════════════════").color(NamedTextColor.GOLD));
    }

    // ==================== ПРОВЕРКА ПОБЕДЫ ====================

    public void checkWinCondition() {
        if (state != GameState.PLAYING) return;
        for (UUID uuid : survivors) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null && p.getGameMode() == GameMode.SURVIVAL) return;
        }
        endGame(false);
    }

    // ==================== КОНЕЦ ИГРЫ ====================

    public void endGame(boolean timeUp) {
        state = GameState.ENDING;
        if (countdownTask != null) countdownTask.cancel();
        if (gameTimerTask != null) gameTimerTask.cancel();
        if (glowTask != null) glowTask.cancel();

        if (timeUp) {
            Bukkit.broadcast(Component.text("══════════════════════").color(NamedTextColor.GREEN));
            Bukkit.broadcast(Component.text("🏆 ВЫЖИВШИЕ ПОБЕДИЛИ!").color(NamedTextColor.GREEN).decorate(TextDecoration.BOLD));
            Bukkit.broadcast(Component.text("Охотник не успел за 15 минут.").color(NamedTextColor.GRAY));
            Bukkit.broadcast(Component.text("══════════════════════").color(NamedTextColor.GREEN));
            for (Player p : Bukkit.getOnlinePlayers())
                p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        } else {
            Bukkit.broadcast(Component.text("══════════════════════").color(NamedTextColor.RED));
            Bukkit.broadcast(Component.text("💀 ОХОТНИК ПОБЕДИЛ!").color(NamedTextColor.RED).decorate(TextDecoration.BOLD));
            Bukkit.broadcast(Component.text("Все выжившие убиты.").color(NamedTextColor.GRAY));
            Bukkit.broadcast(Component.text("══════════════════════").color(NamedTextColor.RED));
            for (Player p : Bukkit.getOnlinePlayers())
                p.playSound(p.getLocation(), Sound.ENTITY_WITHER_DEATH, 0.5f, 1f);
        }

        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    resetPlayer(p);
                    p.teleport(spawnLocation);
                }
                cleanup();
            }
        }.runTaskLater(HuntersGame.getInstance(), 60L);
    }

    // ==================== ОЧИСТКА ====================

    public void cleanup() {
        state = GameState.WAITING;
        if (countdownTask != null) { countdownTask.cancel(); countdownTask = null; }
        if (gameTimerTask != null) { gameTimerTask.cancel(); gameTimerTask = null; }
        if (glowTask != null) { glowTask.cancel(); glowTask = null; }
        for (Player p : Bukkit.getOnlinePlayers()) resetPlayer(p);
        hunters.clear();
        survivors.clear();
        countdownTimer = 0;
        gameTimer = 0;
    }

    // ==================== СБРОС ИГРОКА ====================

    private void resetPlayer(Player p) {
        p.setGameMode(GameMode.ADVENTURE);
        p.getInventory().clear();
        p.getActivePotionEffects().clear();
        p.setGlowing(false);
        p.setHealth(20.0);
        p.setFoodLevel(20);
        p.setSaturation(5f);
        Objects.requireNonNull(p.getAttribute(Attribute.ATTACK_DAMAGE)).setBaseValue(1.0);
        Objects.requireNonNull(p.getAttribute(Attribute.MOVEMENT_SPEED)).setBaseValue(0.1);
        Objects.requireNonNull(p.getAttribute(Attribute.SCALE)).setBaseValue(1.0);
    }

    // ==================== ГЕТТЕРЫ ====================

    public GameState getState() { return state; }
    public Set<UUID> getHunters() { return hunters; }
    public Set<UUID> getSurvivors() { return survivors; }
}