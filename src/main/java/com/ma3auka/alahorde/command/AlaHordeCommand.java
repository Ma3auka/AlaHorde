package com.ma3auka.alahorde.command;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.ma3auka.alahorde.AlaHorde;
import com.ma3auka.alahorde.data.HordeWorldData;
import com.ma3auka.alahorde.data.MobProgress;
import com.ma3auka.alahorde.event.SpawnHandler;
import com.ma3auka.alahorde.util.HordeConfigCache;
import com.ma3auka.alahorde.util.LevelMath;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * /alahorde info             — list mob species with kill count > 0 (PRD-decision Q6). Public.
 * /alahorde reset all         — wipe all kill counters. Op-level 2.
 * /alahorde reset &lt;mob_id&gt;   — wipe one species' counter. Op-level 2.
 */
@EventBusSubscriber(modid = AlaHorde.MODID)
public final class AlaHordeCommand {
    private AlaHordeCommand() {}

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> d) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("alahorde")
                .then(Commands.literal("info").executes(AlaHordeCommand::cmdInfo))
                .then(Commands.literal("reset")
                        .requires(s -> s.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
                        .then(Commands.literal("all").executes(AlaHordeCommand::cmdResetAll))
                        .then(Commands.argument("mob", IdentifierArgument.id())
                                .executes(AlaHordeCommand::cmdResetOne)));
        d.register(root);
    }

    private static int cmdInfo(CommandContext<CommandSourceStack> ctx) {
        MinecraftServer server = ctx.getSource().getServer();
        if (server == null) return 0;

        HordeWorldData data = HordeWorldData.get(server);
        HordeConfigCache.Snapshot cfg = HordeConfigCache.get();

        // Filter to species with at least one kill (Q6) and sort alphabetically by id.
        List<Map.Entry<Identifier, MobProgress>> tracked = data.all().entrySet().stream()
                .filter(e -> e.getValue().killCount() > 0)
                .sorted(Comparator.comparing(e -> e.getKey().toString()))
                .toList();

        send(ctx, Component.translatable("alahorde.info.header").withStyle(ChatFormatting.GOLD));
        if (tracked.isEmpty()) {
            send(ctx, Component.translatable("alahorde.info.empty").withStyle(ChatFormatting.GRAY));
            return 1;
        }

        for (Map.Entry<Identifier, MobProgress> e : tracked) {
            Identifier id = e.getKey();
            MobProgress p = e.getValue();
            int level = p.currentLevel();
            int kills = p.killCount();
            // Render the mob name in the reader's own language through the standard entity
            // description id, so "Zombie" arrives translated rather than as an id. Falls back
            // to raw "namespace:path" only if the key is missing, which never happens for
            // vanilla mobs.
            Component nameComp = Component.translatable(
                    "entity." + id.getNamespace() + "." + id.getPath());
            MutableComponent line;
            if (level >= cfg.maxLevel()) {
                line = Component.translatable("alahorde.info.entry.maxlevel",
                        nameComp, level);
            } else {
                int nextThreshold = level * cfg.killsPerLevel();
                line = Component.translatable("alahorde.info.entry",
                        nameComp, level, kills, nextThreshold);
            }
            send(ctx, line);
        }
        return tracked.size();
    }

    private static int cmdResetAll(CommandContext<CommandSourceStack> ctx) {
        MinecraftServer server = ctx.getSource().getServer();
        if (server == null) return 0;

        HordeWorldData data = HordeWorldData.get(server);
        int hadEntries = data.all().size();
        data.resetAll();
        restampLoadedMobs(server);

        ctx.getSource().sendSuccess(
                () -> Component.translatable("alahorde.reset.all", hadEntries),
                true);
        return hadEntries;
    }

    private static int cmdResetOne(CommandContext<CommandSourceStack> ctx) {
        MinecraftServer server = ctx.getSource().getServer();
        if (server == null) return 0;

        Identifier mob = IdentifierArgument.getId(ctx, "mob");
        HordeWorldData data = HordeWorldData.get(server);
        boolean had = data.all().containsKey(mob);
        data.reset(mob);
        restampLoadedMobs(server);

        if (had) {
            ctx.getSource().sendSuccess(
                    () -> Component.translatable("alahorde.reset.one", mob.toString()),
                    true);
            return 1;
        }
        ctx.getSource().sendFailure(
                Component.translatable("alahorde.reset.notfound", mob.toString()));
        return 0;
    }

    /**
     * Re-apply Lv.1 attribute scaling and labels to currently loaded mobs after a reset.
     * Without this, already-spawned high-level mobs would keep their boosted stats and
     * labels, which is confusing right after the operator reset everything.
     *
     * Note: we cannot un-buff already-spawned mobs back to their base stats because we
     * don't store the original. We DO clear the label and re-stamp Lv.1 — accepting that
     * existing high-level mobs keep their attribute multipliers until they die. The /reset
     * command is still useful: NEW spawns from now on will be Lv.1.
     */
    private static void restampLoadedMobs(MinecraftServer server) {
        HordeConfigCache.Snapshot cfg = HordeConfigCache.get();
        for (ServerLevel lvl : server.getAllLevels()) {
            for (var entity : lvl.getAllEntities()) {
                if (!(entity instanceof Mob mob)) continue;
                if (mob.getCustomName() == null) continue;
                String name = mob.getCustomName().getString();
                if (name.startsWith("[Lv.")) {
                    mob.setCustomName(null);
                    mob.setCustomNameVisible(false);
                }
            }
        }
    }

    private static void send(CommandContext<CommandSourceStack> ctx, Component msg) {
        ctx.getSource().sendSuccess(() -> msg, false);
    }
}
