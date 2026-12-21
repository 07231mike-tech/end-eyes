package com.example.specialeye;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.*;
import org.bukkit.util.Vector;
import java.util.*;

public class SpecialEnderEye extends JavaPlugin implements Listener {
    private NamespacedKey eyeKey, fireballKey, ownerKey;
    private ResourcePackServer packServer;
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Map<UUID, Long> silencedUntil = new HashMap<>();
    private final Set<UUID> channeling = new HashSet<>();
    private static final long COOLDOWN_MS = 30000L;

    @Override
    public void onEnable() {
        this.eyeKey = new NamespacedKey(this, "abyssal_ender_eye");
        this.fireballKey = new NamespacedKey(this, "abyssal_dragon_fireball");
        this.ownerKey = new NamespacedKey(this, "abyssal_caster_uuid");
        this.packServer = new ResourcePackServer(this);
        this.packServer.start();
        getServer().getPluginManager().registerEvents(this.packServer, this);
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {
        if (this.packServer != null) this.packServer.stop();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (cmd.getName().equalsIgnoreCase("geteye") && sender instanceof Player p) {
            if (!p.hasPermission("specialeye.give")) {
                p.sendMessage(Component.text("你沒有權限使用此指令。", NamedTextColor.RED));
                return true;
            }
            p.getInventory().addItem(createSpecialEye());
            p.sendMessage(Component.text("你獲得了 ", NamedTextColor.LIGHT_PURPLE)
                .append(Component.text("深淵龍息之眼", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD)));
            return true;
        }
        return false;
    }

    private ItemStack createSpecialEye() {
        ItemStack eye = new ItemStack(Material.ENDER_EYE);
        ItemMeta meta = eye.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("深淵龍息之眼", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                Component.text("右鍵鎖定半徑 50 格敵人並致盲，蓄力 5 秒後引爆", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("瞬間造成 50 點爆發並禁錮 3 秒（封鎖珍珠與鞘翅）", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("龍息雲霧持續造成每秒 40 點傷害｜冷卻 30 秒", NamedTextColor.DARK_AQUA).decoration(TextDecoration.ITALIC, false)
            ));
            var cmdComp = meta.getCustomModelDataComponent();
            cmdComp.setStrings(List.of("abyssal_eye"));
            meta.setCustomModelDataComponent(cmdComp);
            meta.getPersistentDataContainer().set(eyeKey, PersistentDataType.BYTE, (byte) 1);
            eye.setItemMeta(meta);
        }
        return eye;
    }

    private boolean isSpecialEye(ItemStack item) {
        return item != null && item.getType() == Material.ENDER_EYE && item.hasItemMeta()
            && item.getItemMeta().getPersistentDataContainer().has(eyeKey, PersistentDataType.BYTE);
    }

    private List<LivingEntity> findTargets(Player caster) {
        Location cLoc = caster.getLocation();
        List<LivingEntity> list = new ArrayList<>();
        for (Entity entity : caster.getNearbyEntities(50, 50, 50)) {
            if (entity instanceof LivingEntity target && !entity.equals(caster)) {
                if (Double.compare(target.getLocation().distanceSquared(cLoc), 2500.0) != 1) list.add(target);
            }
        }
        return list;
    }

    @EventHandler
    public void onToggleGlide(EntityToggleGlideEvent event) {
        if (event.getEntity() instanceof Player player && event.isGliding()) {
            Long end = silencedUntil.get(player.getUniqueId());
            if (end != null && Long.compare(System.currentTimeMillis(), end) == -1) {
                event.setCancelled(true);
                player.sendActionBar(Component.text("深淵禁錮期間無法使用鞘翅飛行！", NamedTextColor.RED));
            }
        }
    }
    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (item != null && item.getType() == Material.ENDER_PEARL) {
            Long end = silencedUntil.get(player.getUniqueId());
            if (end != null && Long.compare(System.currentTimeMillis(), end) == -1) {
                event.setCancelled(true);
                player.sendActionBar(Component.text("你正處於深淵禁錮狀態，無法使用終界珍珠！", NamedTextColor.RED));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.5f);
                return;
            }
        }

        if (!isSpecialEye(item)) return;
        event.setCancelled(true);

        UUID uid = player.getUniqueId();
        if (channeling.contains(uid)) {
            player.sendActionBar(Component.text("正在蓄力死亡凝視中...", NamedTextColor.DARK_PURPLE));
            return;
        }

