
package com.example.chessmod.command;

import com.example.chessmod.engine.Color;
import com.example.chessmod.engine.Game;
import com.example.chessmod.game.BoardRenderer;
import com.example.chessmod.game.ChessMatch;
import com.example.chessmod.game.MatchManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Random;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ChessCommand {

    private static final Random RANDOM = new Random();

    private ChessCommand() {
    }

    public static void register(
            CommandDispatcher<CommandSourceStack> dispatcher
    ) {
        dispatcher.register(
                Commands.literal("chess")
                        .then(
                                Commands.literal("challenge")
                                        .then(
                                                Commands.argument(
                                                        "player",
                                                        EntityArgument.player()
                                                ).executes(
                                                        ChessCommand::challenge
                                                )
                                        )
                        )
                        .then(
                                Commands.literal("accept")
                                        .executes(ChessCommand::accept)
                        )
                        .then(
                                Commands.literal("decline")
                                        .executes(ChessCommand::decline)
                        )
                        .then(
                                Commands.literal("move")
                                        .then(
                                                Commands.argument(
                                                        "move",
                                                        StringArgumentType.word()
                                                ).executes(
                                                        ChessCommand::move
                                                )
                                        )
                        )
                        .then(
                                Commands.literal("board")
                                        .executes(ChessCommand::board)
                        )
                        .then(
                                Commands.literal("moves")
                                        .executes(ChessCommand::moves)
                        )
                        .then(
                                Commands.literal("draw")
                                        .executes(ChessCommand::draw)
                        )
                        .then(
                                Commands.literal("resign")
                                        .executes(ChessCommand::resign)
                        )
                        .then(
                                Commands.literal("list")
                                        .executes(ChessCommand::list)
                        )
                        .then(
                                Commands.literal("help")
                                        .executes(ChessCommand::help)
                        )
                        .executes(ChessCommand::help)
        );
    }

    private static int challenge(
            CommandContext<CommandSourceStack> context
    ) throws CommandSyntaxException {
        ServerPlayer self =
                context.getSource().getPlayerOrException();

        ServerPlayer target =
                EntityArgument.getPlayer(context, "player");

        if (self.getUUID().equals(target.getUUID())) {
            return fail(
                    context,
                    "Non puoi sfidare te stesso."
            );
        }

        if (MatchManager.isPlaying(self.getUUID())) {
            return fail(
                    context,
                    "Sei gia' in partita. Usa /chess resign per abbandonare."
            );
        }

        if (MatchManager.isPlaying(target.getUUID())) {
            return fail(
                    context,
                    target.getGameProfile().getName()
                            + " e' gia' in partita."
            );
        }

        MatchManager.challenge(
                self.getUUID(),
                target.getUUID()
        );

        context.getSource().sendSuccess(
                () -> info(
                        "Sfida inviata a "
                                + target.getGameProfile().getName()
                                + "."
                ),
                false
        );

        target.sendSystemMessage(
                info(
                        self.getGameProfile().getName()
                                + " ti sfida a scacchi. "
                                + "Usa /chess accept oppure /chess decline."
                )
        );

        return 1;
    }

    private static int accept(
            CommandContext<CommandSourceStack> context
    ) throws CommandSyntaxException {
        ServerPlayer self =
                context.getSource().getPlayerOrException();

        UUID challengerId =
                MatchManager.challengerOf(self.getUUID());

        if (challengerId == null) {
            return fail(
                    context,
                    "Non hai nessuna sfida in sospeso."
            );
        }

        MinecraftServer server =
                context.getSource().getServer();

        ServerPlayer challenger =
                server.getPlayerList().getPlayer(challengerId);

        if (challenger == null) {
            MatchManager.clearChallenge(self.getUUID());

            return fail(
                    context,
                    "Chi ti ha sfidato non e' piu' online."
            );
        }

        if (MatchManager.isPlaying(self.getUUID())
                || MatchManager.isPlaying(challengerId)) {
            MatchManager.clearChallenge(self.getUUID());

            return fail(
                    context,
                    "Uno dei due giocatori ha gia' iniziato un'altra partita."
            );
        }

        MatchManager.clearChallenge(self.getUUID());

        boolean challengerIsWhite =
                RANDOM.nextBoolean();

        ChessMatch match;

        if (challengerIsWhite) {
            match = new ChessMatch(
                    challengerId,
                    challenger.getGameProfile().getName(),
                    self.getUUID(),
                    self.getGameProfile().getName()
            );
        } else {
            match = new ChessMatch(
                    self.getUUID(),
                    self.getGameProfile().getName(),
                    challengerId,
                    challenger.getGameProfile().getName()
            );
        }

        MatchManager.start(match);

        broadcast(
                server,
                match,
                highlight(
                        "Partita iniziata: "
                                + match.whiteName()
                                + " gioca con il Bianco, "
                                + match.blackName()
                                + " con il Nero."
                )
        );

        sendBoardToBoth(server, match);

        return 1;
    }

    private static int decline(
            CommandContext<CommandSourceStack> context
    ) throws CommandSyntaxException {
        ServerPlayer self =
                context.getSource().getPlayerOrException();

        UUID challengerId =
                MatchManager.challengerOf(self.getUUID());

        if (challengerId == null) {
            return fail(
                    context,
                    "Non hai nessuna sfida in sospeso."
            );
        }

        MatchManager.clearChallenge(self.getUUID());

        ServerPlayer challenger =
                context.getSource()
                        .getServer()
                        .getPlayerList()
                        .getPlayer(challengerId);

        if (challenger != null) {
            challenger.sendSystemMessage(
                    info(
                            self.getGameProfile().getName()
                                    + " ha rifiutato la sfida."
                    )
            );
        }

        context.getSource().sendSuccess(
                () -> info("Sfida rifiutata."),
                false
        );

        return 1;
    }

    private static int move(
            CommandContext<CommandSourceStack> context
    ) throws CommandSyntaxException {
        ServerPlayer self =
                context.getSource().getPlayerOrException();

        ChessMatch match =
                MatchManager.matchOf(self.getUUID());

        if (match == null) {
            return fail(
                    context,
                    "Non sei in partita. Usa /chess challenge <giocatore>."
            );
        }

        Game game = match.game();
        Color myColor = match.colorOf(self.getUUID());

        if (game.sideToMove() != myColor) {
            return fail(
                    context,
                    "Non e' il tuo turno: tocca al "
                            + game.sideToMove().italian()
                            + "."
            );
        }

        String notation =
                StringArgumentType.getString(context, "move");

        Game.MoveResult result =
                game.play(notation);

        if (!result.accepted()) {
            return fail(context, result.message());
        }

        match.clearDrawOffer();

        MinecraftServer server =
                context.getSource().getServer();

        broadcast(
                server,
                match,
                info(
                        match.nameOf(myColor)
                                + " ("
                                + myColor.italian()
                                + ") gioca "
                                + result.message()
                )
        );

        sendBoardToBoth(server, match);

        if (game.finished()) {
            broadcast(
                    server,
                    match,
                    highlight(
                            "Partita terminata: "
                                    + game.resultText()
                    )
            );

            MatchManager.end(match);
        }

        return 1;
    }

    private static int board(
            CommandContext<CommandSourceStack> context
    ) throws CommandSyntaxException {
        ServerPlayer self =
                context.getSource().getPlayerOrException();

        ChessMatch match =
                MatchManager.matchOf(self.getUUID());

        if (match == null) {
            return fail(
                    context,
                    "Non sei in partita."
            );
        }

        self.sendSystemMessage(
                boardMessage(
                        match,
                        match.colorOf(self.getUUID())
                )
        );

        return 1;
    }

    private static int moves(
            CommandContext<CommandSourceStack> context
    ) throws CommandSyntaxException {
        ServerPlayer self =
                context.getSource().getPlayerOrException();

        ChessMatch match =
                MatchManager.matchOf(self.getUUID());

        if (match == null) {
            return fail(
                    context,
                    "Non sei in partita."
            );
        }

        var log = match.game().moveLog();

        if (log.isEmpty()) {
            self.sendSystemMessage(
                    info("Nessuna mossa giocata.")
            );

            return 1;
        }

        StringBuilder builder =
                new StringBuilder("Mosse:");

        for (int index = 0; index < log.size(); index++) {
            if (index % 2 == 0) {
                builder.append(' ')
                        .append(index / 2 + 1)
                        .append('.');
            }

            builder.append(' ')
                    .append(log.get(index));
        }

        self.sendSystemMessage(
                info(builder.toString())
        );

        return 1;
    }

    private static int draw(
            CommandContext<CommandSourceStack> context
    ) throws CommandSyntaxException {
        ServerPlayer self =
                context.getSource().getPlayerOrException();

        ChessMatch match =
                MatchManager.matchOf(self.getUUID());

        if (match == null) {
            return fail(
                    context,
                    "Non sei in partita."
            );
        }

        MinecraftServer server =
                context.getSource().getServer();

        UUID pending =
                match.drawOfferBy();

        if (pending != null
                && !pending.equals(self.getUUID())) {
            match.game().agreeDraw();

            broadcast(
                    server,
                    match,
                    highlight("Patta per accordo.")
            );

            MatchManager.end(match);

            return 1;
        }

        if (pending != null) {
            return fail(
                    context,
                    "Hai gia' proposto la patta. Aspetta la risposta."
            );
        }

        match.setDrawOfferBy(self.getUUID());

        broadcast(
                server,
                match,
                info(
                        self.getGameProfile().getName()
                                + " propone la patta. "
                                + "L'avversario puo' accettare con /chess draw."
                )
        );

        return 1;
    }

    private static int resign(
            CommandContext<CommandSourceStack> context
    ) throws CommandSyntaxException {
        ServerPlayer self =
                context.getSource().getPlayerOrException();

        ChessMatch match =
                MatchManager.matchOf(self.getUUID());

        if (match == null) {
            return fail(
                    context,
                    "Non sei in partita."
            );
        }

        Color myColor =
                match.colorOf(self.getUUID());

        match.game().resign(myColor);

        MinecraftServer server =
                context.getSource().getServer();

        broadcast(
                server,
                match,
                highlight(
                        self.getGameProfile().getName()
                                + " abbandona. "
                                + match.game().resultText()
                                + "."
                )
        );

        MatchManager.end(match);

        return 1;
    }

    private static int list(
            CommandContext<CommandSourceStack> context
    ) {
        var matches =
                MatchManager.activeMatches();

        if (matches.isEmpty()) {
            context.getSource().sendSuccess(
                    () -> info("Nessuna partita in corso."),
                    false
            );

            return 1;
        }

        StringBuilder builder =
                new StringBuilder("Partite in corso:");

        for (ChessMatch match : matches) {
            builder.append("\n  ")
                    .append(match.whiteName())
                    .append(" vs ")
                    .append(match.blackName())
                    .append("  (tocca al ")
                    .append(match.game().sideToMove().italian())
                    .append(')');
        }

        String text = builder.toString();

        context.getSource().sendSuccess(
                () -> info(text),
                false
        );

        return 1;
    }

    private static int help(
            CommandContext<CommandSourceStack> context
    ) {
        String text = """
                Comandi ChessMod:
                  /chess challenge <giocatore>  sfida qualcuno
                  /chess accept                 accetta la sfida
                  /chess decline                rifiuta la sfida
                  /chess move <mossa>           muove, es. e2e4 oppure e7e8q
                  /chess board                  mostra la scacchiera
                  /chess moves                  elenco delle mosse giocate
                  /chess draw                   propone o accetta la patta
                  /chess resign                 abbandona
                  /chess list                   partite in corso

                Arrocco:
                  e1g1 = arrocco corto bianco
                  e1c1 = arrocco lungo bianco
                  e8g8 = arrocco corto nero
                  e8c8 = arrocco lungo nero
                """;

        context.getSource().sendSuccess(
                () -> info(text),
                false
        );

        return 1;
    }

    private static void sendBoardToBoth(
            MinecraftServer server,
            ChessMatch match
    ) {
        ServerPlayer white =
                server.getPlayerList().getPlayer(match.white());

        ServerPlayer black =
                server.getPlayerList().getPlayer(match.black());

        if (white != null) {
            white.sendSystemMessage(
                    boardMessage(match, Color.WHITE)
            );
        }

        if (black != null) {
            black.sendSystemMessage(
                    boardMessage(match, Color.BLACK)
            );
        }
    }

    private static Component boardMessage(
            ChessMatch match,
            Color perspective
    ) {
        Game game = match.game();

        StringBuilder builder =
                new StringBuilder("\n");

        builder.append(
                BoardRenderer.render(
                        game.position(),
                        perspective
                )
        ).append('\n');

        if (game.finished()) {
            builder.append(game.resultText());
        } else {
            builder.append("Tocca al ")
                    .append(game.sideToMove().italian());

            if (game.inCheck()) {
                builder.append(" - scacco");
            }
        }

        return Component.literal(builder.toString())
                .withStyle(ChatFormatting.WHITE);
    }

    private static void broadcast(
            MinecraftServer server,
            ChessMatch match,
            Component message
    ) {
        ServerPlayer white =
                server.getPlayerList().getPlayer(match.white());

        ServerPlayer black =
                server.getPlayerList().getPlayer(match.black());

        if (white != null) {
            white.sendSystemMessage(message);
        }

        if (black != null) {
            black.sendSystemMessage(message);
        }
    }

    private static Component info(String text) {
        return Component.literal(text)
                .withStyle(ChatFormatting.GRAY);
    }

    private static Component highlight(String text) {
        return Component.literal(text)
                .withStyle(ChatFormatting.GOLD);
    }

    private static int fail(
            CommandContext<CommandSourceStack> context,
            String text
    ) {
        context.getSource().sendFailure(
                Component.literal(text)
                        .withStyle(ChatFormatting.RED)
        );

        return 0;
    }
}
