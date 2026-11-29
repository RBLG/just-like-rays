package teluri.mods.jlrays.light;

import net.minecraft.world.level.chunk.LightChunkGetter;
import org.joml.Vector3i;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import teluri.mods.jlrays.config.BlockConfig;
import teluri.mods.jlrays.config.JlrConfig;
import teluri.mods.jlrays.data.AbsDataLayer;
import teluri.mods.jlrays.data.SdoDataLayer;
import teluri.mods.jlrays.light.misc.SectionUpdate;
import teluri.mods.jlrays.light.misc.TaskCache;
import teluri.mods.jlrays.light.sight.FbGbvSightEngine;
import teluri.mods.jlrays.light.sight.misc.ISightUpdateConsumer;
import teluri.mods.jlrays.light.sight.misc.AlphaHolder.IAlphaChangeProvider;
import teluri.mods.jlrays.misc.DullBlockPos;
import teluri.mods.jlrays.misc.ShinyBlockPos;

/**
 * handle light updates logic
 *
 * @author RBLG
 * @since v0.0.1
 */
public class SdoBlockLightEngine extends ChangeBlockLightEngine<SdoDataLayer, SdoLightSectionStorage> {

    public final float distanceRatio;
    public final float correctedMinimumValue;
    public final float rangeEdgeNumber;
    public final int maxRange;
    public final float minValCorrector2;


    public SdoBlockLightEngine(LightChunkGetter chunkSource) {
        this(chunkSource, new SdoLightSectionStorage(chunkSource));
    }

    public SdoBlockLightEngine(LightChunkGetter nchunkSource, SdoLightSectionStorage nstorage) {
        super(nchunkSource, nstorage);

        JlrConfig config = JlrConfig.get();

        distanceRatio = config.distanceRatio;
        correctedMinimumValue = config.minimumValue;
        minValCorrector2 = 15.001f / (15 - correctedMinimumValue); // so that the top value actually equals 15
        rangeEdgeNumber = 1 / (correctedMinimumValue * distanceRatio);
        maxRange = getRange(BlockConfig.LazyGet().maxEmission);
    }

    /**
     * applies all updates in the queue
     */
    public int runLightUpdates() {
        // scout the area around block updates to find light sources that need to be updated
        sectionChangeMap.long2ObjectEntrySet().parallelStream().forEach((entry) -> {
            SectionUpdate secupd = entry.getValue();
            if (secupd.isSingleBlock()) {
                Vector3i vtmp = new Vector3i(secupd.x1, secupd.y1, secupd.z1);
                evaluateImpactedSources(vtmp);
            } else { // if there's more than one update in the per section group, use an alternative to single block sight
                groupApproximateImpactedSources(secupd);
            }
        });
        var mpos = new BlockPos.MutableBlockPos();
        // updates light sources that need to be updated
        sourceChangeMap.forEach((longpos, prev) -> {
            Vector3i vtmp = new Vector3i();
            mpos.set(longpos);
            BlockState curr = this.getState(mpos);
            vtmp.set(mpos.getX(), mpos.getY(), mpos.getZ());
            updateImpactedSource(vtmp, prev, curr);

        });
        // as a security, set all newly opaque blocks' light to 0
        changeMap.forEach((longpos, prev) -> {
            mpos.set(longpos);
            BlockState curr = this.getState(mpos);
            if (getAlpha(curr) == 0 && curr.getLightEmission() == 0) {
                storage.setStoredLevel(longpos, 0); //TODO fix once SectionStorage is updated
            }
        });
        changeMap.clear();
        changeMap.trim(512);

        sourceChangeMap.clear();
        sourceChangeMap.trim(512);

        sectionChangeMap.clear();
        sectionChangeMap.trim(512);

        this.onLightUpdateCompleted();
        return 0;
    }

