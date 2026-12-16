package valo;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.*;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.*;

public class ValoSkills extends JavaPlugin implements Listener, TabExecutor {

    private NamespacedKey SKILL, BOLT;
    private final Map<String, Long> cooldowns = new HashMap<>();

    @Override
    public void onEnable() {
        SKILL = new NamespacedKey(this, "skill");
        BOLT = new NamespacedKey(this, "bolt");
        getServer().getPluginManager().registerEvents(this, this);
        getCommand("agent").setExecutor(this);
        getCommand("agent").setTabCompleter(this);
        getLogger().info("ValoSkills aktif!");
    }

    // ---------- Ajan secimi ----------
    @Override
    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (!(s instanceof Player p)) return true;
        if (a.length < 1) { p.sendMessage(Component.text("Kullanim: /agent <jett|sage|phoenix|sova>", NamedTextColor.RED)); return true; }
        p.getInventory().clear();
        switch (a[0].toLowerCase()) {
            case "jett" -> {
                p.getInventory().addItem(item(Material.FEATHER, "updraft", "Updraft (Jett)", NamedTextColor.AQUA));
                p.getInventory().addItem(item(Material.SUGAR, "tailwind", "Tailwind (Jett)", NamedTextColor.WHITE));
            }
            case "sage" -> p.getInventory().addItem(item(Material.GLISTERING_MELON_SLICE, "heal", "Healing Orb (Sage)", NamedTextColor.GREEN));
            case "phoenix" -> p.getInventory().addItem(item(Material.BLAZE_POWDER, "blaze", "Blaze (Phoenix)", NamedTextColor.GOLD));
            case "sova" -> p.getInventory().addItem(item(Material.SPECTRAL_ARROW, "recon", "Recon Bolt (Sova)", NamedTextColor.BLUE));
            default -> { p.sendMessage(Component.text("Bilinmeyen ajan!", NamedTextColor.RED)); return true; }
        }
        p.sendMessage(Component.text("Ajan secildi: " + a[0] + " - itemle SAG TIK yap!", NamedTextColor.YELLOW));
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        return a.length == 1 ? List.of("jett", "sage", "phoenix", "sova") : List.of();
    }

    private ItemStack item(Material m, String id, String name, NamedTextColor col) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Component.text(name, col));
        meta.getPersistentDataContainer().set(SKILL, PersistentDataType.STRING, id);
        it.setItemMeta(meta);
        return it;
    }

    // ---------- Skill kullanimi ----------
    @EventHandler
    public void onUse(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack it = e.getItem();
        if (it == null || !it.hasItemMeta()) return;
        String id = it.getItemMeta().getPersistentDataContainer().get(SKILL, PersistentDataType.STRING);
        if (id == null) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        int cd = switch (id) { case "updraft" -> 8; case "tailwind" -> 6; case "heal" -> 15; case "blaze" -> 12; default -> 10; };
        String key = p.getUniqueId() + id;
        long now = System.currentTimeMillis();
        long left = cooldowns.getOrDefault(key, 0L) - now;
        if (left > 0) {
            p.sendActionBar(Component.text("Bekleme: " + (left / 1000 + 1) + "sn", NamedTextColor.RED));
            return;
        }
        cooldowns.put(key, now + cd * 1000L);
        switch (id) {
            case "updraft" -> updraft(p);
            case "tailwind" -> tailwind(p);
            case "heal" -> heal(p);
            case "blaze" -> blaze(p);
            case "recon" -> recon(p);
        }
    }

    // Jett - Updraft
    private void updraft(Player p) {
        p.setVelocity(new Vector(0, 1.3, 0));
        p.setFallDistance(0);
        Location l = p.getLocation();
        p.getWorld().playSound(l, Sound.ENTITY_ENDER_DRAGON_FLAP, 1f, 1.5f);
        p.getWorld().spawnParticle(Particle.CLOUD, l, 60, 0.5, 0.1, 0.5, 0.1);
        new BukkitRunnable() {
            int t = 0;
            public void run() {
                if (t++ > 15 || !p.isOnline()) { cancel(); return; }
                p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation(), 8, 0.3, 0.1, 0.3, 0.02);
                p.setFallDistance(0);
            }
        }.runTaskTimer(this, 0, 1);
    }

    // Jett - Tailwind
    private void tailwind(Player p) {
        Vector dir = p.getLocation().getDirection().setY(0);
        if (dir.lengthSquared() == 0) dir = new Vector(0, 0, 1);
        dir.normalize();
        p.setVelocity(dir.multiply(2.0).setY(0.15));
        p.setFallDistance(0);
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_PHANTOM_FLAP, 1f, 1.8f);
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, 2, false, false));
        new BukkitRunnable() {
            int t = 0;
            public void run() {
                if (t++ > 8 || !p.isOnline()) { cancel(); return; }
                p.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, p.getLocation().add(0, 1, 0), 20, 0.3, 0.5, 0.3, 0.05);
                p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation(), 5, 0.2, 0.1, 0.2, 0.01);
            }
        }.runTaskTimer(this, 0, 1);
    }

    // Sage - Healing Orb
    private void heal(Player p) {
        Location c = p.getLocation();
        p.getWorld().playSound(c, Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.5f);
        for (Entity en : p.getWorld().getNearbyEntities(c, 5, 5, 5)) {
            if (en instanceof Player t) {
                double max = t.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
                t.setHealth(Math.min(max, t.getHealth() + 8));
                t.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 1));
                t.getWorld().spawnParticle(Particle.HEART, t.getLocation().add(0, 1.5, 0), 10, 0.4, 0.4, 0.4);
            }
        }
        new BukkitRunnable() {
            double r = 0.5; int t = 0;
            public void run() {
                if (t++ > 10) { cancel(); return; }
                for (int i = 0; i < 40; i++) {
                    double a = i * Math.PI * 2 / 40;
                    p.getWorld().spawnParticle(Particle.END_ROD, c.clone().add(Math.cos(a) * r, 0.2 + t * 0.1, Math.sin(a) * r), 1, 0, 0, 0, 0);
                }
                r += 0.45;
            }
        }.runTaskTimer(this, 0, 2);
    }

    // Phoenix - Blaze (ates duvari)
    private void blaze(Player p) {
        Vector dir = p.getLocation().getDirection().setY(0);
        if (dir.lengthSquared() == 0) dir = new Vector(0, 0, 1);
        dir.normalize();
        Location start = p.getLocation().add(dir.clone().multiply(2));
        final Vector d = dir;
        p.getWorld().playSound(start, Sound.ENTITY_BLAZE_SHOOT, 1f, 0.8f);
        new BukkitRunnable() {
            int t = 0;
            public void run() {
                if (t++ > 30) { cancel(); return; }
                for (double i = 0; i < 10; i += 0.5) {
                    Location pt = start.clone().add(d.clone().multiply(i));
                    for (double h = 0; h <= 2; h += 0.5)
                        pt.getWorld().spawnParticle(Particle.FLAME, pt.clone().add(0, h, 0), 2, 0.2, 0.1, 0.2, 0.01);
                    if (t % 5 == 0)
                        for (Entity en : pt.getWorld().getNearbyEntities(pt, 1.2, 2, 1.2)) {
                            if (en instanceof LivingEntity le && !en.equals(p)) {
                                le.damage(2, p);
                                le.setFireTicks(60);
                            }
                        }
                }
                if (t % 8 == 0) start.getWorld().playSound(start, Sound.BLOCK_FIRE_AMBIENT, 1f, 1f);
            }
        }.runTaskTimer(this, 0, 4);
    }

    // Sova - Recon Bolt
    private void recon(Player p) {
        Snowball sb = p.launchProjectile(Snowball.class, p.getLocation().getDirection().multiply(2.5));
        sb.setGravity(false);
        sb.getPersistentDataContainer().set(BOLT, PersistentDataType.STRING, p.getUniqueId().toString());
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_ARROW_SHOOT, 1f, 1.3f);
        new BukkitRunnable() {
            int t = 0;
            public void run() {
                if (sb.isDead() || t++ > 60) { sb.remove(); cancel(); return; }
                sb.getWorld().spawnParticle(Particle.END_ROD, sb.getLocation(), 3, 0, 0, 0, 0);
            }
        }.runTaskTimer(this, 0, 1);
    }

    @EventHandler
    public void onHit(ProjectileHitEvent e) {
        String owner = e.getEntity().getPersistentDataContainer().get(BOLT, PersistentDataType.STRING);
        if (owner == null) return;
        Location l = e.getEntity().getLocation();
        World w = l.getWorld();
        w.playSound(l, Sound.BLOCK_BEACON_POWER_SELECT, 1.5f, 1.5f);
        for (int i = 0; i < 60; i++) {
            double a = i * Math.PI * 2 / 60;
            w.spawnParticle(Particle.END_ROD, l.clone().add(Math.cos(a) * 15, 0.5, Math.sin(a) * 15), 1, 0, 0, 0, 0);
        }
        for (Entity en : w.getNearbyEntities(l, 15, 15, 15)) {
            if (en instanceof LivingEntity le && !en.getUniqueId().toString().equals(owner)) {
                le.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 100, 0, false, false));
                w.spawnParticle(Particle.FLASH, le.getLocation().add(0, 1, 0), 1);
            }
        }
        e.getEntity().remove();
    }
}
