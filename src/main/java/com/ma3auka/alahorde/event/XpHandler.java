package com.ma3auka.alahorde.event;

import com.ma3auka.alahorde.AlaHorde;
import com.ma3auka.alahorde.attachment.AlaHordeAttachments;
import com.ma3auka.alahorde.util.HordeConfigCache;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;

/**
 * Multiplies XP drop based on the level the mob was spawned at (read from the
 * SPAWNED_LEVEL attachment, NOT the current global level — the global one may have ticked
 * up between spawn and death and that should not retroactively buff this mob's XP).
 *
 * Formula (PRD §2.3): drop * (1 + (spawnedLevel - 1) * xpMultiplierPerLevel)
 */
@EventBusSubscriber(modid = AlaHorde.MODID)
public final class XpHandler {
    private XpHandler() {}

    @SubscribeEvent
    public static void onXpDrop(LivingExperienceDropEvent event) {
        HordeConfigCache.Snapshot cfg = HordeConfigCache.get();
        if (!cfg.enabled()) return;

        LivingEntity dead = event.getEntity();
        // AttachmentType<Integer> with default supplier () -> 0 never returns null.
        // Legacy mobs spawned before the mod was installed get the default 0 → skipped here.
        int spawnedLevel = dead.getData(AlaHordeAttachments.SPAWNED_LEVEL.get());
        if (spawnedLevel <= 1) return;

        int over = spawnedLevel - 1;
        double multiplier = 1.0 + over * cfg.xpMultiplierPerLevel();

        int original = event.getDroppedExperience();
        int scaled = (int) Math.round(original * multiplier);
        event.setDroppedExperience(scaled);
    }
}
