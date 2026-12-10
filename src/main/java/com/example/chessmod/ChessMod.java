
package com.example.chessmod;

import com.example.chessmod.command.ChessCommand;
import com.example.chessmod.game.MatchManager;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.slf4j.Logger;

@Mod(ChessMod.MODID)
public final class ChessMod {

    public static final String MODID = "chessmod";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ChessMod(
            IEventBus modEventBus,
            ModContainer modContainer
    ) {
        NeoForge.EVENT_BUS.register(this);
        LOGGER.info("ChessMod loaded.");
    }

    @SubscribeEvent
    public void onRegisterCommands(
            RegisterCommandsEvent event
    ) {
        ChessCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onServerStopped(
            ServerStoppedEvent event
    ) {
        MatchManager.clearAll();
    }
}
