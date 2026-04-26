package com.fomakink.huntersgame.listeners;

import com.fomakink.huntersgame.GameManager;
import com.fomakink.huntersgame.GameState;
import com.fomakink.huntersgame.HuntersGame;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

public class DamageListener implements Listener {

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player damager)) return;
        if (!(event.getEntity() instanceof Player victim)) return;

        GameManager gm = HuntersGame.getInstance().getGameManager();
        if (gm.getState() != GameState.PLAYING) return;

        boolean damagerIsHunter = gm.getHunters().contains(damager.getUniqueId());
        boolean damagerIsSurvivor = gm.getSurvivors().contains(damager.getUniqueId());
        boolean victimIsHunter = gm.getHunters().contains(victim.getUniqueId());
        boolean victimIsSurvivor = gm.getSurvivors().contains(victim.getUniqueId());

        // Охотник бьёт выжившего = ВАНШОТ
        if (damagerIsHunter && victimIsSurvivor) {
            event.setDamage(9999.0);
            return;
        }

        // Выживший бьёт выжившего = ЗАПРЕТ
        if (damagerIsSurvivor && victimIsSurvivor) {
            event.setCancelled(true);
            damager.sendMessage(Component.text("❌ Нельзя бить других выживших!").color(NamedTextColor.RED));
            return;
        }

        // Охотник бьёт охотника = ЗАПРЕТ
        if (damagerIsHunter && victimIsHunter) {
            event.setCancelled(true);
            return;
        }

        // Выживший бьёт охотника = ЗАПРЕТ
        if (damagerIsSurvivor && victimIsHunter) {
            event.setCancelled(true);
            damager.sendMessage(Component.text("❌ Нельзя бить охотника!").color(NamedTextColor.RED));
        }
    }
}