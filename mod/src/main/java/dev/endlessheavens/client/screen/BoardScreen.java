package dev.endlessheavens.client.screen;

import dev.endlessheavens.board.BoardBlock;
import dev.endlessheavens.board.BoardEntity;
import dev.endlessheavens.board.Chess;
import dev.endlessheavens.board.Go;
import dev.endlessheavens.board.Position;
import dev.endlessheavens.network.Network;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** Go and chess. The list of moves comes from the server; the rules are the same on both sides. */
public class BoardScreen extends Screen implements Ui.Framed {
    private static final int W = 346, H = 220, BOARD = 190;
    private static final String[] PIECES = {"", "pawn", "knight", "bishop", "rook", "queen", "king"};
    private static BlockPos closed = BlockPos.ZERO;
    private static long closedAt;

    private Network.BoardPayload board;
    private Position position;
    private List<Integer> open = List.of();
    private int left, top, last = -1, chosen = -1, promoting = -1;
    private boolean sure;
    private InkButton pass, resign;

    public BoardScreen(Network.BoardPayload board) {
        super(Component.empty());
        read(board);
    }

    /** News about a table that was left a moment ago. */
    public static boolean isDismissed(Network.BoardPayload b) { return b.pos().equals(closed) && System.currentTimeMillis() - closedAt < 400; }

    private boolean go() { return board.game() == BoardBlock.Game.GO.ordinal(); }
    private boolean mine() { return board.result() < 0 && position.turn == board.side(); }
    private static Component text(String key, Object... args) { return Component.translatable("screen.endlessheavens.board." + key, args); }

    private void read(Network.BoardPayload b) {
        board = b;
        position = BoardBlock.Game.values()[b.game()].start();
        last = -1;
        for (int m : b.moves()) {
            position = position.play(m);
            last = m;
        }
        chosen = promoting = -1;
        open = mine() ? position.moves() : List.of();
    }

    public void update(Network.BoardPayload b) {
        boolean moved = b.moves().size() != board.moves().size();
        read(b);
        if (moved) sure = false;
        buttons();
        if (b.result() >= 0 && minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(b.result() == b.side() ? SoundEvents.PLAYER_LEVELUP : SoundEvents.BELL_BLOCK, 1, 0.6F));
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = Math.max(10, (height - H) / 2 + 4);
        int x = left + 218;
        pass = addRenderableWidget(new InkButton(x, top + H - 74, 116, 18, text("pass"), () -> send(Go.PASS)));
        resign = addRenderableWidget(new InkButton(x, top + H - 53, 116, 18, text("resign"), () -> {
            if (sure) send(BoardEntity.RESIGN);
            sure = !sure;
            buttons();
        }));
        addRenderableWidget(new InkButton(x, top + H - 32, 116, 18, text("leave"), this::onClose));
        buttons();
    }

    private void buttons() {
        if (pass == null) return;
        pass.visible = go() && board.side() >= 0;
        pass.active = mine();
        resign.visible = board.side() >= 0;
        resign.active = board.result() < 0;
        resign.setMessage(text(sure ? "sure" : "resign"));
    }

    private void send(int move) {
        Network.send(Network.Action.BOARD, move, 0);
        open = List.of();
        chosen = promoting = -1;
    }

    // --- The board ---

    private int bx() { return left + 14; }
    private int by() { return top + 18; }
    /** Where a place lies on the screen. Chess is seen from one's own side. */
    private float at(int i) { return go() ? BOARD * (12 + 13 * i) / 128F : BOARD * (15 + 14 * i) / 128F; }
    private int seen(int i) { return go() ? i : board.side() == 1 ? 63 - i : i; }

    private int under(double mx, double my) {
        int n = go() ? 9 : 8;
        double x = (mx - bx()) * 128 / BOARD, y = (my - by()) * 128 / BOARD;
        int cx = (int) Math.floor(go() ? (x - 5.5) / 13 : (x - 8) / 14), cy = (int) Math.floor(go() ? (y - 5.5) / 13 : (y - 8) / 14);
        return cx < 0 || cy < 0 || cx >= n || cy >= n ? -1 : seen(cx + cy * n);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderTransparentBackground(g);
        Ui.panel(g, left, top, W, H);
        Ui.plate(g, text("title." + (go() ? "go" : "chess")), left + W / 2, top - 9);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        g.fill(bx() - 2, by() - 2, bx() + BOARD + 2, by() + BOARD + 2, 0xFF3A2418);
        Ui.picture(g, "board/" + (go() ? "go" : "chess"), bx(), by(), BOARD, BOARD);
        int n = go() ? 9 : 8, over = promoting >= 0 ? -1 : under(mx, my);
        if (!go()) {
            if (last >= 0) for (int f : new int[] {last & 63, last >> 6 & 63}) field(g, f, 0x60E8C048);
            if (((Chess) position).inCheck()) for (int i = 0; i < 64; i++) if (Chess.kind(position.cells[i]) == Chess.KING && Chess.side(position.cells[i]) == position.turn) field(g, i, 0x90D83028);
            if (chosen >= 0) field(g, chosen, 0x8050C890);
        }
        for (int i = 0; i < n * n; i++) {
            int c = position.cells[i], s = seen(i);
            if (c == 0) continue;
            piece(g, c, at(s % n), at(s / n), 1);
        }
        if (go()) {
            if (last >= 0 && last < Go.PASS) {
                int x = bx() + Math.round(at(last % n)), y = by() + Math.round(at(last / n));
                g.fill(x - 2, y - 2, x + 2, y + 2, 0xFFD83A30);
            }
            if (over >= 0 && open.contains(over)) piece(g, position.turn + 1, at(over % n), at(over / n), 0.5F);
        } else if (chosen >= 0) for (int m : open) if ((m & 63) == chosen && m >> 12 == 0) {
            int s = seen(m >> 6 & 63), x = bx() + Math.round(at(s % 8)), y = by() + Math.round(at(s / 8)), r = position.cells[m >> 6 & 63] == 0 ? 3 : 9;
            if (r == 3) g.fill(x - 3, y - 3, x + 3, y + 3, 0xB0308860);
            else g.renderOutline(x - r, y - r, 2 * r, 2 * r, 0xFFD84830);
        }
        side(g);
        if (promoting >= 0) promotion(g, mx, my);
    }

