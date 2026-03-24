package com.axemace;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class MaxeCombatListener implements Listener {
    private static final Enchantment DENSITY = Enchantment.getByKey(NamespacedKey.minecraft("density"));

    private final AxeMacePlugin plugin;
    private final MaxeItemFactory itemFactory;
    private final Map<UUID, AirState> airStates = new HashMap<>();

    public MaxeCombatListener(AxeMacePlugin plugin, MaxeItemFactory itemFactory) {
        this.plugin = plugin;
        this.itemFactory = itemFactory;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) {
            return;
        }
        if (!(event.getEntity() instanceof LivingEntity target)) {
            return;
        }

        ItemStack mainHand = attacker.getInventory().getItemInMainHand();
        if (!itemFactory.isMaxe(mainHand)) {
            return;
        }

        spawnBasicHitParticles(target.getLocation().add(0.0, 1.0, 0.0));

        UUID attackerId = attacker.getUniqueId();
        AirState state = airStates.computeIfAbsent(attackerId, id -> new AirState());

        if (attacker.isOnGround()) {
            state.reset();
        }

        double dropThreshold = plugin.getConfig().getDouble("drop-threshold", 7.0);
        if (attacker.getFallDistance() >= dropThreshold) {
            state.smashArmed = true;
        }

        if (target instanceof Player victim && victim.isBlocking() && isHoldingShield(victim)) {
            int shieldDisableTicks = plugin.getConfig().getInt("shield-disable-ticks", 100);
            victim.setCooldown(Material.SHIELD, shieldDisableTicks);
            spawnShieldBreakParticles(victim.getLocation().add(0.0, 1.0, 0.0));
            victim.getWorld().playSound(victim.getLocation(), Sound.ITEM_SHIELD_BREAK, 1.0f, 1.0f);
        }

        boolean smashAttack = state.smashArmed && !attacker.isOnGround();
        if (!smashAttack) {
            attacker.getWorld().playSound(attacker.getLocation(), Sound.ENTITY_PLAYER_ATTACK_STRONG, 1.0f, 1.0f);
            return;
        }

        double growthMultiplier = plugin.getConfig().getDouble("smash.chain-multiplier.growth", 1.0);
        double maxMultiplier = plugin.getConfig().getDouble("smash.chain-multiplier.max", 5.0);

        growthMultiplier = Math.max(1.0, Math.min(5.0, growthMultiplier));
        maxMultiplier = Math.max(1.0, Math.min(5.0, maxMultiplier));

        // True stack behavior: 1x, then growth, then growth^2, etc.
        double multiplier = Math.min(maxMultiplier, Math.pow(growthMultiplier, state.airHits));

        double vanillaSmashDamage = calculateVanillaStyleSmashDamage(attacker, mainHand, event.getDamage());
        double damage = vanillaSmashDamage * multiplier;
        event.setDamage(damage);

        state.airHits++;

        spawnSmashParticles(target.getLocation().add(0.0, 1.0, 0.0));
        playMaceSound(attacker.getWorld(), attacker.getLocation(), true);

        double windBurstUp = plugin.getConfig().getDouble("smash.wind-burst-upward", 1.0);
        Vector current = attacker.getVelocity();
        attacker.setVelocity(new Vector(current.getX(), Math.max(current.getY(), windBurstUp), current.getZ()));
    }

    @EventHandler(ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) {
            return;
        }

        ItemStack hand = killer.getInventory().getItemInMainHand();
        if (!itemFactory.isMaxe(hand)) {
            return;
        }

        if (!plugin.getConfig().getBoolean("particles-enabled", true)) {
            return;
        }

        Location loc = event.getEntity().getLocation().add(0.0, 1.0, 0.0);
        int count = plugin.getConfig().getInt("particles.kill-count", 80);
        Particle.DustOptions purple = new Particle.DustOptions(Color.fromRGB(178, 61, 255), 1.8f);
        loc.getWorld().spawnParticle(Particle.DUST, loc, count, 0.9, 0.8, 0.9, 0.0, purple);
        loc.getWorld().spawnParticle(Particle.DRAGON_BREATH, loc, Math.max(15, count / 2), 0.8, 0.4, 0.8, 0.02);
        spawnKillRing(loc.clone().subtract(0.0, 1.0, 0.0));
        loc.getWorld().playSound(loc, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 1.4f);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        AirState state = airStates.get(player.getUniqueId());
        if (state == null) {
            return;
        }

        if (player.isOnGround()) {
            state.reset();
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        airStates.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        airStates.remove(event.getPlayer().getUniqueId());
    }

    private boolean isHoldingShield(Player player) {
        return player.getInventory().getItemInMainHand().getType() == Material.SHIELD
                || player.getInventory().getItemInOffHand().getType() == Material.SHIELD;
    }

    private double calculateVanillaStyleSmashDamage(Player attacker, ItemStack weapon, double baseDamage) {
        double fallDistance = Math.max(0.0, attacker.getFallDistance());
        double smashDistance = Math.max(0.0, fallDistance - 1.5);

        int densityLevel = 0;
        if (DENSITY != null) {
            densityLevel = weapon.getEnchantmentLevel(DENSITY);
        }

        // Vanilla-like mace scaling: strong fall scaling, Density further increases per-block smash value.
        double perBlockBonus = 4.0 + (0.5 * densityLevel);
        return baseDamage + (smashDistance * perBlockBonus);
    }

    private void spawnBasicHitParticles(Location location) {
        if (!plugin.getConfig().getBoolean("particles-enabled", true)) {
            return;
        }

        int count = Math.max(25, plugin.getConfig().getInt("particles.basic-hit-count", 18));
        Particle.DustOptions purple = new Particle.DustOptions(Color.fromRGB(164, 77, 255), 1.6f);
        location.getWorld().spawnParticle(Particle.DUST, location, count, 0.45, 0.5, 0.45, 0.0, purple);
        location.getWorld().spawnParticle(Particle.PORTAL, location, Math.max(10, count / 2), 0.35, 0.35, 0.35, 0.2);
    }

    private void spawnSmashParticles(Location location) {
        if (!plugin.getConfig().getBoolean("particles-enabled", true)) {
            return;
        }

        int count = Math.max(45, plugin.getConfig().getInt("particles.smash-count", 35));
        Particle.DustOptions purple = new Particle.DustOptions(Color.fromRGB(178, 61, 255), 2.0f);
        location.getWorld().spawnParticle(Particle.DUST, location, count, 0.8, 0.55, 0.8, 0.0, purple);
        location.getWorld().spawnParticle(Particle.DRAGON_BREATH, location, Math.max(20, count / 2), 0.6, 0.45, 0.6, 0.03);
        location.getWorld().spawnParticle(Particle.PORTAL, location, Math.max(16, count / 2), 0.55, 0.35, 0.55, 0.2);
    }

    private void spawnShieldBreakParticles(Location location) {
        if (!plugin.getConfig().getBoolean("particles-enabled", true)) {
            return;
        }

        int count = Math.max(35, plugin.getConfig().getInt("particles.shield-break-count", 30));
        Particle.DustOptions purple = new Particle.DustOptions(Color.fromRGB(155, 52, 255), 1.7f);
        location.getWorld().spawnParticle(Particle.DUST, location, count, 0.65, 0.4, 0.65, 0.0, purple);
        location.getWorld().spawnParticle(Particle.DRAGON_BREATH, location, Math.max(12, count / 2), 0.45, 0.35, 0.45, 0.02);
        location.getWorld().spawnParticle(Particle.ENCHANT, location, Math.max(12, count / 2), 0.5, 0.4, 0.5, 0.1);
    }

    private void spawnKillRing(Location groundLocation) {
        if (!plugin.getConfig().getBoolean("particles-enabled", true)) {
            return;
        }

        World world = groundLocation.getWorld();
        if (world == null) {
            return;
        }

        Particle.DustOptions purple = new Particle.DustOptions(Color.fromRGB(170, 70, 255), 1.4f);
        int points = 42;
        double radius = 2.8;
        double y = groundLocation.getY() + 0.1;
        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2.0 * i) / points;
            double x = groundLocation.getX() + (Math.cos(angle) * radius);
            double z = groundLocation.getZ() + (Math.sin(angle) * radius);
            world.spawnParticle(Particle.DUST, x, y, z, 1, 0.0, 0.0, 0.0, 0.0, purple);
        }
    }

    private void playMaceSound(World world, Location location, boolean smash) {
        if (world == null) {
            return;
        }

        String[] candidates = smash
                ? new String[] {"ITEM_MACE_SMASH_GROUND_HEAVY", "ITEM_MACE_SMASH_GROUND"}
                : new String[] {"ITEM_MACE_SMASH_AIR", "ITEM_MACE_SMASH_GROUND"};

        for (String name : candidates) {
            try {
                Sound sound = Sound.valueOf(name);
                world.playSound(location, sound, 1.0f, 1.0f);
                return;
            } catch (IllegalArgumentException ignored) {
                // Keep compatibility across minor versions with different mace sound enums.
            }
        }
    }

    private static final class AirState {
        private int airHits;
        private boolean smashArmed;

        private void reset() {
            this.airHits = 0;
            this.smashArmed = false;
        }
    }
}
