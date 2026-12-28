package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.endlessheavens.board.BoardBlock;
import dev.endlessheavens.board.BoardEntity;
import dev.endlessheavens.board.Chess;
import dev.endlessheavens.block.OrnamentBlock;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** The stones and pieces on a table. Where the lines are is written down in boards() in tools/wonders.py. */
class BoardRenderer implements BlockEntityRenderer<BoardEntity> {
    static final String[] PIECES = {"", "pawn", "knight", "bishop", "rook", "queen", "king"};

    BoardRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(BoardEntity e, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        boolean go = e.game() == BoardBlock.Game.GO;
        byte[] cells = e.position().cells;
        int n = go ? 9 : 8;
        pose.pushPose();
        Shapes.turn(pose, e.getBlockState().getValue(OrnamentBlock.FACING));
        for (int i = 0; i < cells.length; i++) {
            int c = cells[i];
            if (c == 0) continue;
            pose.pushPose();
            pose.translate(at(go, i % n), 9 / 16.0, at(go, i / n));
            if (!go && Chess.side(c) == 1) pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate(-0.5, 0, -0.5);
            Shapes.draw(go ? c == 1 ? "block/piece_stone_black" : "block/piece_stone_white" : "block/piece_" + PIECES[Chess.kind(c)] + (Chess.side(c) == 0 ? "_jade" : "_red"), pose, buffers, light);
            pose.popPose();
        }
        pose.popPose();
    }

    private static double at(boolean go, int i) { return (1.5 + (go ? 12 + 13 * i : 15 + 14 * i) / 128.0 * 13) / 16; }

    @Override
    public int getViewDistance() { return 32; }
}
