package dev.peri.tweaks.dev;

import com.copycatsplus.copycats.foundation.copycat.ICopycatBlockEntity;
import com.copycatsplus.copycats.foundation.copycat.multistate.IMultiStateCopycatBlockEntity;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** gradlew runShots -Plabel=before [-Ppictures]: copycats beside the blocks they copy, and a walk over slopes. */
@Mod(value = "peris_tweaks_dev", dist = Dist.CLIENT)
public final class Shots {
    private static final int Y = -60;
    private static final String[] MATERIALS = {
            "oak_planks", "stone_bricks", "cobblestone", "polished_andesite", "spruce_log", "copper_block",
            "bricks", "smooth_stone", "white_concrete", "sandstone", "cut_copper", "create:andesite_casing"};
    private static final String[] SHAPES = {
            "", "copycats:copycat_slope", "copycats:copycat_stairs", "copycats:copycat_slab", "copycats:copycat_layer",
            "copycats:copycat_vertical_slope", "copycats:copycat_beam", "copycats:copycat_fence", "copycats:copycat_byte",
            "create:copycat_panel", "create:copycat_step"};
    /** Where the walks start; each goes south. */
    private static final int LANE = 100;

    private record Step(int delay, Runnable run) {
    }

    private final Minecraft mc = Minecraft.getInstance();
    private final String label = System.getProperty("peris.label");
    private final List<Step> steps = new ArrayList<>();
    private boolean started;
    private int next;
    private int waited;
    private String walking;
    private boolean sprinting;
    private int walked;

    public Shots() {
        NeoForge.EVENT_BUS.addListener(this::tick);
        step(40, this::build);
        for (int part = 0; part < 4; part++) {
            double x = part / 2 * 16 + 5.5;
            double z = part % 2 * 6;
            step(part == 0 ? 40 : 1, () -> stand(x, Y + 5, z - 4.5, 0, 45));
            String name = "abcd".substring(part, part + 1);
            step(40, () -> shot(name + "-front"));
            step(1, () -> stand(x, Y + 5, z + 8.5, 180, 45));
            step(30, () -> shot(name + "-back"));
        }
        for (int part = 0; part < 2; part++) {
            int x = 200 + part * 12;
            step(1, () -> stand(x + 4.5, Y + 3, -5.5, 0, 25));
            step(50, () -> shot("ramps" + (x < 210 ? 1 : 2)));
        }
        for (int part = 0; part < 6; part++) {
            int first = part * 8;
            step(1, () -> stand(300 + first * 2 + 7, Y + 5, -5.5, 0, 25));
            step(30, () -> shapes(first)); // Once the player is there: far away they lose their material.
            step(50, () -> shot("shapes" + (first / 8 + 1)));
        }
        for (int lane = Boolean.getBoolean("peris.pictures") ? 4 : 0; lane < 4; lane++) {
            int x = LANE + lane * 6;
            for (boolean sprint : new boolean[] {false, true}) {
                String name = new String[] {"steep", "gentle", "stairs", "flat"}[lane] + (sprint ? "-sprint" : "-walk");
                step(1, () -> land(x + 0.5, Y, -5.5));
                step(20, () -> {
                    walking = name;
                    sprinting = sprint;
                    walked = 0;
                });
                step(170, () -> {
                    walking = null;
                    mc.options.keyUp.setDown(false);
                    mc.options.keySprint.setDown(false);
                    mc.player.setSprinting(false);
                });
            }
        }
        step(10, mc::stop);
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
    }