    private void field(GuiGraphics g, int i, int color) {
        int s = seen(i), x = bx() + Math.round(BOARD * (8 + 14 * (s % 8)) / 128F), y = by() + Math.round(BOARD * (8 + 14 * (s / 8)) / 128F);
        g.fill(x, y, x + Math.round(BOARD * 14 / 128F), y + Math.round(BOARD * 14 / 128F), color);
    }

    private void piece(GuiGraphics g, int c, float x, float y, float alpha) {
        int size = go() ? 19 : 20;
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.setColor(1, 1, 1, alpha);
        Ui.picture(g, "board/" + (go() ? c == 1 ? "black" : "white" : PIECES[Chess.kind(c)] + (Chess.side(c) == 0 ? "_jade" : "_red")), bx() + Math.round(x - size / 2F), by() + Math.round(y - size / 2F), size, size);
        g.setColor(1, 1, 1, 1);
    }

    private void side(GuiGraphics g) {
        int x = left + 216, w = 120, y = top + 18;
        for (int s = 0; s < 2; s++) {
            boolean turn = board.result() < 0 && position.turn == s;
            Ui.inset(g, x, y, w, 32);
            if (turn) g.renderOutline(x, y, w, 32, Ui.GOLD);
            Ui.picture(g, "board/" + (go() ? s == 0 ? "black" : "white" : s == 0 ? "king_jade" : "king_red"), x + 6, y + 7, 18, 18);
            Ui.line(g, s == 0 ? board.first() : board.second(), x + 29, y + 6, w - 34, s == board.side() ? Ui.GOLD : Ui.TEXT);
            Ui.small(g, position instanceof Go p ? text("taken", p.taken[s]) : text(s == 0 ? "jade" : "red"), x + 29, y + 19, Ui.MUTED, false);
            y += 36;
        }
        y += 2;
        Component state = board.result() >= 0 ? board.result() == Position.DRAW ? text("drawn") : board.side() < 0 ? text("won", board.result() == 0 ? board.first() : board.second()) : text(board.result() == board.side() ? "you_won" : "you_lost")
                : board.side() < 0 ? text("watching") : mine() ? text(!go() && ((Chess) position).inCheck() ? "check" : "your_turn") : text("thinking");
        y = Ui.paragraph(g, state, x + 2, y, w - 4, board.result() >= 0 ? board.result() == board.side() ? Ui.GOOD : Ui.GOLD : mine() ? Ui.GOLD : Ui.MUTED);
        if (go() && last == Go.PASS && board.result() < 0) y = Ui.paragraph(g, text("passed"), x + 2, y, w - 4, Ui.TEXT);
        if (board.result() >= 0) Ui.paragraph(g, board.note(), x + 2, y + 1, w - 4, Ui.MUTED);
        else if (board.stake() > 0) Ui.paragraph(g, text("pot", 2 * board.stake()), x + 2, y + 1, w - 4, Ui.MUTED);
    }

    private static final int[] BECOME = {0, Chess.ROOK, Chess.BISHOP, Chess.KNIGHT};

    private void promotion(GuiGraphics g, int mx, int my) {
        int x = bx() + BOARD / 2 - 54, y = by() + BOARD / 2 - 16;
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        Ui.panel(g, x, y, 108, 32);
        for (int i = 0; i < 4; i++) {
            int px = x + 6 + i * 25;
            if (Ui.over(mx, my, px, y + 5, 22, 22)) g.fill(px, y + 5, px + 22, y + 27, 0x60E8C048);
            Ui.picture(g, "board/" + PIECES[BECOME[i] == 0 ? Chess.QUEEN : BECOME[i]] + (position.turn == 0 ? "_jade" : "_red"), px + 1, y + 6, 20, 20);
        }
        g.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (promoting >= 0) {
            int x = bx() + BOARD / 2 - 54, y = by() + BOARD / 2 - 16, move = promoting;
            promoting = -1;
            for (int i = 0; i < 4; i++) if (Ui.over(mx, my, x + 6 + i * 25, y + 5, 22, 22)) send(move + 4096 * BECOME[i]);
            return true;
        }
        int at = under(mx, my);
        if (at < 0 || !mine()) return super.mouseClicked(mx, my, button);
        if (go()) {
            if (open.contains(at)) send(at);
            return true;
        }
        int move = chosen + 64 * at;
        if (chosen >= 0 && open.contains(move)) {
            if (open.contains(move + 4096 * Chess.ROOK)) promoting = move;
            else send(move);
            return true;
        }
        int c = position.cells[at];
        chosen = c != 0 && Chess.side(c) == position.turn && at != chosen ? at : -1;
        return true;
    }

    /** For the pictures that are taken automatically. */
    public List<Integer> choices() { return new ArrayList<>(open); }

    @Override
    public void removed() {
        closed = board.pos();
        closedAt = System.currentTimeMillis();
        if (minecraft.getConnection() != null) Network.send(Network.Action.BOARD, BoardEntity.CLOSE, 0);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
