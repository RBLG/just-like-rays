package teluri.mods.jlrays.light;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3i;
import teluri.mods.jlrays.data.AbsDataLayer;
import teluri.mods.jlrays.light.misc.IBlockStateProvider;
import teluri.mods.jlrays.light.misc.SectionUpdate;
import teluri.mods.jlrays.light.misc.TaskCache;
import teluri.mods.jlrays.light.sight.misc.AlphaHolder;
import teluri.mods.jlrays.light.sight.misc.Quadrant;
import teluri.mods.jlrays.misc.DullBlockPos;
import teluri.mods.jlrays.misc.ShinyBlockPos;

import static teluri.mods.jlrays.util.MathHelper.sum;

public abstract class ChangeBlockLightEngine<DL extends AbsDataLayer, S extends AbsLightSectionStorage<DL>> extends AbsLightEngine<DL, S> {
    // map of all the changes to process with the previous blockstate associated
    protected final Long2ObjectOpenHashMap<BlockState> changeMap = new Long2ObjectOpenHashMap<>();
    protected final Long2ObjectOpenHashMap<BlockState> sourceChangeMap = new Long2ObjectOpenHashMap<>();
    protected final Long2ObjectOpenHashMap<SectionUpdate> sectionChangeMap = new Long2ObjectOpenHashMap<>();

    protected ChangeBlockLightEngine(LightChunkGetter chunkSource, S storage) {
        super(chunkSource, storage);
    }

    /**
     * fired when a block update happen. will read the previous and current blockstate hidden in the shiny blockpos and queue the change for a
     * light update
     */
    public void checkBlock(BlockPos pos) {
        if (!(pos instanceof ShinyBlockPos)) {
            if (!(pos instanceof DullBlockPos)) { // skip warn if already caught
                DullBlockPos.warn();
            }
            return;
        }
        ShinyBlockPos rpos = (ShinyBlockPos) pos;
        BlockState prev = rpos.previous;
        BlockState curr = rpos.current;

        long secpos = SectionPos.blockToSection(pos.asLong());
        if (!this.storage.storingLightForSection(secpos)) {
            return;
        }
        if (prev.getLightEmission() != curr.getLightEmission()) {
            sourceChangeMap.putIfAbsent(pos.asLong(), prev);
        }
        if (getAlpha(prev) != getAlpha(curr) || prev.useShapeForLightOcclusion() || curr.useShapeForLightOcclusion()) {
            changeMap.putIfAbsent(pos.asLong(), prev);

            SectionUpdate secupd = sectionChangeMap.get(secpos);
            if (secupd == null) {
                secupd = new SectionUpdate(pos.getX(), pos.getY(), pos.getZ());
                sectionChangeMap.put(secpos, secupd);
            } else {
                secupd.merge(pos);
            }
        }
    }


    /**
     * enforce synchronized access of sourceChangeMap put for async use
     */
    protected synchronized void syncAddSourceChange(long longpos, BlockState blockState) {
        sourceChangeMap.putIfAbsent(longpos, blockState);
    }


    /**
     * iterate over a list of positions and return if there's at least one in the quadrant's direction
     */
    public boolean isQuadrantChanged(long[] inrangepos, int size, Vector3i source, Quadrant quadrant) {
        Vector3i vtmp = new Vector3i();
        for (int it = 0; it < size; it++) {
            long target = inrangepos[it];
            int x = BlockPos.getX(target);
            int y = BlockPos.getY(target);
            int z = BlockPos.getZ(target);
            int comp1 = sum(vtmp.set(x, y, z).sub(source).mul(quadrant.axis1));
            int comp2 = sum(vtmp.set(x, y, z).sub(source).mul(quadrant.axis2));
            int comp3 = sum(vtmp.set(x, y, z).sub(source).mul(quadrant.axis3));
            if (0 <= comp1 && 0 <= comp2 && 0 <= comp3) {
                return true;
            }
        }
        return false;
    }


    /**
     * put in inrangepos and inrangebs the positions and blockStates of block updates that are in range of the source
     */
    protected int filterBlockUpdatesByRange(Vector3i source, long[] inrangepos, BlockState[] inrangebs, int range) {
        Vector3i vtmp = new Vector3i();
        int iter = 0;
        for (Long2ObjectMap.Entry<BlockState> entry : changeMap.long2ObjectEntrySet()) {
            long epos = entry.getLongKey();
            vtmp.set(BlockPos.getX(epos), BlockPos.getY(epos), BlockPos.getZ(epos)).sub(source).absolute();
            int dist = Math.max(vtmp.x, Math.max(vtmp.y, vtmp.z));
            if (dist <= range && dist != 0) {
                inrangepos[iter] = entry.getLongKey();
                inrangebs[iter] = entry.getValue();
                iter++;
            }
        }
        return iter;
    }