    private void build() {
        mc.options.hideGui = true;
        onServer(level -> {
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
            level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
            level.setDayTime(4000);
            for (int m = 0; m < MATERIALS.length; m++) {
                for (int s = 0; s < SHAPES.length; s++) {
                    BlockPos pos = new BlockPos(s + (m >= 6 ? 16 : 0), Y, (m % 6) * 2);
                    BlockState material = block(MATERIALS[m]).defaultBlockState();
                    if (SHAPES[s].isEmpty()) {
                        level.setBlockAndUpdate(pos, material);
                    } else {
                        BlockState state = block(SHAPES[s]).defaultBlockState();
                        if (SHAPES[s].endsWith("layer")) {
                            state = state.setValue(BlockStateProperties.LAYERS, 3);
                        }
                        if (SHAPES[s].endsWith("_slope")) {
                            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
                        }
                        if (SHAPES[s].endsWith("byte")) {
                            for (var property : state.getProperties()) {
                                if (property instanceof net.minecraft.world.level.block.state.properties.BooleanProperty part && property != BlockStateProperties.WATERLOGGED
                                        && !property.getName().contains("bottom_northeast")) {
                                    state = state.setValue(part, true);
                                }
                            }
                        }
                        put(level, pos, state, material);
                    }
                }
            }
            // Ramps of three slopes, with stairs behind each, two blocks wide.
            String[] ramps = {"cobblestone", "stone_bricks", "oak_planks", "bricks", "polished_andesite", "copper_block", "spruce_log", "create:andesite_casing"};
            for (int i = 0; i < 24; i++) {
                int x = 200 + i / 12 * 12 + i % 12;
                if (i % 12 % 3 == 2) {
                    continue;
                }
                BlockState material = block(ramps[i / 3]).defaultBlockState();
                for (int z = 0; z < 6; z++) {
                    for (int y = 0; y < z; y++) {
                        level.setBlockAndUpdate(new BlockPos(x, Y + y, z), material);
                    }
                    put(level, new BlockPos(x, Y + z, z), block(z < 3 ? "copycats:copycat_slope" : "copycats:copycat_stairs").defaultBlockState()
                            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), material);
                }
            }
            lane(level, LANE, 1);
            lane(level, LANE + 6, 2);
            lane(level, LANE + 12, 0);
            lane(level, LANE + 18, -1);
        });
    }

    /** Eight of all copycat shapes there are, in three materials. */
    private void shapes(int first) {
        String[] materials = {"cobblestone", "stone_bricks", "create:andesite_casing"};
        onServer(level -> {
            List<Block> all = BuiltInRegistries.BLOCK.stream().filter(shape -> {
                String id = BuiltInRegistries.BLOCK.getKey(shape).toString();
                return id.startsWith("copycats:copycat_") && !id.endsWith("_base") && !id.endsWith("ghost_block")
                        || id.equals("create:copycat_panel") || id.equals("create:copycat_step");
            }).toList();
            for (int i = first; i < Math.min(first + 8, all.size()); i++) {
                Block shape = all.get(i);
                System.out.println("SHAPE " + first / 8 + " " + BuiltInRegistries.BLOCK.getKey(shape).getPath() + " " + shape.getStateDefinition().getProperties().stream().map(p -> p.getName()).toList());
                for (int m = 0; m < materials.length; m++) {
                    BlockPos pos = new BlockPos(300 + i * 2, Y + m * 2, m * 2);
                    level.setBlockAndUpdate(pos.below(), Blocks.SMOOTH_STONE.defaultBlockState());
                    put(level, pos, filled(shape.defaultBlockState()), block(materials[m]).defaultBlockState());
                }
            }
        });
    }

    /** With most of the parts that a shape can have. */
    private static BlockState filled(BlockState state) {
        int part = 0;
        for (var property : state.getProperties()) {
            if (property instanceof net.minecraft.world.level.block.state.properties.IntegerProperty number && number.getPossibleValues().contains(3)
                    && number.getName().contains("layer")) {
                state = state.setValue(number, 3);
            } else if (property instanceof net.minecraft.world.level.block.state.properties.BooleanProperty flag
                    && flag.getName().matches(".*(north|south|east|west|up|down|top|bottom|positive|negative|left|right).*")) {
                state = state.setValue(flag, part++ != 1);
            }
        }
        return state;
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state, BlockState material) {
        level.setBlockAndUpdate(pos, state);
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity instanceof IMultiStateCopycatBlockEntity multi) {
            multi.getMaterialItemStorage().getAllProperties().forEach(part -> multi.getMaterialItemStorage().getMaterialItem(part).setMaterial(material));
            multi.notifyUpdate();
        } else if (entity instanceof ICopycatBlockEntity copycat) {
            copycat.setMaterial(material);
        } else if (entity instanceof CopycatBlockEntity copycat) {
            copycat.setMaterial(material);
        }
    }

    /** Eight blocks up and eight down again. kind 1: slopes, 2: half as steep, 0: plain stairs, -1: nothing. */
    private static void lane(ServerLevel level, int x, int kind) {
        BlockState material = Blocks.STONE_BRICKS.defaultBlockState();
        int long_ = kind == 2 ? 2 : 1;
        int rise = kind == 2 ? 4 : 8;
        if (kind < 0) {
            return;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int i = 0; i < 8; i++) {
                for (boolean up : new boolean[] {true, false}) {
                    int h = i / long_;
                    BlockPos pos = new BlockPos(x + dx, Y + h, up ? i : 8 + 4 + 7 - i);
                    for (int y = Y; y < pos.getY(); y++) {
                        level.setBlockAndUpdate(pos.atY(y), material);
                    }
                    Direction way = up ? Direction.SOUTH : Direction.NORTH;
                    if (kind == 0) {
                        level.setBlockAndUpdate(pos, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, way));
                    } else if (kind == 1) {
                        put(level, pos, block("copycats:copycat_slope").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, way), material);
                    } else {
                        put(level, pos, block("copycats:copycat_slope_layer").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, way)
                                .setValue(BlockStateProperties.LAYERS, i % 2 == 0 ? 2 : 6), material);
                    }
                }
            }
            for (int z = 8; z < 12; z++) {
                for (int y = Y; y < Y + rise; y++) {
                    level.setBlockAndUpdate(new BlockPos(x + dx, y, z), material);
                }
            }
        }
    }

    private void stand(double x, double y, double z, float yaw, float pitch) {
        go(x, y, z, yaw, pitch, true);
    }

    private void land(double x, double y, double z) {
        go(x, y, z, 0, 10, false);
    }

    private void go(double x, double y, double z, float yaw, float pitch, boolean flying) {
        mc.mouseHandler.releaseMouse(); // Or whoever uses the computer meanwhile turns the camera.
        mc.player.getAbilities().flying = flying;
        onServer(level -> {
            ServerPlayer player = level.getServer().getPlayerList().getPlayers().getFirst();
            player.getAbilities().flying = flying;
            player.teleportTo(level, x, y, z, yaw, pitch);
        });
    }

    private void onServer(Consumer<ServerLevel> run) {
        mc.getSingleplayerServer().execute(() -> run.accept(mc.getSingleplayerServer().overworld()));
    }

    private void step(int wait, Runnable run) {
        steps.add(new Step(wait, run));
    }

    private void shot(String name) {
        Screenshot.grab(mc.gameDirectory, label + "-" + name + ".png", mc.getMainRenderTarget(), message -> { });
    }

    private void tick(ClientTickEvent.Post event) {
        if (!started) {
            if (mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                started = true;
                mc.options.pauseOnLostFocus = false;
                mc.options.renderDistance().set(8);
                mc.options.fov().set(60);
                mc.options.framerateLimit().set(120);
                mc.createWorldOpenFlows().createFreshLevel("copycats-" + System.currentTimeMillis(),
                        new LevelSettings("copycats", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                        new WorldOptions(1, false, false),
                        registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                        mc.screen);
            }
            return;
        }
        if (mc.player == null) {
            return;
        }
        if (walking != null) {
            System.out.printf(java.util.Locale.ROOT, "WALK %s %d %.4f %.4f %b %b %b%n", walking, walked++, mc.player.getZ(), mc.player.getY() - Y,
                    mc.player.onGround(), mc.player.horizontalCollision, mc.player.isSprinting());
            mc.options.keyUp.setDown(true);
            mc.options.keySprint.setDown(sprinting);
        }
        if (next >= steps.size() || ++waited < steps.get(next).delay) {
            return;
        }
        waited = 0;
        try {
            steps.get(next++).run.run();
        } catch (RuntimeException e) {
            System.out.println("SHOTS FAILED at step " + next + ": " + e);
            e.printStackTrace();
            next = steps.size();
            mc.stop();
        }
    }
}
