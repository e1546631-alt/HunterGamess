package com.fomakink.huntersgame.listeners;

import com.fomakink.huntersgame.GameManager;
import com.fomakink.huntersgame.GameState;
import com.fomakink.huntersgame.HuntersGame;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.scheduler.BukkitRunnable;

public class DeathListener implements Listener {

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        GameManager gm = HuntersGame.getInstance().getGameManager();
        if (gm.getState() != GameState.PLAYING) return;

        if (gm.getHunters().contains(player.getUniqueId())) {
            event.setCancelled(true);
            player.setHealth(20.0);
            player.sendMessage(Component.text("Охотник не может умереть!").color(NamedTextColor.RED));
            return;
        }

        if (gm.getSurvivors().contains(player.getUniqueId())) {
            event.deathMessage(null);
            new BukkitRunnable() {
                @Override
                public void run() {
                    player.setGameMode(GameMode.SPECTATOR);
                    int alive = 0;
                    for (var id : gm.getSurvivors()) {
                        Player p = Bukkit.getPlayer(id);
                        if (p != null && p.getGameMode() == GameMode.SURVIVAL) alive++;
                    }
                    Bukkit.broadcast(Component.text("☠ ").color(NamedTextColor.RED)
                        .append(Component.text(player.getName()).color(NamedTextColor.YELLOW))
                        .append(Component.text(" убит! Осталось: " + alive).color(NamedTextColor.GRAY)));
                    for (Player p : Bukkit.getOnlinePlayers())
                        p.playSound(p.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.3f, 1f);
                    gm.checkWinCondition();
                }
            }.runTaskLater(HuntersGame.getInstance(), 1L);
        }
    }
}