    /**
     * return a provider adapted to the amount of block updates in range
     */
    protected AlphaHolder.IAlphaChangeProvider getFastestPreviousAlphaProvider(BlockState[] oldbss, long[] targets, int size, TaskCache taskCache) {
        IBlockStateProvider bsprov = getFastestPreviousBlockStateProvider(oldbss, targets, size, taskCache);
        return (xyz, source, quadr, ohol, nhol) -> getAlphasChange(xyz, source, bsprov, taskCache, quadr, ohol, nhol);
    }

    /**
     * return the fastest blockstate provider based on the amount of block updates in range
     */
    protected IBlockStateProvider getFastestPreviousBlockStateProvider(BlockState[] oldbss, long[] targets, int size, TaskCache taskCache) {
        long target = targets[0];
        BlockState bs = oldbss[0];
        Long2ObjectOpenHashMap<BlockState> changeMap = this.changeMap;
        return switch (size) {
            case 0 /*             */ -> taskCache;
            case 1 /*             */ -> (x, y, z) -> getOldStateWhenOne_(x, y, z, taskCache, bs, target);
            case 2, 3, 4, 5, 6, 7, 8 -> (x, y, z) -> getOldStateWhenSome(x, y, z, taskCache, oldbss, targets, size);
            default/*             */ -> (x, y, z) -> getOldStateWhenMany(x, y, z, taskCache, changeMap);
        };
    }

    /**
     * get the transparency of a blockstate (0=opaque, 1=transparent)
     */
    public static int getAlpha(BlockState state) {
        // lightBlock is weird, 0..1 is transparent, 15 is opaque
        return (state.getLightBlock() <= 1) ? 1 : 0;
    }

    /**
     * handle shape based occlusion
     */
    public static AlphaHolder getAlphas(Vector3i xyz, Vector3i source, IBlockStateProvider bsprov, Quadrant quadr, AlphaHolder hol) {
        BlockState state = bsprov.get(xyz);
        hol.setAll(getAlpha(state));
        if (hol.block != 0 && isntEmptyShape(state)) {
            Direction d1 = 0 < quadr.axis1.x ? Direction.WEST : Direction.EAST;
            Direction d2 = 0 < quadr.axis2.y ? Direction.DOWN : Direction.UP;
            Direction d3 = 0 < quadr.axis3.z ? Direction.NORTH : Direction.SOUTH;
            Direction d4 = d1.getOpposite();
            Direction d5 = d2.getOpposite();
            Direction d6 = d3.getOpposite();

            // previous
            hol.f1 *= getFaceAlpha(source, state, bsprov, d1, xyz.x - quadr.axis1.x, xyz.y, xyz.z);
            hol.f2 *= getFaceAlpha(source, state, bsprov, d2, xyz.x, xyz.y - quadr.axis2.y, xyz.z);
            hol.f3 *= getFaceAlpha(source, state, bsprov, d3, xyz.x, xyz.y, xyz.z - quadr.axis3.z);

            // next
            hol.f4 *= getFaceAlpha(source, state, bsprov, d4, xyz.x + quadr.axis1.x, xyz.y, xyz.z);
            hol.f5 *= getFaceAlpha(source, state, bsprov, d5, xyz.x, xyz.y + quadr.axis2.y, xyz.z);
            hol.f6 *= getFaceAlpha(source, state, bsprov, d6, xyz.x, xyz.y, xyz.z + quadr.axis3.z);
        }
        return hol;
    }