        long now = System.currentTimeMillis();
        if (cooldowns.containsKey(uid)) {
            long elapsed = now - cooldowns.get(uid);
            if (Long.compare(elapsed, COOLDOWN_MS) == -1) {
                player.sendActionBar(Component.text(String.format("冷卻中，請等待 %.1f 秒", (COOLDOWN_MS - elapsed) / 1000.0), NamedTextColor.RED));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.6f);
                return;
            }
        }

        List<LivingEntity> lockedTargets = findTargets(player);
        if (lockedTargets.isEmpty()) {
            player.sendActionBar(Component.text("半徑 50 格內沒有目標，未觸發技能", NamedTextColor.GRAY));
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.8f);
            return;
        }

        cooldowns.put(uid, now);
        player.setCooldown(Material.ENDER_EYE, 600);
        channeling.add(uid);

        final int[] ticks = {0};
        getServer().getScheduler().runTaskTimer(this, task -> {
            if (!player.isOnline() || player.isDead()) { channeling.remove(uid); task.cancel(); return; }
            if (ticks[0] == 100) { channeling.remove(uid); task.cancel(); executeSkill(player, lockedTargets); return; }

            Location loc = player.getLocation();
            World w = player.getWorld();
            SkillEffects.spawnCharge(w, loc, ticks[0]);

            for (LivingEntity t : lockedTargets) {
                if (t.isValid() && !t.isDead()) {
                    t.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 30, 0, false, false));
                    SkillEffects.spawnPreLock(t.getWorld(), t.getLocation(), ticks[0]);
                }
            }

            if (ticks[0] % 20 == 0) {
                int secLeft = 5 - (ticks[0] / 20);
                float pitch = 0.7f + (ticks[0] / 100.0f) * 0.9f;
                w.playSound(loc, Sound.BLOCK_BEACON_AMBIENT, 1.0f, pitch);
                w.playSound(loc, Sound.ENTITY_WARDEN_HEARTBEAT, 1.0f, pitch);
                player.sendActionBar(Component.text("深淵凝視蓄力中... " + secLeft + " 秒（已鎖定 " + lockedTargets.size() + " 名目標）", NamedTextColor.LIGHT_PURPLE));
                for (LivingEntity t : lockedTargets) {
                    if (t instanceof Player tp && tp.isOnline()) {
                        tp.playSound(tp.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 1.0f, pitch);
                        tp.sendActionBar(Component.text("警告：你已被死亡凝視鎖定！(" + secLeft + " 秒)", NamedTextColor.DARK_RED));
                    }
                }
            }
            ticks[0] += 5;
        }, 0L, 5L);
    }

    private void executeSkill(Player caster, List<LivingEntity> targets) {
        World world = caster.getWorld();
        Location cLoc = caster.getLocation();
        world.playSound(cLoc, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.2f, 1.1f);
        world.playSound(cLoc, Sound.ENTITY_ILLUSIONER_CAST_SPELL, 1.0f, 0.8f);
        SkillEffects.spawnRing(world, cLoc);

        String casterUuidStr = caster.getUniqueId().toString();
        long lockEnd = System.currentTimeMillis() + 3000L;
        int hitCount = 0;

        for (LivingEntity target : targets) {
            if (!target.isValid() || target.isDead()) continue;
            hitCount++;
            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 249, false, true));
            target.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 60, 249, false, true));
            target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, 0, false, true));
            if (target instanceof Player tp) {
                silencedUntil.put(tp.getUniqueId(), lockEnd);
                tp.setCooldown(Material.ENDER_PEARL, 60);
                if (tp.isGliding()) tp.setGliding(false);
            }
            world.playSound(target.getLocation(), Sound.ENTITY_ELDER_GUARDIAN_CURSE, 0.8f, 1.5f);
            SkillEffects.spawnBeam(world, cLoc, target.getLocation());
            SkillEffects.spawnLock(world, target.getLocation());
            SkillEffects.startTargetAura(this, target, 60);

            target.damage(50.0, caster);
            if (target instanceof Player victim && victim.isDead()) {
                getServer().broadcast(Component.text(victim.getName() + "遭受到死亡凝視了"));
            }

            DragonFireball fb = world.spawn(target.getLocation().add(0, 3.5, 0), DragonFireball.class);
            fb.setShooter(caster);
            fb.setDirection(new Vector(0, -1, 0));
            fb.setVelocity(new Vector(0, -0.9, 0));
            fb.getPersistentDataContainer().set(fireballKey, PersistentDataType.BYTE, (byte) 1);
            fb.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, casterUuidStr);
        }
        caster.sendActionBar(Component.text("死亡凝視已降臨！擊中了 " + hitCount + " 個目標", NamedTextColor.DARK_PURPLE));
    }

    @EventHandler
    public void onHit(ProjectileHitEvent event) {
        if (event.getEntity() instanceof DragonFireball fb && fb.getPersistentDataContainer().has(fireballKey, PersistentDataType.BYTE)) {
            String uuidStr = fb.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
            UUID ownerUuid = uuidStr != null ? UUID.fromString(uuidStr) : null;
            SkillEffects.spawnCloud(this, fb, ownerUuid);
        }
    }
}