    /**
     * searches for light sources visible from the updated block
     */
    protected void evaluateImpactedSources(Vector3i pos) {
        long[] inrangepos = new long[changeMap.size()];
        BlockState[] inrangebs = new BlockState[changeMap.size()];
        int size = filterBlockUpdatesByRange(pos, inrangepos, inrangebs, maxRange);

        TaskCache preCache = this.createWithRange(pos, maxRange);

        FbGbvSightEngine.forEachQuadrants((quadrant) -> {
            TaskCache taskCache = preCache.shallowCopy(); // differents quadrant can get away with sharing most of the cache, just not the mutpos

            ISightUpdateConsumer scons = (source, unused1, unused2) -> {
                BlockState blockState = taskCache.get(source);
                int sourceemit = blockState.getLightEmission();
                if (sourceemit != 0) {
                    // check is done as squared to avoid square roots
                    float sourcerange = getRangeSquared(sourceemit);
                    long dist = source.distanceSquared(pos);
                    if (dist < sourcerange) {
                        syncAddSourceChange(BlockPos.asLong(source.x, source.y, source.z), blockState);
                    }
                }
                // no need to check for lightsources in previous blockStates, as they would already be in sourceChangemap
            };

            if (size == 0) {
                FbGbvSightEngine.traceQuadrant(pos, maxRange, quadrant, taskCache, scons, true); // true== scout
            } else {
                IAlphaChangeProvider caprov = getFastestPreviousAlphaProvider(inrangebs, inrangepos, size, taskCache);
                FbGbvSightEngine.traceChangedQuadrant(pos, maxRange, quadrant, caprov, scons, true);
            }
        });
    }

    /**
     * enforce synchronized access of sourceChangeMap put for async use
     */
    private synchronized void syncAddSourceChange(long longpos, BlockState blockState) {
        sourceChangeMap.putIfAbsent(longpos, blockState);
    }

    /**
     * iterate over the zone that can be impacted by an update in the SectionUpdate bounds
     */
    protected void groupApproximateImpactedSources(SectionUpdate secupd) {
        // TODO need a check to avoid iterating over same areas
        // for Z lines, bound start and end based on if there's overlaping areas with other bounds
        // if a Z line is entirely inside another, skip it, as it will be dealt with by another bound
        int sx1 = secupd.x1 - maxRange, sy1 = secupd.y1 - maxRange, sz1 = secupd.z1 - maxRange;
        int sx2 = secupd.x2 + maxRange, sy2 = secupd.y2 + maxRange, sz2 = secupd.z2 + maxRange;

        TaskCache taskCache = this.createTask(sx1, sy1, sz1, sx2, sy2, sz2);
        for (int itx = sx1; itx < sx2; itx++) {
            for (int ity = sy1; ity < sy2; ity++) {
                for (int itz = sz1; itz < sz2; itz++) {
                    // mutpos0.set(itx, ity, itz);
                    BlockState blockState = taskCache.getState(itx, ity, itz);
                    int sourceemit = blockState.getLightEmission();
                    if (sourceemit != 0) {
                        syncAddSourceChange(BlockPos.asLong(itx, ity, itz), blockState);
                    }
                }
            }
        }
    }

    /**
     * updates light for all sources impacted by one or multiple block updates
     */
    protected void updateImpactedSource(Vector3i source, BlockState oldbs, BlockState newbs) {
        int oldemit = oldbs.getLightEmission();
        int newemit = newbs.getLightEmission();

        if (oldemit != newemit) {
            int change = getLightLevelChange(source, source, 1, 1, oldemit, newemit);
            this.storage.addStoredLevel(BlockPos.asLong(source.x, source.y, source.z), change); //TODO fix once SectionStorage is done
        }
        int range = getRange(Math.max(oldemit, newemit));

        long[] inrangepos = new long[changeMap.size()];
        BlockState[] inrangebs = new BlockState[changeMap.size()];
        int size = filterBlockUpdatesByRange(source, inrangepos, inrangebs, range);

        TaskCache preCache = this.createWithRange(source, range);
        FbGbvSightEngine.forEachQuadrants((quadrant) -> { // TODO remove class creation for performance (?)
            TaskCache taskCache = preCache.shallowCopy();
            ISightUpdateConsumer consu = (xyz, ovisi, nvisi) -> updateLight(source, xyz, ovisi, nvisi, oldemit, newemit, taskCache);

            if (size != 0 && (oldemit != newemit || isQuadrantChanged(inrangepos, size, source, quadrant))) {
                IAlphaChangeProvider caprov = getFastestPreviousAlphaProvider(inrangebs, inrangepos, size, taskCache);
                FbGbvSightEngine.traceChangedQuadrant(source, range, quadrant, caprov, consu, false);
            } else if (oldemit != newemit) {
                // if no updates are around, its always an emit change, unless it was a bad approximation
                FbGbvSightEngine.traceQuadrant(source, range, quadrant, taskCache, consu, false);
            }
        });
        preCache.applyAffectedCache();
    }