    public static void getAlphasChange(Vector3i xyz, Vector3i source, IBlockStateProvider oprov, IBlockStateProvider nprov, Quadrant quadr, AlphaHolder ohol, AlphaHolder nhol) {
        BlockState nstate = nprov.get(xyz);
        BlockState ostate = oprov.get(xyz);
        int nalpha = getAlpha(nstate);
        nhol.setAll(nalpha);
        boolean ncomplex = nhol.block != 0 && isntEmptyShape(nstate);
        boolean ocomplex;
        boolean same = ostate == null;
        if (same) {
            ostate = nstate;
            ocomplex = ncomplex;
            ohol.setAll(nalpha);
        } else {
            ohol.setAll(getAlpha(ostate));
            ocomplex = ohol.block != 0 && isntEmptyShape(ostate);
        }
        if (!(ocomplex || ncomplex)) {
            return;
        }
        Direction d1 = 0 < quadr.axis1.x ? Direction.WEST : Direction.EAST;
        Direction d2 = 0 < quadr.axis2.y ? Direction.DOWN : Direction.UP;
        Direction d3 = 0 < quadr.axis3.z ? Direction.NORTH : Direction.SOUTH;
        Direction d4 = d1.getOpposite();
        Direction d5 = d2.getOpposite();
        Direction d6 = d3.getOpposite();

        int x1___ = xyz.x - quadr.axis1.x, y2___ = xyz.y - quadr.axis2.y, z3___ = xyz.z - quadr.axis3.z;
        int x4___ = xyz.x + quadr.axis1.x, y5___ = xyz.y + quadr.axis2.y, z6___ = xyz.z + quadr.axis3.z;

        if (ncomplex) {
            // previous
            nhol.f1 *= getFaceAlpha(source, nstate, nprov, d1, x1___, xyz.y, xyz.z);
            nhol.f2 *= getFaceAlpha(source, nstate, nprov, d2, xyz.x, y2___, xyz.z);
            nhol.f3 *= getFaceAlpha(source, nstate, nprov, d3, xyz.x, xyz.y, z3___);

            // next
            nhol.f4 *= getFaceAlpha(source, nstate, nprov, d4, x4___, xyz.y, xyz.z);
            nhol.f5 *= getFaceAlpha(source, nstate, nprov, d5, xyz.x, y5___, xyz.z);
            nhol.f6 *= getFaceAlpha(source, nstate, nprov, d6, xyz.x, xyz.y, z6___);
        }
        if (same) {
            ohol.setAll(nhol);
        } else if (ocomplex) {
            // previous
            ohol.f1 *= getFaceAlpha(source, ostate, oprov, d1, x1___, xyz.y, xyz.z);
            ohol.f2 *= getFaceAlpha(source, ostate, oprov, d2, xyz.x, y2___, xyz.z);
            ohol.f3 *= getFaceAlpha(source, ostate, oprov, d3, xyz.x, xyz.y, z3___);

            // next
            ohol.f4 *= getFaceAlpha(source, ostate, oprov, d4, x4___, xyz.y, xyz.z);
            ohol.f5 *= getFaceAlpha(source, ostate, oprov, d5, xyz.x, y5___, xyz.z);
            ohol.f6 *= getFaceAlpha(source, ostate, oprov, d6, xyz.x, xyz.y, z6___);
        }
    }

    /**
     * get an adjacent blockstate and check if light can pass from one to the other block
     */
    protected static float getFaceAlpha(Vector3i source, BlockState curstate, IBlockStateProvider bsprov, Direction dir, int ox, int oy, int oz) {
        BlockState otherstate = source.equals(ox, oy, oz) ? Blocks.AIR.defaultBlockState() : bsprov.getState(ox, oy, oz);
        return shapeOccludes2(curstate, otherstate, dir) ? 0 : 1;
    }


    protected static boolean isntEmptyShape(BlockState state) {
        return state.canOcclude() && state.useShapeForLightOcclusion();
    }

    public static boolean shapeOccludes2(BlockState state1, BlockState state2, Direction dir) {
        VoxelShape voxelShape = LightEngine.getOcclusionShape(state1, dir);
        VoxelShape voxelShape2 = LightEngine.getOcclusionShape(state2, dir.getOpposite());
        return Shapes.faceShapeOccludes(voxelShape, voxelShape2);
    }


    /**
     * blockstate provider for when there's a single block updates in range
     */
    public static BlockState getOldStateWhenOne_(int x, int y, int z, TaskCache taskCache, BlockState oldbs, long target) {
        return target == BlockPos.asLong(x, y, z) ? oldbs : taskCache.getState(x, y, z);
    }

    /**
     * blockstate provider for when there's a small amount of block updates in range
     */
    public static BlockState getOldStateWhenSome(int x, int y, int z, TaskCache taskCache, BlockState[] oldbss, long[] targets, int size) {
        for (int iter = 0; iter < size; iter++) {
            if (targets[iter] == BlockPos.asLong(x, y, z)) {
                return oldbss[iter];
            }
        }
        return taskCache.getState(x, y, z);
    }

    /**
     * blockstate provider for when there's many block updates in range
     */
    public static BlockState getOldStateWhenMany(int x, int y, int z, TaskCache taskCache, Long2ObjectOpenHashMap<BlockState> changeMap) {
        BlockState state = changeMap.get(BlockPos.asLong(x, y, z));
        return state != null ? state : taskCache.getState(x, y, z);
    }

    @Override
    public boolean hasLightWork() {
        return this.storage.hasInconsistencies() || !changeMap.isEmpty();
    }

}