    /**
     * in a chunk, compute all emition for each sources in the chunk
     */
    public void propagateLightSources(ChunkPos chunkPos) {
        super.setLightEnabled(chunkPos, true);
        // TODO find a way to init TaskCache properly with chunkPos
        Vector3i tmp = new Vector3i(); // findBlockLightSources isnt paralel so we can do that
        findBlockLightSources(chunkPos, (blockPos, blockState) -> {
            int emit = blockState.getLightEmission();
            Vector3i vpos = tmp.set(blockPos.getX(), blockPos.getY(), blockPos.getZ());

            int change = getLightLevelChange(vpos, vpos, 1, 1, 0, emit);
            this.storage.addStoredLevel(blockPos.asLong(), change);

            int range = getRange(emit);

            TaskCache preCache = this.createWithRange(blockPos, range);
            FbGbvSightEngine.forEachQuadrants((quadrant) -> {
                TaskCache taskCache = preCache.shallowCopy();

                ISightUpdateConsumer consu = (xyz, ovisi, nvisi) -> updateLight(vpos, xyz, ovisi, nvisi, 0, emit, taskCache);
                FbGbvSightEngine.traceQuadrant(vpos, range, quadrant, taskCache, consu, false);
            });
            preCache.applyAffectedCache();
        });
    }


    /**
     * update the light level value of a block based on given visibility and emition changes
     *
     * @param source  position of the light source
     * @param xyz     position of the block to update
     * @param ovisi   old visibility value
     * @param nvisi   new visibility value
     * @param oldemit old emition value
     * @param newemit new emition value
     */
    public void updateLight(Vector3i source, Vector3i xyz, float ovisi, float nvisi, int oldemit, int newemit, TaskCache<SdoDataLayer, ?> taskCache) {
        SdoDataLayer data = taskCache.getCachedDataLayer(xyz.x, xyz.y, xyz.z);
        if (data == null) {
            return;
        }
        int change = getLightLevelChange(source, xyz, ovisi, nvisi, oldemit, newemit);
        if (change != 0) {
            int lx = SectionPos.sectionRelative(xyz.x);
            int ly = SectionPos.sectionRelative(xyz.y);
            int lz = SectionPos.sectionRelative(xyz.z);
            int index = AbsDataLayer.getIndex(lx, ly, lz);
            data.add(index, change);
            taskCache.notifyUpdate(xyz.x, xyz.y, xyz.z);
        }
    }

    /**
     * get the light update change value without actually applying it
     */
    public int getLightLevelChange(Vector3i source, Vector3i xyz, float ovisi, float nvisi, int oldemit, int newemit) {
        float distinv = 1 / Math.max(1, 1 - distanceRatio + source.distanceSquared(xyz) * distanceRatio);

        int oldlevel = calculateLightLevel(ovisi, distinv, oldemit);
        int newlevel = calculateLightLevel(nvisi, distinv, newemit);

        return -oldlevel + newlevel;
    }

    public int calculateLightLevel(float visi, float distinv, int emit) {
        return emit == 0 || visi == 0 ? 0 : Math.clamp((int) ((visi * distinv * emit - correctedMinimumValue) * minValCorrector2), 0, emit);
    }

    /**
     * get the max range impacted by a source of given emission intensity
     */
    public int getRange(float emit) {
        return (int) Math.ceil(Math.sqrt(getRangeSquared(emit)));
    }

    /**
     * get the square of the max range impacted by a source of given emission intensity
     */
    public float getRangeSquared(float emit) {
        return (emit - correctedMinimumValue) * rangeEdgeNumber;
    }

}
