package com.tiomadre.farmersassortment.data.client;

import alabaster.crabbersdelight.common.block.CrabTrapBlock;
import com.tiomadre.farmersassortment.core.FarmersAssortment;
import com.tiomadre.farmersassortment.core.block.*;
import com.tiomadre.farmersassortment.core.block.state.TerracottaCookingPotColor;
import com.tiomadre.farmersassortment.core.registry.FABlocks;
import com.tiomadre.farmersassortment.core.registry.FADynamicFurniture;
import com.tiomadre.farmersassortment.core.registry.FARugs;
import com.tiomadre.farmersassortment.core.registry.compat.FAxCrabbersBlocks;
import com.tiomadre.farmersassortment.core.registry.compat.FAxForagersBlocks;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraftforge.client.model.generators.*;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.registries.RegistryObject;
import vectorwing.farmersdelight.common.block.*;
import vectorwing.farmersdelight.common.block.state.CookingPotSupport;
import com.tiomadre.farmersassortment.core.block.state.FurnitureCoverType;
import com.tiomadre.farmersassortment.core.block.state.FurnitureCoverType.TableCoverShape;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

import java.util.*;
import com.google.gson.*;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class FABlockStates extends BlockStateProvider {
    private static final List<String> ROPE_MODELS = List.of(
            "rope_fence_post", "rope_fence_side", "rope_fence_side_alt", "rope_fence_inventory",
            "rope_fence_gate", "rope_fence_gate_open", "rope_fence_gate_wall", "rope_fence_gate_wall_open");

    private final Path output;
    private final ExistingFileHelper fileHelper;
    private JsonArray nonCanvasTableElements;

    public FABlockStates(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, FarmersAssortment.MOD_ID, existingFileHelper);
        this.output = output.getOutputFolder();
        this.fileHelper = existingFileHelper;
        CompatTexture("crabbersdelight", "block/stripped_palm_log");
        CompatTexture("crabbersdelight", "block/stripped_palm_log_top");
        CompatTexture("crabbersdelight", "block/palm_planks");
        CompatTexture("foragersinsight", "block/lilac_planks");
        CompatTexture("farmersdelight", "block/canvas_rug_fraying");
        CompatTexture("farmersdelight", "block/canvas_rug");
        CompatTexture("farmersdelight", "block/straw_bale_side");
        CompatTexture("farmersdelight", "block/straw_bale_end");

    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(
                super.run(cache),
                generateRopeColorModels(cache));
    }

    private CompletableFuture<?> generateRopeColorModels(CachedOutput cache) {
        List<CompletableFuture<?>> saves = new ArrayList<>();

        for (String name : ROPE_MODELS) {
            String resource = "assets/farmersdelight/models/block/" + name + ".json";

            try (var stream = FABlockStates.class.getClassLoader().getResourceAsStream(resource)) {
                if (stream == null) {
                    throw new IOException("Missing Farmer's Delight model: " + resource);
                }

                JsonObject model = JsonParser.parseReader(
                        new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();

                model.addProperty("render_type", "minecraft:cutout");

                for (JsonElement entry : model.getAsJsonArray("elements")) {
                    JsonObject element = entry.getAsJsonObject();

                    if (!element.has("name")) {
                        throw new IOException("Unnamed element in " + resource);
                    }

                    if (element.get("name").getAsString().contains("post")) continue;

                    for (var face : element.getAsJsonObject("faces").entrySet()) {
                        face.getValue().getAsJsonObject().addProperty("tintindex", 0);
                    }
                }

                saves.add(DataProvider.saveStable(cache, model, output.resolve(resource)));
            } catch (IOException exception) {
                return CompletableFuture.failedFuture(exception);
            }
        }

        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private void CompatTexture(String namespace, String path) {
        if (fileHelper == null) {
            return;
        }
        fileHelper.trackGenerated(new ResourceLocation(namespace, path), PackType.CLIENT_RESOURCES, ".png", "textures");
    }

    @Override
    protected void registerStatesAndModels() {
        registerAlabasterBuildingBlocks();
        registerUpcycledBuildingBlocks();
        registerCabinets();
        registerCanvasRugs();
        registerCuttingBoards();
        registerCookingPots();
        registerCrabTraps();
        registerDiffusers();
        registerFloatingCounters();
        registerSkillets();
        registerStools();
        registerStoves();
        registerRacks();
        registerTables();
        registerTrapdoors();
        registerDivider();
        registerAlabasterLantern();
        registerUpcycledLantern();

        //Other
        ResourceLocation strawSide =
                new ResourceLocation("farmersdelight", "block/straw_bale_side");
        ResourceLocation strawEnd = new ResourceLocation("farmersdelight", "block/straw_bale_end");

        slabBlock(FABlocks.STRAW_SLAB.get(), new ResourceLocation("farmersdelight", "block/straw_bale"), strawSide, strawEnd, strawEnd);
        stairsBlock(FABlocks.STRAW_STAIRS.get(), strawSide, strawEnd, strawEnd);

    }
    private void registerAlabasterLantern() {
        BlockModelBuilder standing = models()
                .withExistingParent("alabaster_lantern", mcLoc("block/template_lantern"))
                .texture("lantern", modLoc("block/alabaster_lantern"))
                .renderType("minecraft:cutout");

        BlockModelBuilder hanging = models()
                .withExistingParent("alabaster_lantern_hanging",
                        mcLoc("block/template_hanging_lantern"))
                .texture("lantern", modLoc("block/alabaster_lantern"))
                .renderType("minecraft:cutout");

        getVariantBuilder(FABlocks.ALABASTER_LANTERN.get())
                .forAllStatesExcept(state -> ConfiguredModel.builder()
                        .modelFile(state.getValue(BlockStateProperties.HANGING)
                                ? hanging : standing)
                        .build(), BlockStateProperties.WATERLOGGED);
    }

    private void registerUpcycledLantern() {
        BlockModelBuilder standing = models()
                .withExistingParent("upcycled_lantern", mcLoc("block/template_lantern"))
                .texture("lantern", modLoc("block/upcycled_lantern"))
                .renderType("minecraft:cutout");

        BlockModelBuilder hanging = models()
                .withExistingParent("upcycled_lantern_hanging", mcLoc("block/template_hanging_lantern"))
                .texture("lantern", modLoc("block/upcycled_lantern"))
                .renderType("minecraft:cutout");

        getVariantBuilder(FABlocks.UPCYCLED_LANTERN.get())
                .forAllStatesExcept(state -> ConfiguredModel.builder()
                        .modelFile(state.getValue(BlockStateProperties.HANGING) ? hanging : standing)
                        .build(), BlockStateProperties.WATERLOGGED);
    }

    private void registerDivider() {
        Map<String, ModelFile[]> variants = new HashMap<>();
        for (var dividerState : com.tiomadre.farmersassortment.core.block.state.DividerState.values()) {
            String name = dividerState.getSerializedName();
            JsonObject base = readDividerModel(name);
            JsonObject addition = readDividerModel(name + "_additional");
            for (int canvas = 0; canvas <= 3; canvas++) {
                BlockModelBuilder[] parts = new BlockModelBuilder[6];
                for (int part = 0; part < parts.length; part++) {
                    parts[part] = models().getBuilder("divider_" + name
                            + "_canvas_" + canvas + "_part_" + part).ao(false);
                    for (var texture : base.getAsJsonObject("textures").entrySet()) {
                        parts[part].texture(texture.getKey(), texture.getValue().getAsString());
                    }
                }
                for (JsonElement entry : base.getAsJsonArray("elements")) {
                    addDividerElement(parts, entry.getAsJsonObject(), 0);
                }
                for (int layer = 0; layer < canvas; layer++) {
                    for (JsonElement entry : addition.getAsJsonArray("elements")) {
                        addDividerElement(parts, entry.getAsJsonObject(), 8 + layer * 8);
                    }
                }
                variants.put(name + "_" + canvas, parts);
            }
        }
        getVariantBuilder(FABlocks.DIVIDER.get()).forAllStates(state -> {
            String name = state.getValue(DividerBlock.STATE).getSerializedName();
            int canvas = state.getValue(DividerBlock.CANVAS);
            int part = state.getValue(DividerBlock.PART);
            return ConfiguredModel.builder()
                    .modelFile(variants.get(name + "_" + canvas)[part])
                    .rotationY((int) state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot())
                    .build();
        });
    }

    private JsonObject readDividerModel(String name) {
        ResourceLocation location = modLoc("block/divider_" + name);
        try (var stream = fileHelper.getResource(location, PackType.CLIENT_RESOURCES, ".json", "models").open();
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read " + location, exception);
        }
    }

    private void addDividerElement(BlockModelBuilder[] parts, JsonObject elementSource, float shift) {
        JsonArray from = elementSource.getAsJsonArray("from");
        JsonArray to = elementSource.getAsJsonArray("to");
        float fromX = from.get(0).getAsFloat();
        float fromY = from.get(1).getAsFloat() + shift;
        float fromZ = from.get(2).getAsFloat();
        float toX = to.get(0).getAsFloat();
        float toY = to.get(1).getAsFloat() + shift;
        float toZ = to.get(2).getAsFloat();
        int column = (int) Math.floor(fromX / 16);
        int row = (int) Math.floor(fromY / 16);
        if (column < 0 || column > 1 || row < 0 || row > 2
                || toX > (column + 1) * 16 || toY > (row + 1) * 16
                || fromZ < 0 || toZ > 16) {
            throw new IllegalStateException("Divider element crosses a block boundary: " + elementSource);
        }
        int part = switch (row) {
            case 0 -> column == 0 ? 0 : 2;
            case 1 -> column == 0 ? 1 : 3;
            default -> column == 0 ? 4 : 5;
        };
        float offsetX = column * 16;
        float offsetY = row * 16;
        var element = parts[part].element()
                .from(fromX - offsetX, fromY - offsetY, fromZ)
                .to(toX - offsetX, toY - offsetY, toZ);
        if (elementSource.has("shade")) {
            element.shade(elementSource.get("shade").getAsBoolean());
        }
        if (elementSource.has("rotation")) {
            JsonObject rotation = elementSource.getAsJsonObject("rotation");
            JsonArray origin = rotation.getAsJsonArray("origin");
            element.rotation()
                    .origin(origin.get(0).getAsFloat() - offsetX,
                            origin.get(1).getAsFloat() + shift - offsetY,
                            origin.get(2).getAsFloat())
                    .axis(Direction.Axis.valueOf(rotation.get("axis").getAsString().toUpperCase(Locale.ROOT)))
                    .angle(rotation.get("angle").getAsFloat())
                    .rescale(rotation.has("rescale") && rotation.get("rescale").getAsBoolean()).end();
        }
        for (var faceEntry : elementSource.getAsJsonObject("faces").entrySet()) {
            JsonObject faceSource = faceEntry.getValue().getAsJsonObject();
            var face = element.face(Objects.requireNonNull(Direction.byName(faceEntry.getKey())))
                    .texture(faceSource.get("texture").getAsString());
            if (faceSource.has("uv")) {
                JsonArray uv = faceSource.getAsJsonArray("uv");
                face.uvs(uv.get(0).getAsFloat(), uv.get(1).getAsFloat(),
                        uv.get(2).getAsFloat(), uv.get(3).getAsFloat());
            }
            if (faceSource.has("rotation")) {
                face.rotation(ModelBuilder.FaceRotation.values()[faceSource.get("rotation").getAsInt() / 90]);
            }
            if ("#0".equals(faceSource.get("texture").getAsString())) {
                face.tintindex(0);
            } else if (faceSource.has("tintindex")) {
                face.tintindex(faceSource.get("tintindex").getAsInt());
            }
            face.end();
        }
        element.end();
    }

    private void registerUpcycledBuildingBlocks() {
        simpleBlock(FABlocks.UPCYCLED_BLOCK.get(), models().cubeAll("upcycled_block", modLoc("block/upcycled_block")));
        slabBlock(FABlocks.UPCYCLED_SLAB.get(), modLoc("block/upcycled_block"), modLoc("block/upcycled_block"));
        doorBlockWithRenderType(FABlocks.UPCYCLED_DOOR.get(), modLoc("block/upcycled_door_bottom"),
                modLoc("block/upcycled_door_top"), "cutout");
        axisBlock(FABlocks.UPCYCLED_PILLAR.get(), modLoc("block/upcycled_pillar_side"),
                modLoc("block/upcycled_block"));
        simpleBlock(FABlocks.UPCYCLED_PANELING.get(), models().cubeAll("upcycled_paneling",
                modLoc("block/upcycled_paneling")));
    }

        private void ropeFenceBlockState(RegistryObject<? extends Block> block, String name) {
            ropeFenceModels(name);
            MultiPartBlockStateBuilder builder = getMultipartBuilder(block.get());
            builder.part().modelFile(models().getExistingFile(modLoc("block/" + name + "_post"))).addModel().end();
            Direction.Plane.HORIZONTAL.forEach(direction -> builder.part()
                    .modelFile(models().getExistingFile(modLoc("block/" + name
                            + (direction == Direction.SOUTH || direction == Direction.WEST ? "_side_alt" : "_side"))))
                    .rotationY(direction == Direction.EAST || direction == Direction.WEST ? 90 : 0).uvLock(true).addModel()
                    .condition(switch (direction) {
                        case NORTH -> BlockStateProperties.NORTH;
                        case EAST -> BlockStateProperties.EAST;
                        case SOUTH -> BlockStateProperties.SOUTH;
                        default -> BlockStateProperties.WEST;
                    }, true).end());
        }

        private void ropeFenceModels(String name) {
            ResourceLocation texture = modLoc("block/" + name);
            BlockModelBuilder post = customModel(name + "_post").texture("0", texture).texture("particle", texture);
            addPost(post, 7, 0, 7, 9, 16, 9, "#0");

            BlockModelBuilder side = customModel(name + "_side").texture("1", texture);
            addFenceSide(side, 0, 7, 16, 7, 1, 0, 14);
            BlockModelBuilder sideAlt = customModel(name + "_side_alt").texture("1", texture)
                    .texture("particle", texture);
            addFenceSide(sideAlt, 9, 16, 0, 9, 1, 0, 14);

            BlockModelBuilder inventory = customModel(name + "_inventory").texture("1", texture);
            addPost(inventory, 7, 0, 0, 9, 16, 2, "#1");
            addPost(inventory, 7, 0, 14, 9, 16, 16, "#1");
            addFenceSide(inventory, 8, 14, 0, 1, 3, 8, 14);
            addFenceSide(inventory, 2, 8, 0, 9, 3, 2, 14);
            inventory.transforms()
                    .transform(ItemDisplayContext.GUI).rotation(30, 135, 0).scale(0.625F, 0.625F, 0.625F).end()
                    .transform(ItemDisplayContext.FIXED).rotation(0, 90, 0).scale(0.5F, 0.5F, 0.5F).end().end();
        }

        private void addFenceSide(BlockModelBuilder model, float fromZ, float toZ, float eastU1, float westU1,
        float fromY, float originZ, float toY) {
            model.element().from(8, fromY, fromZ).to(8, toY, toZ)
                    .rotation().angle(0).axis(Direction.Axis.Y).origin(0, fromY - 4, originZ).end()
                    .face(Direction.EAST).uvs(eastU1, fromY == 1 ? 1 : 2, eastU1 + (toZ - fromZ), toY).texture("#1").end()
                    .face(Direction.WEST).uvs(westU1, fromY == 1 ? 1 : 2, westU1 + (toZ - fromZ), toY).texture("#1").end().end();
        }

        private void addPost(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            BlockModelBuilder.ElementBuilder element = model.element().from(x1, y1, z1).to(x2, y2, z2);
            for (Direction direction : Direction.values()) {
                BlockModelBuilder.ElementBuilder.FaceBuilder face = element.face(direction).texture(texture);
                if (direction.getAxis().isVertical()) face.uvs(5, 14, 7, 16).cullface(direction);
                else face.uvs(7, 0, 9, 16);
                face.end();
            }
            element.end();
        }

        private void ropeFenceGateBlockState(RegistryObject<? extends Block> block, String name) {
            ropeFenceGateModels(name);
            getVariantBuilder(block.get()).forAllStates(state -> {
                boolean open = state.getValue(BlockStateProperties.OPEN);
                boolean inWall = state.getValue(BlockStateProperties.IN_WALL);
                String modelName = name + "_gate" + (inWall ? "_wall" : "") + (open ? "_open" : "");
                return ConfiguredModel.builder().modelFile(models().getExistingFile(modLoc("block/" + modelName)))
                        .rotationY(((int) state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot() + (open ? 90 : 0)) % 360)
                        .uvLock(true).build();
            });
        }
    private void registerTrapdoors() {
        trapdoorBlockWithRenderType(FABlocks.UPCYCLED_TRAPDOOR.get(), modLoc("block/upcycled_trapdoor"), true, "cutout");
    }


    private void ropeFenceGateModels(String name) {
        String gateName = name + "_gate";
        BlockModelBuilder closed = customModel(gateName).texture("1", modLoc("block/" + gateName));
        addGatePost(closed, 14, 16, "#1", Direction.EAST);
        addGatePost(closed, 0, 2, "#1", Direction.WEST);
        addGatePanel(closed, 2, 3, 14, 14, "#1");
        gateDisplay(closed);

        BlockModelBuilder open = customModel(gateName + "_open").texture("2", modLoc("block/" + gateName))
                .texture("3", modLoc("block/" + gateName + "_open"))
                .texture("particle", modLoc("block/" + gateName + "_open"));
        addGatePost(open, 14, 16, "#2", Direction.EAST);
        addGatePost(open, 0, 2, "#2", Direction.WEST);
        addCoiledGate(open, 1, 3, 4, 12, "#3");

        BlockModelBuilder wall = customModel(gateName + "_wall").texture("2", modLoc("block/" + gateName + "_wall"));
        addGatePanel(wall, 0, 4, 16, 15, "#2");
        gateDisplay(wall);
        BlockModelBuilder wallOpen = customModel(gateName + "_wall_open").texture("2", modLoc("block/" + gateName + "_open"));
        addCoiledGate(wallOpen, 0, 2, 5, 13, "#2");
        gateDisplay(wallOpen);
    }

    private BlockModelBuilder customModel(String name) {
        return models().getBuilder(name).parent(models().getExistingFile(mcLoc("block/block"))).renderType("minecraft:cutout");
    }

    private void addGatePost(BlockModelBuilder model, float x1, float x2, String texture, Direction cull) {
        BlockModelBuilder.ElementBuilder e = model.element().from(x1, 0, 7).to(x2, 14, 9);
        for (Direction d : Direction.values()) {
            BlockModelBuilder.ElementBuilder.FaceBuilder f = e.face(d).texture(texture);
            if (d.getAxis().isVertical()) f.uvs(2, 14, 4, 16);
            else f.uvs(0, 2, 2, 16);
            if (d == cull || d == Direction.DOWN) f.cullface(d);
            f.end();
        }
        e.end();
    }

    private void addGatePanel(BlockModelBuilder model, float x1, float y1, float x2, float y2, String texture) {
        BlockModelBuilder.ElementBuilder e = model.element().from(x1, y1, 8).to(x2, y2, 8);
        for (Direction d : Direction.values()) e.face(d).uvs(x1, 3, x2, 14).texture(texture).end();
        e.end();
    }

    private void addCoiledGate(BlockModelBuilder model, float x1, float x2, float y1, float y2, String texture) {
        model.element().from(x1, y1, 6).to(x2, y2, 10)
                .face(Direction.NORTH).uvs(4, 0, 6, 8).texture(texture).end()
                .face(Direction.EAST).uvs(2, 0, 6, 8).texture(texture).end()
                .face(Direction.SOUTH).uvs(2, 0, 2, 8).texture(texture).end()
                .face(Direction.WEST).uvs(6, 0, 2, 8).texture(texture).end()
                .face(Direction.UP).uvs(2, 3, 4, 7).texture(texture).end()
                .face(Direction.DOWN).uvs(2, 2, 4, 6).texture(texture).end().end();
    }
    private void gateDisplay(BlockModelBuilder model) {
            model.transforms().transform(ItemDisplayContext.GUI).rotation(30, 45, 0).scale(0.625F, 0.7F, 0.7F).end()
                    .transform(ItemDisplayContext.FIXED).scale(0.5F, 0.5F, 0.5F).end().end();
    }

    private void registerAlabasterBuildingBlocks() {
        BlockModelBuilder blockModel = models().cubeAll(Objects.requireNonNull(FABlocks.ALABASTER_BLOCK.getId()).getPath(), modLoc("block/alabaster_block"));
        simpleBlock(FABlocks.ALABASTER_BLOCK.get(), blockModel);
        simpleBlock(FABlocks.ALABASTER_BRICKS.get(), models().cubeAll(Objects.requireNonNull(FABlocks.ALABASTER_BRICKS.getId()).getPath(), modLoc("block/alabaster_bricks")));
        slabBlock(FABlocks.ALABASTER_SLAB.get(), modLoc("block/alabaster_block"), modLoc("block/alabaster_block"));
        stairsBlock(FABlocks.ALABASTER_STAIRS.get(), modLoc("block/alabaster_block"));
        wallBlock(FABlocks.ALABASTER_WALL.get(), modLoc("block/alabaster_block"));
        axisBlock(FABlocks.ALABASTER_PILLAR.get(), modLoc("block/alabaster_pillar_side"), modLoc("block/alabaster_pillar_top"));

}



    private void registerCabinets() {
        List<CabinetDefinition> cabinets = List.of(
                new CabinetDefinition(FABlocks.OAK_BUTCHER_BLOCK_CABINET, "oak", new ResourceLocation("minecraft", "block/oak_planks"), modLoc("block/oak_butcher_block_cabinet_top")),
                new CabinetDefinition(FABlocks.SPRUCE_BUTCHER_BLOCK_CABINET, "spruce", new ResourceLocation("minecraft", "block/spruce_planks"), modLoc("block/spruce_butcher_block_cabinet_top")),
                new CabinetDefinition(FABlocks.BIRCH_BUTCHER_BLOCK_CABINET, "birch", new ResourceLocation("minecraft", "block/birch_planks"), modLoc("block/birch_butcher_block_cabinet_top")),
                new CabinetDefinition(FABlocks.JUNGLE_BUTCHER_BLOCK_CABINET, "jungle", new ResourceLocation("minecraft", "block/jungle_planks"), modLoc("block/jungle_butcher_block_cabinet_top")),
                new CabinetDefinition(FABlocks.ACACIA_BUTCHER_BLOCK_CABINET, "acacia", new ResourceLocation("minecraft", "block/acacia_planks"), modLoc("block/acacia_butcher_block_cabinet_top")),
                new CabinetDefinition(FABlocks.DARK_OAK_BUTCHER_BLOCK_CABINET, "dark_oak", new ResourceLocation("minecraft", "block/dark_oak_planks"), modLoc("block/dark_oak_butcher_block_cabinet_top")),
                new CabinetDefinition(FABlocks.MANGROVE_BUTCHER_BLOCK_CABINET, "mangrove", new ResourceLocation("minecraft", "block/mangrove_planks"), modLoc("block/mangrove_butcher_block_cabinet_top")),
                new CabinetDefinition(FABlocks.CHERRY_BUTCHER_BLOCK_CABINET, "cherry", new ResourceLocation("minecraft", "block/cherry_planks"), modLoc("block/cherry_butcher_block_cabinet_top")),
                new CabinetDefinition(FABlocks.BAMBOO_BUTCHER_BLOCK_CABINET, "bamboo", new ResourceLocation("minecraft", "block/bamboo_planks"), modLoc("block/bamboo_butcher_block_cabinet_top")),
                new CabinetDefinition(FABlocks.CRIMSON_BUTCHER_BLOCK_CABINET, "crimson", new ResourceLocation("minecraft", "block/crimson_planks"), modLoc("block/crimson_butcher_block_cabinet_top")),
                new CabinetDefinition(FABlocks.WARPED_BUTCHER_BLOCK_CABINET, "warped", new ResourceLocation("minecraft", "block/warped_planks"), modLoc("block/warped_butcher_block_cabinet_top")),
                new CabinetDefinition(FABlocks.UPCYCLED_BUTCHER_BLOCK_CABINET, "upcycled", modLoc("block/upcycled_cabinet_top"), modLoc("block/upcycled_butcher_block_top")),
                //Other Mods
                new CabinetDefinition(FAxCrabbersBlocks.PALM_BUTCHER_BLOCK_CABINET, "palm", fallbackTexture(new ResourceLocation("crabbersdelight", "block/palm_planks"), new ResourceLocation("minecraft", "block/oak_planks")), modLoc("block/palm_butcher_block_cabinet_top")),
                new CabinetDefinition(FAxForagersBlocks.LILAC_BUTCHER_BLOCK_CABINET, "lilac", fallbackTexture(new ResourceLocation("foragersinsight", "block/lilac_planks"), new ResourceLocation("minecraft", "block/oak_planks")), modLoc("block/lilac_butcher_block_cabinet_top"))

        );

        cabinets.forEach(cabinet -> registerButcherBlockCabinet(
                cabinet.block(),
                cabinet.woodType(),
                cabinet.bottomTexture(),
                cabinet.topTexture()
        ));
        registerUpcycledCabinet();
    }


    private void registerRacks() {
        List<RackDefinition> racks = List.of(
                new RackDefinition(FABlocks.OAK_RACK, "oak", false),
                new RackDefinition(FABlocks.SPRUCE_RACK, "spruce", false),
                new RackDefinition(FABlocks.BIRCH_RACK, "birch", false),
                new RackDefinition(FABlocks.JUNGLE_RACK, "jungle", false),
                new RackDefinition(FABlocks.ACACIA_RACK, "acacia", false),
                new RackDefinition(FABlocks.DARK_OAK_RACK, "dark_oak", false),
                new RackDefinition(FABlocks.MANGROVE_RACK, "mangrove", false),
                new RackDefinition(FABlocks.CHERRY_RACK, "cherry", false),
                new RackDefinition(FABlocks.BAMBOO_RACK, "bamboo", true),
                new RackDefinition(FABlocks.CRIMSON_RACK, "crimson", false),
                new RackDefinition(FABlocks.WARPED_RACK, "warped", false),
                new RackDefinition(FABlocks.ALABASTER_RACK, "alabaster", false)
        );

        racks.forEach(rack -> registerRack(rack.block(), rack.woodType(), rack.bamboo()));
    }


    private void registerRack(RegistryObject<? extends Block> block, String woodType, boolean isBamboo) {
        String name = Objects.requireNonNull(block.getId()).getPath();
        BlockModelBuilder model = block == FABlocks.ALABASTER_RACK
                ? alabasterRackModel(name)
                : defaultRackModel(name, woodType, isBamboo);

        getVariantBuilder(block.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(((int) state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot() + 180) % 360)
                .build());
    }

    private BlockModelBuilder defaultRackModel(String name, String woodType, boolean isBamboo) {
        ResourceLocation sideTexture = rackSideTexture(woodType, isBamboo);
        ResourceLocation topTexture = rackTopTexture(woodType, isBamboo);

        ResourceLocation particleTexture = isBamboo
                ? new ResourceLocation("minecraft", "block/stripped_bamboo_block_top")
                : topTexture;

        BlockModelBuilder model = models().getBuilder(name)
                .texture("4", sideTexture)
                .texture("5", topTexture)
                .texture("particle", particleTexture);

    BlockModelBuilder.ElementBuilder element = model.element()
                .from(0.0F, 6.0F, 5.0F)
                .to(16.0F, 10.0F, 16.0F)
                .rotation().angle(0.0F).axis(Direction.Axis.Y).origin(0.0F, 6.0F, 5.0F).end();

        if (isBamboo) {
            element.face(Direction.NORTH).uvs(0.0F, 8.0F, 16.0F, 12.0F).texture("#5").end()
                    .face(Direction.EAST).uvs(0.0F, 4.0F, 4.0F, 16.0F).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture("#4").end()
                    .face(Direction.SOUTH).uvs(16.0F, 8.0F, 0.0F, 12.0F).texture("#5").end()
                    .face(Direction.WEST).uvs(0.0F, 4.0F, 4.0F, 16.0F).rotation(ModelBuilder.FaceRotation.COUNTERCLOCKWISE_90).texture("#4").end()
                    .face(Direction.UP).uvs(16.0F, 0.0F, 0.0F, 12.0F).texture("#4").end()
                    .face(Direction.DOWN).uvs(0.0F, 4.0F, 16.0F, 16.0F).texture("#4").end();
        } else {
            element.face(Direction.NORTH).uvs(0.0F, 6.0F, 16.0F, 10.0F).texture("#5").end()
                    .face(Direction.EAST).uvs(2.0F, 6.0F, 14.0F, 10.0F).rotation(ModelBuilder.FaceRotation.UPSIDE_DOWN).texture("#5").end()
                    .face(Direction.SOUTH).uvs(16.0F, 6.0F, 0.0F, 10.0F).texture("#5").end()
                    .face(Direction.WEST).uvs(2.0F, 6.0F, 14.0F, 10.0F).rotation(ModelBuilder.FaceRotation.UPSIDE_DOWN).texture("#5").end()
                    .face(Direction.UP).uvs(16.0F, 2.0F, 0.0F, 14.0F).texture("#4").end()
                    .face(Direction.DOWN).uvs(0.0F, 2.0F, 16.0F, 14.0F).texture("#4").end();
        }

        element.end();

        model.transforms()
                .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(75.0F, 45.0F, 0.0F).translation(0.0F, 2.5F, 0.0F).scale(0.375F, 0.375F, 0.375F).end()
                .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND).rotation(75.0F, 45.0F, 0.0F).translation(0.0F, 2.5F, 0.0F).scale(0.375F, 0.375F, 0.375F).end()
                .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0.0F, 45.0F, 0.0F).scale(0.4F, 0.4F, 0.4F).end()
                .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(0.0F, -135.0F, 0.0F).scale(0.4F, 0.4F, 0.4F).end()
                .transform(ItemDisplayContext.GROUND).translation(0.0F, 3.0F, 0.0F).scale(0.25F, 0.25F, 0.25F).end()
                .transform(ItemDisplayContext.GUI).rotation(30.0F, -135.0F, 0.0F).translation(1.25F, -4.0F, 0.0F).scale(0.625F, 0.625F, 0.625F).end()
                .transform(ItemDisplayContext.FIXED).scale(0.5F, 0.5F, 0.5F).end()
                .end();
        return model;
    }

    private BlockModelBuilder alabasterRackModel(String name) {
        BlockModelBuilder model = models().getBuilder(name)
                .texture("2", modLoc("block/alabaster_counter_bottom"))
                .texture("3", modLoc("block/alabaster_table"))
                .texture("6", modLoc("block/alabaster_counter_top"))
                .texture("particle", modLoc("block/alabaster_counter_bottom"));

        model.element()
                .from(0.0F, 6.0F, 5.0F)
                .to(16.0F, 10.0F, 16.0F)
                .rotation().angle(0.0F).axis(Direction.Axis.Y).origin(0.0F, 6.0F, 5.0F).end()
                .face(Direction.NORTH).uvs(0.0F, 0.0F, 4.0F, 16.0F).rotation(ModelBuilder.FaceRotation.COUNTERCLOCKWISE_90).texture("#3").end()
                .face(Direction.EAST).uvs(1.0F, 4.0F, 5.0F, 16.0F).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture("#3").end()
                .face(Direction.SOUTH).uvs(4.0F, 0.0F, 0.0F, 16.0F).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture("#3").end()
                .face(Direction.WEST).uvs(1.0F, 4.0F, 5.0F, 16.0F).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture("#3").end()
                .face(Direction.UP).uvs(16.0F, 2.0F, 0.0F, 14.0F).texture("#6").end()
                .face(Direction.DOWN).uvs(2.0F, 0.0F, 14.0F, 16.0F).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture("#2").end()
                .end();

        model.transforms()
                .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(75.0F, 45.0F, 0.0F).translation(0.0F, 2.5F, 0.0F).scale(0.375F, 0.375F, 0.375F).end()
                .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND).rotation(75.0F, 45.0F, 0.0F).translation(0.0F, 2.5F, 0.0F).scale(0.375F, 0.375F, 0.375F).end()
                .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0.0F, 45.0F, 0.0F).scale(0.4F, 0.4F, 0.4F).end()
                .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(0.0F, -135.0F, 0.0F).scale(0.4F, 0.4F, 0.4F).end()
                .transform(ItemDisplayContext.GROUND).translation(0.0F, 3.0F, 0.0F).scale(0.25F, 0.25F, 0.25F).end()
                .transform(ItemDisplayContext.GUI).rotation(30.0F, -135.0F, 0.0F).translation(1.25F, -4.0F, 0.0F).scale(0.625F, 0.625F, 0.625F).end()
                .transform(ItemDisplayContext.FIXED).scale(0.5F, 0.5F, 0.5F).end()
                .end();
        return model;
    }
    private ResourceLocation rackSideTexture(String woodType, boolean isBamboo) {
        if (isBamboo) {
            return new ResourceLocation("minecraft", "block/stripped_bamboo_block");
        }

        if ("alabaster".equals(woodType)) {
            return modLoc("block/alabaster_table");
        }

        if ("crimson".equals(woodType) || "warped".equals(woodType)) {
            return new ResourceLocation("minecraft", "block/stripped_" + woodType + "_stem");
        }

        return new ResourceLocation("minecraft", "block/stripped_" + woodType + "_log");
    }

    private ResourceLocation rackTopTexture(String woodType, boolean isBamboo) {
        if (isBamboo) {
            return new ResourceLocation("minecraft", "block/bamboo_block_top");
        }

        if ("alabaster".equals(woodType)) {
            return modLoc("block/alabaster_counter_top");
        }

        if ("crimson".equals(woodType) || "warped".equals(woodType)) {
            return new ResourceLocation("minecraft", "block/stripped_" + woodType + "_stem_top");
        }

        return new ResourceLocation("minecraft", "block/stripped_" + woodType + "_log_top");
    }

    private record RackDefinition(RegistryObject<? extends Block> block, String woodType, boolean bamboo) {
    }



    private void registerFloatingCounters() {
        List<FloatingCounterDefinition> floatingCounters = List.of(
                new FloatingCounterDefinition(FABlocks.OAK_FLOATING_COUNTER, "oak", new ResourceLocation("minecraft", "block/oak_planks")),
                new FloatingCounterDefinition(FABlocks.SPRUCE_FLOATING_COUNTER, "spruce", new ResourceLocation("minecraft", "block/spruce_planks")),
                new FloatingCounterDefinition(FABlocks.BIRCH_FLOATING_COUNTER, "birch", new ResourceLocation("minecraft", "block/birch_planks")),
                new FloatingCounterDefinition(FABlocks.JUNGLE_FLOATING_COUNTER, "jungle", new ResourceLocation("minecraft", "block/jungle_planks")),
                new FloatingCounterDefinition(FABlocks.ACACIA_FLOATING_COUNTER, "acacia", new ResourceLocation("minecraft", "block/acacia_planks")),
                new FloatingCounterDefinition(FABlocks.DARK_OAK_FLOATING_COUNTER, "dark_oak", new ResourceLocation("minecraft", "block/dark_oak_planks")),
                new FloatingCounterDefinition(FABlocks.MANGROVE_FLOATING_COUNTER, "mangrove", new ResourceLocation("minecraft", "block/mangrove_planks")),
                new FloatingCounterDefinition(FABlocks.CHERRY_FLOATING_COUNTER, "cherry", new ResourceLocation("minecraft", "block/cherry_planks")),
                new FloatingCounterDefinition(FABlocks.BAMBOO_FLOATING_COUNTER, "bamboo", new ResourceLocation("minecraft", "block/bamboo_planks")),
                new FloatingCounterDefinition(FABlocks.CRIMSON_FLOATING_COUNTER, "crimson", new ResourceLocation("minecraft", "block/crimson_planks")),
                new FloatingCounterDefinition(FABlocks.WARPED_FLOATING_COUNTER, "warped", new ResourceLocation("minecraft", "block/warped_planks"))
        );

        floatingCounters.forEach(counter -> registerFloatingCounter(counter.block(), counter.woodType(), counter.bottomTexture()));
        registerFloatingCounter(FABlocks.LILAC_FLOATING_COUNTER, "lilac", new ResourceLocation("foragersinsight", "block/lilac_planks"));
        registerFloatingCounter(FABlocks.PALM_FLOATING_COUNTER, "palm", new ResourceLocation("crabbersdelight", "block/palm_planks"));
        uniquefloatingCounter(FABlocks.ALABASTER_FLOATING_COUNTER,
                modLoc("block/alabaster_counter_bottom"),
                modLoc("block/alabaster_counter_front"),
                modLoc("block/alabaster_counter_side"),
                modLoc("block/alabaster_counter_top"));
    }
    private void registerCanvasRugs() {
        FARugs.canvasRugs().forEach(rug -> {
            String name = Objects.requireNonNull(rug.getId()).getPath();
            ModelFile model = models().getBuilder(name)
                    .parent(new ModelFile.UncheckedModelFile(new ResourceLocation("farmersdelight", "block/canvas_rug")))
                    .renderType("minecraft:cutout")
                    .texture("body", modLoc("block/" + name))
                    .texture("rug", modLoc("block/" + name))
                    .texture("main", modLoc("block/" + name))
                    .texture("extrudes", modLoc("block/" + name + "_extrudes"))
                    .texture("extrude", modLoc("block/" + name + "_extrudes"))
                    .texture("edge", modLoc("block/" + name + "_extrudes"))
                    .texture("sides", modLoc("block/" + name + "_extrudes"))
                    .texture("fraying", modLoc("block/" + name + "_extrudes"))
                    .texture("particle", modLoc("block/" + name));
            simpleBlock(rug.get(), model);
        });
    }

    private void registerFloatingCounter(
            RegistryObject<? extends Block> block,
            String woodType,
            ResourceLocation bottomTexture
    ) {
        ResourceLocation topTexture = fallbackTexture(
                modLoc("block/" + woodType + "_butcher_block_cabinet_top"),
                modLoc("block/oak_butcher_block_cabinet_top")
        );

        ResourceLocation openTexture = fallbackTexture(
                modLoc("block/" + woodType + "_counter_open"),
                modLoc("block/" + woodType + "_butcher_block_cabinet_front_open")
        );

        floatingCounterModels(
                block,
                bottomTexture,
                floatingCounterFrontTexture(woodType),
                openTexture,
                floatingCounterSideTexture(woodType),
                topTexture,
                topTexture
        );
    }

    private void uniquefloatingCounter(
            RegistryObject<? extends Block> block,
            ResourceLocation bottomTexture,
            ResourceLocation frontTexture,
            ResourceLocation sideTexture,
            ResourceLocation topTexture
    ) {
        floatingCounterModels(
                block,
                bottomTexture,
                frontTexture,
                modLoc("block/alabaster_counter_open"),
                sideTexture,
                topTexture,
                bottomTexture
        );
    }

    private void floatingCounterModels(
            RegistryObject<? extends Block> block,
            ResourceLocation bottomTexture,
            ResourceLocation frontTexture,
            ResourceLocation openTexture,
            ResourceLocation sideTexture,
            ResourceLocation topTexture,
            ResourceLocation particleTexture
    ) {
        String name = block.getId().getPath();

        ModelFile singleClosed = floatingCounterModel(
                name, false, bottomTexture, frontTexture,
                sideTexture, topTexture, particleTexture);

        ModelFile singleOpen = floatingCounterModel(
                name + "_open", false, bottomTexture, openTexture,
                sideTexture, topTexture, particleTexture);

        ModelFile doubleClosed = floatingCounterModel(
                name + "_double", true, bottomTexture, frontTexture,
                sideTexture, topTexture, particleTexture);

        ModelFile doubleOpen = floatingCounterModel(
                name + "_double_open", true, bottomTexture, openTexture,
                sideTexture, topTexture, particleTexture);

        getVariantBuilder(block.get()).forAllStates(state -> {
            boolean doubled = state.getValue(FloatingDrawerBlock.DOUBLE);
            boolean open = state.getValue(FloatingDrawerBlock.OPEN);

            ModelFile model = doubled
                    ? (open ? doubleOpen : doubleClosed)
                    : (open ? singleOpen : singleClosed);

            return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(((int) state.getValue(
                            BlockStateProperties.HORIZONTAL_FACING).toYRot() + 180) % 360)
                    .build();
        });
    }

    private ModelFile floatingCounterModel(
            String name,
            boolean doubled,
            ResourceLocation bottomTexture,
            ResourceLocation frontTexture,
            ResourceLocation sideTexture,
            ResourceLocation topTexture,
            ResourceLocation particleTexture
    ) {
        return models().withExistingParent(
                        name,
                        modLoc("block/template/" + (doubled ? "double_counter" : "floating_counter"))
                )
                .texture("bottom", bottomTexture)
                .texture("front", frontTexture)
                .texture("side", sideTexture)
                .texture("top", topTexture)
                .texture("particle", particleTexture);
    }
    private record FloatingCounterDefinition(RegistryObject<? extends Block> block, String woodType, ResourceLocation bottomTexture) {
    }

    private ResourceLocation floatingCounterSideTexture(String woodType) {
        return fallbackTexture(
                modLoc("block/" + woodType + "_counter_side"),
                fallbackTexture(
                        modLoc("block/" + woodType + "_counter_front_side"),
                        fallbackTexture(
                                modLoc("block/" + woodType + "_butcher_block_cabinet_side"),
                                modLoc("block/oak_counter_side")
                        )
                )
        );
    }

    private ResourceLocation floatingCounterFrontTexture(String woodType) {
        return fallbackTexture(
                modLoc("block/" + woodType + "_counter_front"),
                fallbackTexture(
                        modLoc("block/" + woodType + "_butcher_block_cabinet_front"),
                        modLoc("block/oak_counter_front")
                )
        );
    }

    private ResourceLocation fallbackTexture(ResourceLocation primary, ResourceLocation fallback) {
        return fileHelper != null && fileHelper.exists(primary, PackType.CLIENT_RESOURCES, ".png", "textures")
                ? primary
                : fallback;
    }

    private void registerDiffusers() {
        FAxForagersBlocks.diffusers().forEach(this::registerDiffuser);
    }

    private void registerDiffuser(RegistryObject<? extends Block> diffuser) {
        String name = Objects.requireNonNull(diffuser.getId()).getPath();
        ModelFile model = models().getBuilder(name)
                .parent(new ModelFile.UncheckedModelFile(new ResourceLocation("foragersinsight", "block/diffuser")))
                .texture("1", modLoc("block/" + name + "_bottom"))
                .texture("2", modLoc("block/" + name + "_side"))
                .texture("3", modLoc("block/" + name + "_top"))
                .texture("particle", modLoc("block/" + name + "_side"));
        simpleBlock(diffuser.get(), model);
    }


    private void registerCuttingBoards() {
        FABlocks.allCuttingBoards().forEach(this::registerCuttingBoard);
    }

    private void registerCookingPots() {
        List<CookingPotDefinition> cookingPots = List.of(
                new CookingPotDefinition(FABlocks.COPPER_COOKING_POT, "copper", "block/copper_cooking_pot_bottom"),
                new CookingPotDefinition(FABlocks.GOLDEN_COOKING_POT, "golden", "block/golden_cooking_pot_bottom"),
                new CookingPotDefinition(FABlocks.ALABASTER_COOKING_POT, "alabaster", "block/alabaster_cooking_pot_bottom"),
                new CookingPotDefinition(FAxCrabbersBlocks.PEARLESCENT_COOKING_POT, "pearlescent", "block/pearlescent_cooking_pot_bottom")
        );
        cookingPots.forEach(pot -> registerCookingPot(pot.block(), pot.materialName(), modLoc(pot.bottomTexturePath())));
        registerTerracottaCookingPot();
    }

    private void registerSkillets() {
        FAxCrabbersBlocks.skillets().forEach(this::registerSkillet);
    }

    //STOVE VARIANTS
    private void registerStoves() {
        RegistryObject<? extends StoveBlock> stove = FABlocks.ALABASTER_STOVE;
        ModelFile offModel = models().getBuilder(stove.getId().getPath())
                .parent(new ModelFile.UncheckedModelFile(modLoc("block/template/orientable_with_bottom_back")))
                .texture("particle", modLoc("block/alabaster_stove_side"))
                .texture("side", modLoc("block/alabaster_stove_side"))
                .texture("front", modLoc("block/alabaster_stove_front"))
                .texture("back", modLoc("block/alabaster_stove_back"))
                .texture("bottom", modLoc("block/alabaster_stove_bottom"))
                .texture("top", modLoc("block/alabaster_stove_top"));
        ModelFile onModel = models().getBuilder(stove.getId().getPath() + "_on")
                .parent(new ModelFile.UncheckedModelFile(modLoc("block/template/orientable_with_bottom_back")))
                .texture("particle", modLoc("block/alabaster_stove_side"))
                .texture("side", modLoc("block/alabaster_stove_side"))
                .texture("front", modLoc("block/alabaster_stove_on"))
                .texture("back", modLoc("block/alabaster_stove_back"))
                .texture("bottom", modLoc("block/alabaster_stove_bottom"))
                .texture("top", modLoc("block/alabaster_stove_top_on"));

        getVariantBuilder(stove.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(StoveBlock.LIT) ? onModel : offModel)
                .rotationY(((int) state.getValue(StoveBlock.FACING).toYRot() + 180) % 360)
                .build());
    }

    //TERRACOTTA COOKING POT
    private void registerTerracottaCookingPot() {
        RegistryObject<CookingPotBlock> block = FABlocks.TERRACOTTA_COOKING_POT;
        ResourceLocation handleTexture = modLoc("block/terracotta_cooking_pot_handle");

        Map<TerracottaCookingPotColor, ModelFile> baseModels = new EnumMap<>(TerracottaCookingPotColor.class);
        Map<TerracottaCookingPotColor, ModelFile> trayModels = new EnumMap<>(TerracottaCookingPotColor.class);
        Map<TerracottaCookingPotColor, ModelFile> handleModels = new EnumMap<>(TerracottaCookingPotColor.class);

        for (TerracottaCookingPotColor color : TerracottaCookingPotColor.values()) {
            String suffix = color.getSerializedName();
            String modelBaseName = suffix.equals(TerracottaCookingPotColor.NONE.getSerializedName()) ? "terracotta_cooking_pot" : "terracotta_cooking_pot_" + suffix;

            ResourceLocation sideTexture = color.sideTexture();
            ResourceLocation topTexture = color.topTexture();
            ResourceLocation bottomTexture = color.bottomTexture();
            ResourceLocation partsTexture = color.partsTexture();
            ResourceLocation trayTop = modLoc("block/cooking_pot_tray_top");
            ResourceLocation traySide = modLoc("block/cooking_pot_tray_side");

            baseModels.put(color, terracottaCookingPotModel(modelBaseName, sideTexture, topTexture, bottomTexture, partsTexture));
            trayModels.put(color, terracottaCookingPotTrayModel(modelBaseName + "_tray", sideTexture, topTexture, bottomTexture, partsTexture, trayTop, traySide));
            handleModels.put(color, terracottaCookingPotHandleModel(modelBaseName + "_handle", sideTexture, topTexture, bottomTexture, partsTexture, handleTexture));
        }

        getVariantBuilder(block.get()).forAllStates(state -> {
            Direction direction = state.getValue(CookingPotBlock.FACING);
            CookingPotSupport support = state.getValue(CookingPotBlock.SUPPORT);
            TerracottaCookingPotColor color = state.getValue(TerracottaCookingPotBlock.COLOR);
            ModelFile model = switch (support) {
                case TRAY -> trayModels.get(color);
                case HANDLE -> handleModels.get(color);
                default -> baseModels.get(color);
            };
            return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY((int) direction.toYRot())
                    .build();
        });
    }

    //CUTTING BOARD VARIANTS
    private void registerCuttingBoard(RegistryObject<CuttingBoardBlock> block) {
        String name = Objects.requireNonNull(block.getId()).getPath();
        ModelFile model = models()
                .getBuilder(name)
                .parent(new ModelFile.UncheckedModelFile("farmersdelight:block/cutting_board"))
                .texture("particle", modLoc("block/" + name))
                .texture("main", modLoc("block/" + name))
                .texture("top", modLoc("block/" + name))
                .texture("board", modLoc("block/" + name))
                .texture("wood", modLoc("block/" + name))
                .texture("planks", modLoc("block/" + name))
                .texture("side", modLoc("block/" + name))
                .texture("bottom", modLoc("block/" + name))
                .renderType("minecraft:cutout");
        horizontalFacingBlock(block.get(), model);
    }

    //BUTCHER BLOCK VARIANTS
    private void registerButcherBlockCabinet(RegistryObject<? extends Block> block, String woodType, ResourceLocation bottomTexture, ResourceLocation topTexture) {
        String name = block.getId().getPath();
        ModelFile closed = models().getBuilder(name)
                .parent(new ModelFile.UncheckedModelFile("minecraft:block/orientable_with_bottom"))
                .texture("front", modLoc("block/" + cabinetTexture(woodType, "front")))
                .texture("side", modLoc("block/" + cabinetTexture(woodType, "side")))
                .texture("top", topTexture)
                .texture("bottom", bottomTexture);
        ModelFile open = models().getBuilder(name + "_open")
                .parent(new ModelFile.UncheckedModelFile("minecraft:block/orientable_with_bottom"))
                .texture("front", modLoc("block/" + cabinetTexture(woodType, "front_open")))
                .texture("side", modLoc("block/" + cabinetTexture(woodType, "side")))
                .texture("top", topTexture)
                .texture("bottom", bottomTexture);

        getVariantBuilder(block.get()).forAllStates(state -> {
            Direction direction = state.getValue(ButcherBlockCabinetBlock.FACING);
            boolean openState = state.getValue(ButcherBlockCabinetBlock.OPEN);
            ModelFile model = openState ? open : closed;
            return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(((int) direction.toYRot()) % 360)
                    .build();
        });

    }
    private void registerUpcycledCabinet() {
        ModelFile closed = models().orientableWithBottom("upcycled_cabinet",
                modLoc("block/upcycled_cabinet_side"),
                modLoc("block/upcycled_cabinet_front"),
                modLoc("block/upcycled_cabinet_top"),
                modLoc("block/upcycled_cabinet_top"));
        ModelFile open = models().orientableWithBottom("upcycled_cabinet_open",
                modLoc("block/upcycled_cabinet_side"),
                modLoc("block/upcycled_cabinet_front_open"),
                modLoc("block/upcycled_cabinet_top"),
                modLoc("block/upcycled_cabinet_top"));

        getVariantBuilder(FABlocks.UPCYCLED_CABINET.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(CabinetBlock.OPEN) ? open : closed)
                .rotationY(((int) state.getValue(CabinetBlock.FACING).toYRot() + 180) % 360)
                .build());
    }

    private String cabinetTexture(String type, String face) {
        if (type.equals("upcycled")) return "upcycled_butcher_block_" + face;
        if (type.equals("upcycled_cabinet")) return "upcycled_cabinet_" + face;
        return type + "_butcher_block_cabinet_" + face;
    }

    //COOKING POT VARIANT STUFF
    private void registerCookingPot(RegistryObject<CookingPotBlock> block, String materialName, ResourceLocation bottomTexture) {
        ModelFile pot = cookingPotModel(materialName, bottomTexture);
        ModelFile tray = cookingPotTrayModel(materialName, bottomTexture);
        ModelFile handle = cookingPotHandleModel(materialName, bottomTexture);

        getVariantBuilder(block.get()).forAllStates(state -> {
            Direction direction = state.getValue(CookingPotBlock.FACING);
            CookingPotSupport support = state.getValue(CookingPotBlock.SUPPORT);
            ModelFile model = switch (support) {
                case TRAY -> tray;
                case HANDLE -> handle;
                default -> pot;
            };
            return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(((int) direction.toYRot()) % 360)
                    .build();
        });

    }

    private BlockModelBuilder cookingPotModel(String materialName, ResourceLocation bottomTexture) {
        return baseCookingPotModel(materialName + "_cooking_pot", materialName, bottomTexture)
                .parent(new ModelFile.UncheckedModelFile("farmersdelight:block/cooking_pot"));
    }

    private BlockModelBuilder cookingPotTrayModel(String materialName, ResourceLocation bottomTexture) {
        return baseCookingPotModel(materialName + "_cooking_pot_tray", materialName, bottomTexture)
                .parent(new ModelFile.UncheckedModelFile("farmersdelight:block/cooking_pot_tray"))
                .texture("tray_top", modLoc("block/" + materialName + "_cooking_pot_tray_top"))
                .texture("tray_side", modLoc("block/" + materialName + "_cooking_pot_tray_side"));
    }

    private BlockModelBuilder cookingPotHandleModel(String materialName, ResourceLocation bottomTexture) {
        return baseCookingPotModel(materialName + "_cooking_pot_handle", materialName, bottomTexture)
                .parent(new ModelFile.UncheckedModelFile("farmersdelight:block/cooking_pot_handle"))
                .texture("handle", modLoc("block/" + materialName + "_cooking_pot_handle"));
    }

    private BlockModelBuilder baseCookingPotModel(String name, String materialName, ResourceLocation bottomTexture) {
        ResourceLocation sideTexture = modLoc("block/" + materialName + "_cooking_pot_side");
        ResourceLocation topTexture = modLoc("block/" + materialName + "_cooking_pot_top");
        ResourceLocation partsTexture = modLoc("block/" + materialName + "_cooking_pot_parts");
        return baseCookingPotModel(name, sideTexture, topTexture, bottomTexture, partsTexture);
    }

    private BlockModelBuilder terracottaCookingPotModel(String name, ResourceLocation sideTexture, ResourceLocation topTexture, ResourceLocation bottomTexture, ResourceLocation partsTexture) {
        return baseCookingPotModel(name, sideTexture, topTexture, bottomTexture, partsTexture)
                .parent(new ModelFile.UncheckedModelFile("farmersdelight:block/cooking_pot"));
    }

    private BlockModelBuilder terracottaCookingPotTrayModel(String name, ResourceLocation sideTexture, ResourceLocation topTexture, ResourceLocation bottomTexture, ResourceLocation partsTexture, ResourceLocation trayTop, ResourceLocation traySide) {
        return baseCookingPotModel(name, sideTexture, topTexture, bottomTexture, partsTexture)
                .parent(new ModelFile.UncheckedModelFile("farmersdelight:block/cooking_pot_tray"))
                .texture("tray_top", trayTop)
                .texture("tray_side", traySide);
    }

    private BlockModelBuilder terracottaCookingPotHandleModel(String name, ResourceLocation sideTexture, ResourceLocation topTexture, ResourceLocation bottomTexture, ResourceLocation partsTexture, ResourceLocation handleTexture) {
        return baseCookingPotModel(name, sideTexture, topTexture, bottomTexture, partsTexture)
                .parent(new ModelFile.UncheckedModelFile("farmersdelight:block/cooking_pot_handle"))
                .texture("handle", handleTexture);
    }

    private BlockModelBuilder baseCookingPotModel(String name, ResourceLocation sideTexture, ResourceLocation topTexture, ResourceLocation bottomTexture, ResourceLocation partsTexture) {
        return models().getBuilder(name)
                .parent(new ModelFile.UncheckedModelFile("block/block"))
                .renderType("minecraft:cutout")
                .texture("particle", sideTexture)
                .texture("side", sideTexture)
                .texture("top", topTexture)
                .texture("parts", partsTexture)
                .texture("bottom", bottomTexture);
    }


    private void registerSkillet(RegistryObject<? extends Block> skillet) {
        String name = Objects.requireNonNull(skillet.getId()).getPath();
        ResourceLocation skilletModel = modLoc("block/" + name);
        ResourceLocation skilletTrayModel = modLoc("block/" + name + "_tray");

        ModelFile defaultModel = models().getBuilder(name)
                .parent(new ModelFile.UncheckedModelFile(new ResourceLocation("farmersdelight", "block/skillet")))
                .texture("particle", modLoc("block/" + name + "_top"))
                .texture("side", modLoc("block/" + name + "_side"))
                .texture("top", modLoc("block/" + name + "_top"))
                .texture("bottom", modLoc("block/" + name + "_bottom"));
        ModelFile trayModel = models().getBuilder(name + "_tray")
                .parent(new ModelFile.UncheckedModelFile(new ResourceLocation("farmersdelight", "block/skillet_tray")))
                .texture("particle", modLoc("block/" + name + "_side"))
                .texture("side", modLoc("block/" + name + "_side"))
                .texture("top", modLoc("block/" + name + "_top"))
                .texture("bottom", modLoc("block/" + name + "_bottom"))
                .texture("tray_top", modLoc("block/pearlescent_cooking_pot_tray_top"))
                .texture("tray_side", modLoc("block/pearlescent_cooking_pot_tray_side"));

        getVariantBuilder(skillet.get()).forAllStatesExcept(state -> {
            Direction direction = state.getValue(SkilletBlock.FACING);
            boolean support = state.getValue(SkilletBlock.SUPPORT);
            int rotation = ((int) direction.toYRot() + 180) % 360;

            return ConfiguredModel.builder()
                    .modelFile(support ? trayModel : defaultModel)
                    .rotationY(rotation)
                    .build();
        }, SkilletBlock.WATERLOGGED);
    }

    private record CabinetDefinition(RegistryObject<? extends Block> block, String woodType,
                                     ResourceLocation bottomTexture, ResourceLocation topTexture) {
    }

    private record CookingPotDefinition(RegistryObject<CookingPotBlock> block, String materialName,
                                        String bottomTexturePath) {
    }

    //CRABBERSDELIGHT CRAB TRAP VARIANTS
    private void registerCrabTraps() {
        ResourceLocation trapParent = new ResourceLocation("crabbersdelight", "block/crab_trap");
        ResourceLocation hangingParent = new ResourceLocation("crabbersdelight", "block/crab_trap_chain");
        FAxCrabbersBlocks.crabTraps().forEach(trap -> {
            String name = Objects.requireNonNull(trap.getId()).getPath();
            ModelFile trapModel = crabTrapModel(name, false, trapParent);
            ModelFile hangingModel = crabTrapModel(name, true, hangingParent);

            getVariantBuilder(trap.get()).forAllStates(state -> {
                Direction direction = state.getValue(CrabTrapBlock.FACING);
                boolean hanging = state.getValue(CrabTrapBlock.HANGING);
                ModelFile model = hanging ? hangingModel : trapModel;

                return ConfiguredModel.builder()
                        .modelFile(model)
                        .rotationY(((int) direction.toYRot()) % 360)
                        .build();
            });
        });
    }

    private ModelFile crabTrapModel(String name, boolean hanging, ResourceLocation parent) {
        String modelName = hanging ? name + "_chain" : name;
        ModelFile parentModel = new ModelFile.UncheckedModelFile(parent);

        ModelBuilder<?> builder = models().getBuilder(modelName)
                .parent(parentModel)
                .texture("0", modLoc("block/" + name + "_bottom"))
                .texture("1", modLoc("block/" + name + "_front"))
                .texture("3", modLoc("block/" + name + "_side"))
                .texture("4", modLoc("block/" + name + "_top"))
                .texture("7", modLoc("block/" + name + "_handles"))
                .texture("particle", modLoc("block/" + name + "_side"));

        if (hanging) {
            builder.texture("5", modLoc("block/" + name + "_handle_chain"));
        }

        return builder;
    }

private void registerStools() {
        List<StoolDefinition> stools = new ArrayList<>(List.of(
                new StoolDefinition(FABlocks.OAK_STOOL, "oak", new ResourceLocation("minecraft", "block/oak_log"), new ResourceLocation("minecraft", "block/stripped_oak_log")),
                new StoolDefinition(FABlocks.SPRUCE_STOOL, "spruce", new ResourceLocation("minecraft", "block/spruce_log"), new ResourceLocation("minecraft", "block/stripped_spruce_log")),
                new StoolDefinition(FABlocks.BIRCH_STOOL, "birch", new ResourceLocation("minecraft", "block/birch_log"), new ResourceLocation("minecraft", "block/stripped_birch_log")),
                new StoolDefinition(FABlocks.JUNGLE_STOOL, "jungle", new ResourceLocation("minecraft", "block/jungle_log"), new ResourceLocation("minecraft", "block/stripped_jungle_log")),
                new StoolDefinition(FABlocks.ACACIA_STOOL, "acacia", new ResourceLocation("minecraft", "block/acacia_log"), new ResourceLocation("minecraft", "block/stripped_acacia_log")),
                new StoolDefinition(FABlocks.DARK_OAK_STOOL, "dark_oak", new ResourceLocation("minecraft", "block/dark_oak_log"), new ResourceLocation("minecraft", "block/stripped_dark_oak_log")),
                new StoolDefinition(FABlocks.MANGROVE_STOOL, "mangrove", new ResourceLocation("minecraft", "block/mangrove_log"), new ResourceLocation("minecraft", "block/stripped_mangrove_log")),
                new StoolDefinition(FABlocks.CHERRY_STOOL, "cherry", new ResourceLocation("minecraft", "block/cherry_log"), new ResourceLocation("minecraft", "block/stripped_cherry_log")),
                new StoolDefinition(FABlocks.BAMBOO_STOOL, "bamboo", new ResourceLocation("minecraft", "block/bamboo_block"), new ResourceLocation("minecraft", "block/stripped_bamboo_block")),
                new StoolDefinition(FABlocks.CRIMSON_STOOL, "crimson", new ResourceLocation("minecraft", "block/crimson_stem"), new ResourceLocation("minecraft", "block/stripped_crimson_stem")),
                new StoolDefinition(FABlocks.WARPED_STOOL, "warped", new ResourceLocation("minecraft", "block/warped_stem"), new ResourceLocation("minecraft", "block/stripped_warped_stem")),

                new StoolDefinition(FAxForagersBlocks.LILAC_STOOL, "lilac", fallbackTexture(new ResourceLocation("foragersinsight", "block/lilac_log"), new ResourceLocation("minecraft", "block/oak_log")),
                        fallbackTexture(new ResourceLocation("farmersassortment", "block/stripped_lilac_log_big"), new ResourceLocation("minecraft", "block/stripped_oak_log")))));

        FADynamicFurniture.stoolDefinitions().forEach(definition -> stools.add(new StoolDefinition(
                definition.block(),
                Objects.requireNonNull(definition.block().getId()).getPath(),
                inferStoolLegTexture(definition.planksId()),
                fallbackTexture(definition.seatTexture(), new ResourceLocation("minecraft", "block/stripped_oak_log"))
        )));
        stools.forEach(this::registerStool);
    }
    private void registerStool(StoolDefinition stool) {
        String name = Objects.requireNonNull(stool.block().getId()).getPath();
        ModelFile baseModel = stoolModel(name, stool.legTexture(), stool.seatTexture());
        ModelFile pushedModel = stoolPushedModel(name + "_pushed", stool.legTexture(), stool.seatTexture());
        Map<FurnitureCoverType, ModelFile> rugModels = Arrays.stream(FurnitureCoverType.values())
                .filter(FurnitureCoverType::hasRug)
                .collect(LinkedHashMap::new, (models, rugType) ->
                                models.put(rugType, stoolRugModel(name + "_" + rugType.getSerializedName(), stool.woodType(), stool.legTexture(), stool.seatTexture(), rugType)),
                        Map::putAll);
        Map<FurnitureCoverType, ModelFile> pushedRugModels = Arrays.stream(FurnitureCoverType.values())
                .filter(FurnitureCoverType::hasRug)
                .collect(LinkedHashMap::new, (models, rugType) ->
                                models.put(rugType, stoolPushedRugModel(name + "_" + rugType.getSerializedName() + "_pushed", stool.woodType(), stool.legTexture(), stool.seatTexture(), rugType)),
                        Map::putAll);

        getVariantBuilder(stool.block().get()).forAllStates(state -> {
            Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            FurnitureCoverType rugType = state.getValue(StoolBlock.RUG);
         boolean pushed = state.getValue(StoolBlock.PUSHED);
            ModelFile selectedModel;
            if (pushed) {
                selectedModel = rugType.hasRug() ? pushedRugModels.getOrDefault(rugType, pushedModel) : pushedModel;
            } else {
                selectedModel = rugType.hasRug() ? rugModels.getOrDefault(rugType, baseModel) : baseModel;
            }

            return ConfiguredModel.builder()
                    .modelFile(selectedModel)
                    .rotationY(((int) facing.toYRot() + 180) % 360)
                    .build();
        });
    }

    private BlockModelBuilder stoolModel(String name, ResourceLocation legTexture, ResourceLocation seatTexture) {
        BlockModelBuilder builder = models().getBuilder(name)
                .texture("5", seatTexture)
                .texture("7", legTexture)
                .texture("particle", seatTexture);
        addStoolCoreElements(builder, false, false, "#5", "#7");
        return builder;
    }

    private BlockModelBuilder stoolPushedModel(String name, ResourceLocation legTexture, ResourceLocation seatTexture) {
        BlockModelBuilder builder = models().getBuilder(name)
                .texture("5", seatTexture)
                .texture("7", legTexture)
                .texture("particle", seatTexture);
        addStoolCoreElements(builder, false, true, "#5", "#7");
        return builder;
    }

    private BlockModelBuilder stoolRugModel(String name, String woodType, ResourceLocation legTexture, ResourceLocation seatTexture, FurnitureCoverType rugType) {
        boolean bamboo = "bamboo".equals(woodType);
        BlockModelBuilder builder = models().getBuilder(name)
                .renderType("minecraft:cutout")
                .texture(bamboo ? "2" : "6", seatTexture)
                .texture(bamboo ? "3" : "5", legTexture)
                .texture(bamboo ? "4" : "3", new ResourceLocation(rugType.extrudeTexturePath()))
                .texture(bamboo ? "5" : "4", new ResourceLocation(Objects.requireNonNull(rugType.texturePath())))
                .texture("particle", legTexture);
        addStoolCoreElements(builder, true, false, bamboo ? "#2" : "#6", bamboo ? "#3" : "#5");
        if (rugType.isCanvas()) {
            addStoolRugExtrudes(builder, bamboo ? "#4" : "#3", 5, 6);
        }
        return builder;
    }

    private BlockModelBuilder stoolPushedRugModel(String name, String woodType, ResourceLocation legTexture, ResourceLocation seatTexture, FurnitureCoverType rugType) {
        boolean bamboo = "bamboo".equals(woodType);
        BlockModelBuilder builder = models().getBuilder(name)
                .renderType("minecraft:cutout")
                .texture(bamboo ? "2" : "6", seatTexture)
                .texture(bamboo ? "3" : "5", legTexture)
                .texture(bamboo ? "4" : "3", new ResourceLocation(rugType.extrudeTexturePath()))
                .texture(bamboo ? "5" : "4", new ResourceLocation(Objects.requireNonNull(rugType.texturePath())))
                .texture("particle", legTexture);
        addStoolCoreElements(builder, true, true, bamboo ? "#2" : "#6", bamboo ? "#3" : "#5");
        if (rugType.isCanvas()) {
            addStoolRugExtrudes(builder, bamboo ? "#4" : "#3", 5, 0);
        }
        return builder;
    }

    private void addStoolCoreElements(BlockModelBuilder builder, boolean rugged, boolean pushed, String strippedTexture, String logTexture) {
        int seatStart = pushed ? 0 : 6;
        int seatEnd = pushed ? 10 : 16;
        if (rugged) {
            String rugTexture = "#" + (strippedTexture.equals("#2") ? "5" : "4");
            boolean bamboo = strippedTexture.equals("#2");
            builder.element().from(0, 5, seatStart).to(16, 8, seatEnd)
                    .face(Direction.NORTH).uvs(0, 13, 16, 16).texture(rugTexture).end()
                    .face(Direction.EAST).uvs(0, 16, 10, 13).rotation(ModelBuilder.FaceRotation.UPSIDE_DOWN).texture(rugTexture).end()
                    .face(Direction.SOUTH).uvs(0, 16, 16, 13).rotation(ModelBuilder.FaceRotation.UPSIDE_DOWN).texture(rugTexture).end()
                    .face(Direction.WEST).uvs(0, 13, 10, 16).texture(rugTexture).end()
                    .face(Direction.UP).uvs(0, 0, 16, 10).texture(rugTexture).end()
                    .face(Direction.DOWN).uvs(0, 0, 16, 10).texture(rugTexture).end()
                    .end();
            builder.element().from(0, 4, seatStart).to(16, 5, seatEnd)
                    .face(Direction.NORTH).uvs(bamboo ? 4 : 16, bamboo ? 16 : 1, bamboo ? 3 : 0, 0).rotation(bamboo ? ModelBuilder.FaceRotation.CLOCKWISE_90 : ModelBuilder.FaceRotation.UPSIDE_DOWN).texture(strippedTexture).end()
                    .face(Direction.EAST).uvs(4, 10, 3, 0).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(strippedTexture).end()
                    .face(Direction.SOUTH).uvs(4, 16, 3, 0).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(strippedTexture).end()
                    .face(Direction.WEST).uvs(3, bamboo ? 6 : 0, 4, bamboo ? 16 : 10).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(strippedTexture).end()
                    .face(Direction.UP).uvs(0, 0, 16, 10).texture(strippedTexture).end()
                    .face(Direction.DOWN).uvs(0, 0, 16, 10).texture(strippedTexture).end()
                    .end();
        } else {
            builder.element().from(0, 4, seatStart).to(16, 8, seatEnd)
                    .face(Direction.NORTH).uvs(0, 0, 4, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(strippedTexture).end()
                    .face(Direction.EAST).uvs(0, 6, 4, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(strippedTexture).end()
                    .face(Direction.SOUTH).uvs(0, 0, 4, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(strippedTexture).end()
                    .face(Direction.WEST).uvs(0, 6, 4, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(strippedTexture).end()
                    .face(Direction.UP).uvs(0, 0, 16, 10).texture(strippedTexture).end()
                    .face(Direction.DOWN).uvs(0, 6, 16, 16).texture(strippedTexture).end()
                    .end();
        }

        builder.element().from(0, 3, seatStart).to(16, 4, seatEnd)
                .face(Direction.NORTH).uvs(0, 7, 16, 8).texture(logTexture).end()
                .face(Direction.EAST).uvs(13, 3, 3, 4).texture(logTexture).end()
                .face(Direction.SOUTH).uvs(0, 3, 16, 4).rotation(ModelBuilder.FaceRotation.UPSIDE_DOWN).texture(logTexture).end()
                .face(Direction.WEST).uvs(3, 3, 13, 4).texture(logTexture).end()
                .face(Direction.UP).uvs(0, 0, 16, 10).texture(logTexture).end()
                .face(Direction.DOWN).uvs(3, 0, 13, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(logTexture).end()
                .end();

        addStoolLeg(builder, 0, 1, seatEnd - 2, 2, 3, seatEnd, strippedTexture, logTexture);
        addStoolLeg(builder, 0, 1, seatStart, 2, 3, seatStart + 2, strippedTexture, logTexture);
        addStoolLeg(builder, 14, 1, seatStart, 16, 3, seatStart + 2, strippedTexture, logTexture);
        addStoolLeg(builder, 14, 1, seatEnd - 2, 16, 3, seatEnd, strippedTexture, logTexture);
    }

    private void addStoolLeg(BlockModelBuilder builder, int fromX, int fromY, int fromZ, int toX, int toY, int toZ,
                             String strippedTexture, String logTexture) {
        builder.element().from(fromX, fromY, fromZ).to(toX, toY, toZ)
                .face(Direction.NORTH).uvs(0, 0, 2, 2).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(strippedTexture).end()
                .face(Direction.EAST).uvs(0, 0, 2, 2).texture(strippedTexture).end()
                .face(Direction.SOUTH).uvs(2, 0, 0, 2).texture(strippedTexture).end()
                .face(Direction.WEST).uvs(0, 0, 2, 2).texture(strippedTexture).end()
                .face(Direction.UP).uvs(0, 0, 2, 2).texture(strippedTexture).end()
                .face(Direction.DOWN).uvs(0, 0, 2, 2).texture(strippedTexture).end()
                .end();

        builder.element().from(fromX, fromY - 1, fromZ).to(toX, fromY, toZ)
                .face(Direction.NORTH).uvs(0, 1, 2, 2).texture(logTexture).end()
                .face(Direction.EAST).uvs(0, 1, 2, 2).texture(logTexture).end()
                .face(Direction.SOUTH).uvs(0, 1, 2, 2).texture(logTexture).end()
                .face(Direction.WEST).uvs(0, 1, 2, 2).texture(logTexture).end()
                .face(Direction.UP).uvs(0, 0, 2, 2).texture(logTexture).end()
                .face(Direction.DOWN).uvs(6, 9, 8, 11).texture(logTexture).end()
                .end();
    }

    private void registerTables() {
        List<TableDefinition> tables = List.of(
                new TableDefinition(FABlocks.OAK_TABLE, "oak", new ResourceLocation("minecraft", "block/stripped_oak_log"), new ResourceLocation("minecraft", "block/stripped_oak_log_top")),
                new TableDefinition(FABlocks.SPRUCE_TABLE, "spruce", new ResourceLocation("minecraft", "block/stripped_spruce_log"), new ResourceLocation("minecraft", "block/stripped_spruce_log_top")),
                new TableDefinition(FABlocks.BIRCH_TABLE, "birch", new ResourceLocation("minecraft", "block/stripped_birch_log"), new ResourceLocation("minecraft", "block/stripped_birch_log_top")),
                new TableDefinition(FABlocks.JUNGLE_TABLE, "jungle", new ResourceLocation("minecraft", "block/stripped_jungle_log"), new ResourceLocation("minecraft", "block/stripped_jungle_log_top")),
                new TableDefinition(FABlocks.ACACIA_TABLE, "acacia", new ResourceLocation("minecraft", "block/stripped_acacia_log"), new ResourceLocation("minecraft", "block/stripped_acacia_log_top")),
                new TableDefinition(FABlocks.DARK_OAK_TABLE, "dark_oak", new ResourceLocation("minecraft", "block/stripped_dark_oak_log"), new ResourceLocation("minecraft", "block/stripped_dark_oak_log_top")),
                new TableDefinition(FABlocks.MANGROVE_TABLE, "mangrove", new ResourceLocation("minecraft", "block/stripped_mangrove_log"), new ResourceLocation("minecraft", "block/stripped_mangrove_log_top")),
                new TableDefinition(FABlocks.CHERRY_TABLE, "cherry", new ResourceLocation("minecraft", "block/stripped_cherry_log"), new ResourceLocation("minecraft", "block/stripped_cherry_log_top")),
                new TableDefinition(FABlocks.BAMBOO_TABLE, "bamboo", new ResourceLocation("minecraft", "block/stripped_bamboo_block"), new ResourceLocation("minecraft", "block/bamboo_block_top")),
                new TableDefinition(FABlocks.CRIMSON_TABLE, "crimson", new ResourceLocation("minecraft", "block/stripped_crimson_stem"), new ResourceLocation("minecraft", "block/stripped_crimson_stem_top")),
                new TableDefinition(FABlocks.WARPED_TABLE, "warped", new ResourceLocation("minecraft", "block/stripped_warped_stem"), new ResourceLocation("minecraft", "block/stripped_warped_stem_top")),
                new TableDefinition(FABlocks.ALABASTER_TABLE, "alabaster", modLoc("block/alabaster_table"), modLoc("block/alabaster_table_end")),
                new TableDefinition(FAxForagersBlocks.LILAC_TABLE, "lilac", fallbackTexture(new ResourceLocation("farmersassortment", "block/stripped_lilac_log_big"), new ResourceLocation("minecraft", "block/stripped_oak_log")),
                fallbackTexture(new ResourceLocation("farmersassortment", "block/stripped_lilac_log_big_top"), new ResourceLocation("minecraft", "block/stripped_oak_log_top")))

        );
        tables.forEach(this::registerTable);
    }

    private void registerTable(TableDefinition table) {
        String name = Objects.requireNonNull(table.block().getId()).getPath();
        Map<String, ModelFile> modelsByState = new HashMap<>();

        for (FurnitureCoverType cover : FurnitureCoverType.values()) {
            if (cover.hasRug()) {
                tableModel(name + "_" + cover.getSerializedName(), table.woodType(), table.legTexture(),
                        table.topTexture(), cover, false, false, false, false);
            }
        }

        if ("oak".equals(table.woodType())) {
            tableModel(name, table.woodType(), table.legTexture(), table.topTexture(),
                    FurnitureCoverType.NONE, false, false, false, false);
            registerOakTableParts(table, name);
            return;
        }

        getVariantBuilder(table.block().get()).forAllStates(state -> {
            TableCoverShape coverShape = state.getValue(TableBlock.COVER_SHAPE);
            boolean north = state.getValue(TableBlock.NORTH);
            boolean east = state.getValue(TableBlock.EAST);
            boolean south = state.getValue(TableBlock.SOUTH);
            boolean west = state.getValue(TableBlock.WEST);
            boolean upsideDown = state.getValue(TableBlock.UPSIDE_DOWN);

            boolean modelNorth = upsideDown ? south : north;
            boolean modelSouth = upsideDown ? north : south;

            String key = tableCoverPrefix(coverShape) + connectionKey(modelNorth, east, modelSouth, west);
            boolean noConnections = !modelNorth && !east && !modelSouth && !west;
            String modelName = noConnections && coverShape == TableCoverShape.BARE ? name : name + "_" + key;
            ModelFile selectedModel = modelsByState.computeIfAbsent(key, unused ->
                    coverShape == TableCoverShape.BARE
                            ? tableModel(modelName, table.woodType(), table.legTexture(), table.topTexture(),
                                    FurnitureCoverType.NONE, modelNorth, east, modelSouth, west)
                            : coveredTableModel(modelName, table.woodType(), table.legTexture(), table.topTexture(),
                                    modLoc(TableCoverShape.COVER_TEXTURE),
                                    modLoc(TableCoverShape.EDGE_TEXTURE), coverShape == TableCoverShape.CANVAS,
                                    modelNorth, east, modelSouth, west));

            return ConfiguredModel.builder()
                    .modelFile(selectedModel)
                    .rotationX(upsideDown ? 180 : 0)
                    .build();
        });
    }

    private void registerOakTableParts(TableDefinition table, String name) {
        MultiPartBlockStateBuilder multipart = getMultipartBuilder(table.block().get());
        for (TableCoverShape shape : TableCoverShape.values()) {
            ResourceLocation template = modLoc("block/template/" + switch (shape) {
                case BARE -> "table";
                case CANVAS -> "covered_table";
                case CARPET -> "covered_table_non_canvas";
            });

            for (JsonElement entry : readTableElements(template)) {
                JsonObject element = entry.getAsJsonObject();
                JsonArray from = element.getAsJsonArray("from");
                JsonArray to = element.getAsJsonArray("to");
                float x = from.get(0).getAsFloat();
                float y = from.get(1).getAsFloat();
                float z = from.get(2).getAsFloat();
                String partName = name + "_" + tableCoverPrefix(shape);
                Direction[] openSides;

                if (y == 0 && to.get(1).getAsFloat() == 12) {
                    Direction end = z < 8 ? Direction.NORTH : Direction.SOUTH;
                    Direction side = x < 8 ? Direction.WEST : Direction.EAST;
                    partName += "leg_" + end.getName() + "_" + side.getName();
                    openSides = new Direction[]{end, side};
                } else if (y == 10) {
                    Direction side = x == to.get(0).getAsFloat()
                            ? (x == 0 ? Direction.WEST : Direction.EAST)
                            : (z == 0 ? Direction.NORTH : Direction.SOUTH);
                    partName += "edge_" + side.getName();
                    openSides = new Direction[]{side};
                } else {
                    partName += "top";
                    openSides = new Direction[0];
                }

                BlockModelBuilder piece = models().withExistingParent(partName, template)
                        .texture("leg", table.legTexture())
                        .texture("top", table.topTexture())
                        .texture("particle", table.legTexture());
                if (shape != TableCoverShape.BARE) {
                    piece.renderType("minecraft:cutout")
                            .texture("cover", modLoc(TableCoverShape.COVER_TEXTURE))
                            .texture("cover_edge", modLoc(TableCoverShape.EDGE_TEXTURE));
                }
                copyTableElement(piece, element);
                addTablePart(multipart, piece, shape, false, openSides);
                addTablePart(multipart, piece, shape, true, openSides);
            }
        }
    }

    private void addTablePart(MultiPartBlockStateBuilder multipart, ModelFile piece,
                              TableCoverShape shape, boolean flipped, Direction[] openSides) {
        var part = multipart.part().modelFile(piece).rotationX(flipped ? 180 : 0).addModel()
                .condition(TableBlock.COVER_SHAPE, shape)
                .condition(TableBlock.UPSIDE_DOWN, flipped);
        for (Direction side : openSides) {
            part.condition(tableConnection(side, flipped), false);
        }
        part.end();
    }

    private BooleanProperty tableConnection(Direction side, boolean flipped) {
        return switch (side) {
            case NORTH -> flipped ? TableBlock.SOUTH : TableBlock.NORTH;
            case SOUTH -> flipped ? TableBlock.NORTH : TableBlock.SOUTH;
            case EAST -> TableBlock.EAST;
            case WEST -> TableBlock.WEST;
            default -> throw new IllegalArgumentException("Expected a horizontal side: " + side);
        };
    }

    private String tableCoverPrefix(TableCoverShape shape) {
        return shape == TableCoverShape.BARE ? "" : shape.getSerializedName() + "_";
    }

    private String connectionKey(boolean north, boolean east, boolean south, boolean west) {
        String sides = (north ? "n" : "")
                + (east ? "e" : "")
                + (south ? "s" : "")
                + (west ? "w" : "");
        return sides.isEmpty() ? "single" : sides;
    }

    private BlockModelBuilder tableModel(String name, String woodType, ResourceLocation legTexture,
                                         ResourceLocation topTexture, FurnitureCoverType rugType,
                                         boolean north, boolean east, boolean south, boolean west) {
        if (rugType.hasRug()) {
            return coveredTableModel(name, woodType, legTexture, topTexture,
                    new ResourceLocation(Objects.requireNonNull(rugType.texturePath())),
                    new ResourceLocation(rugType.extrudeTexturePath()), rugType.isCanvas(), north, east, south, west);
        }
        return tableModelBuilder(name, woodType, false, false, north, east, south, west)
                .texture("leg", legTexture)
                .texture("top", topTexture)
                .texture("particle", legTexture);
    }

    private BlockModelBuilder coveredTableModel(String name, String woodType, ResourceLocation legTexture,
                                                ResourceLocation topTexture, ResourceLocation coverTexture,
                                                boolean north, boolean east, boolean south, boolean west) {
        return coveredTableModel(name, woodType, legTexture, topTexture, coverTexture, coverTexture, false,
                north, east, south, west);
    }

    private BlockModelBuilder coveredTableModel(String name, String woodType, ResourceLocation legTexture,
                                                ResourceLocation topTexture, ResourceLocation coverTexture,
                                                ResourceLocation coverEdgeTexture, boolean canvas,
                                                boolean north, boolean east, boolean south, boolean west) {
        return tableModelBuilder(name, woodType, true, canvas, north, east, south, west)
                .renderType("minecraft:cutout")
                .texture("leg", legTexture)
                .texture("top", topTexture)
                .texture("cover", coverTexture)
                .texture("cover_edge", coverEdgeTexture)
                .texture("particle", legTexture);
    }

    private BlockModelBuilder tableModelBuilder(String name, String woodType, boolean covered, boolean canvas,
                                                boolean north, boolean east, boolean south, boolean west) {
        BlockModelBuilder builder = models().withExistingParent(name,
                modLoc("block/template/" + (covered ? canvas ? "covered_table" : "covered_table_non_canvas" : "table")));
        if (covered && !canvas) {
            if (north || east || south || west) {
                addNonCanvasTableElements(builder, north, east, south, west);
            }
            return builder;
        }
        boolean bamboo = "bamboo".equals(woodType);
        boolean alabaster = "alabaster".equals(woodType);
        if (alabaster) {
            builder.renderType("minecraft:cutout").texture("2", "#leg");
            if (covered) {
                builder.texture("5", "#cover")
                        .texture("6", "#cover_edge")
                        .texture("7", modLoc("block/alabaster_cooking_pot_tray_top"));
                addAlabasterCanvasCoveredTableElements(builder, north, east, south, west);
            } else {
                builder.texture("4", "#top")
                        .texture("6", modLoc("block/alabaster_cooking_pot_tray_top"));
                addAlabasterBaseTableElements(builder, north, east, south, west);
            }
            addBambooTableTransforms(builder);
        } else if (bamboo) {
            builder.texture("6", "#leg").texture("7", "#top");
            if (covered) {
                builder.texture("8", "#cover").texture("9", "#cover_edge");
                addBambooCanvasCoveredTableElements(builder, north, east, south, west);
                addBambooCanvasTableTransforms(builder);
            } else {
                addBambooBaseTableElements(builder, north, east, south, west);
                addBambooTableTransforms(builder);
            }
        } else if (north || east || south || west) {
            builder.texture("0", "#leg").texture("1", "#top");
            if (covered) {
                builder.texture("4", "#cover").texture("5", "#cover_edge");
                addCoveredTableElements(builder, false, north, east, south, west);
            } else {
                addBaseTableElements(builder, false, north, east, south, west);
            }
        }
        return builder;
    }

    private void addNonCanvasTableElements(BlockModelBuilder builder,
                                           boolean north, boolean east, boolean south, boolean west) {
        if (nonCanvasTableElements == null) {
            nonCanvasTableElements = readTableElements(modLoc("block/template/covered_table_non_canvas"));
        }
        for (JsonElement entry : nonCanvasTableElements) {
            JsonObject source = entry.getAsJsonObject();
            JsonArray from = source.getAsJsonArray("from");
            JsonArray to = source.getAsJsonArray("to");
            float fx = from.get(0).getAsFloat();
            float fy = from.get(1).getAsFloat();
            float fz = from.get(2).getAsFloat();
            float tx = to.get(0).getAsFloat();
            float ty = to.get(1).getAsFloat();
            float tz = to.get(2).getAsFloat();
            if (fy == 0 && ty == 12 && ((fx < 8 ? west : east) || (fz < 8 ? north : south))) {
                continue;
            }
            if (fz == tz && (fz == 0 && north || fz == 16 && south)
                    || fx == tx && (fx == 0 && west || fx == 16 && east)) {
                continue;
            }
            copyTableElement(builder, source);
        }
    }

    private JsonArray readTableElements(ResourceLocation template) {
        try (var stream = fileHelper.getResource(template, PackType.CLIENT_RESOURCES, ".json", "models").open();
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("elements");
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read table model " + template, exception);
        }
    }

    private void copyTableElement(BlockModelBuilder builder, JsonObject source) {
        JsonArray from = source.getAsJsonArray("from");
        JsonArray to = source.getAsJsonArray("to");
        float fx = from.get(0).getAsFloat();
        float fy = from.get(1).getAsFloat();
        float fz = from.get(2).getAsFloat();
        float tx = to.get(0).getAsFloat();
        float ty = to.get(1).getAsFloat();
        float tz = to.get(2).getAsFloat();
        var element = builder.element().from(fx, fy, fz).to(tx, ty, tz);
        if (source.has("shade")) {
            element.shade(source.get("shade").getAsBoolean());
        }
        if (source.has("rotation")) {
            JsonObject rotation = source.getAsJsonObject("rotation");
            JsonArray origin = rotation.getAsJsonArray("origin");
            element.rotation().origin(origin.get(0).getAsFloat(), origin.get(1).getAsFloat(), origin.get(2).getAsFloat())
                    .axis(Direction.Axis.valueOf(rotation.get("axis").getAsString().toUpperCase(Locale.ROOT)))
                    .angle(rotation.get("angle").getAsFloat())
                    .rescale(rotation.has("rescale") && rotation.get("rescale").getAsBoolean()).end();
        }
        for (var faceEntry : source.getAsJsonObject("faces").entrySet()) {
            JsonObject faceSource = faceEntry.getValue().getAsJsonObject();
            var face = element.face(Objects.requireNonNull(Direction.byName(faceEntry.getKey())))
                    .texture(faceSource.get("texture").getAsString());
            if (faceSource.has("uv")) {
                JsonArray uv = faceSource.getAsJsonArray("uv");
                face.uvs(uv.get(0).getAsFloat(), uv.get(1).getAsFloat(), uv.get(2).getAsFloat(), uv.get(3).getAsFloat());
            }
            if (faceSource.has("rotation")) {
                face.rotation(ModelBuilder.FaceRotation.values()[faceSource.get("rotation").getAsInt() / 90]);
            }
            if (faceSource.has("tintindex")) {
                face.tintindex(faceSource.get("tintindex").getAsInt());
            }
            if (faceSource.has("cullface")) {
                face.cullface(Direction.byName(faceSource.get("cullface").getAsString()));
            }
            face.end();
        }
        element.end();
    }

    private void addAlabasterBaseTableElements(BlockModelBuilder b, boolean north, boolean east, boolean south, boolean west) {
        if (!north && !east) alabasterNorthEastTableLeg(b);
        if (!south && !east) alabasterSouthEastTableLeg(b);
        if (!south && !west) alabasterSouthWestTableLeg(b);
        if (!north && !west) alabasterNorthWestTableLeg(b);

        b.element().from(0, 12, 0).to(16, 16, 16)
                .rotation().angle(0).axis(Direction.Axis.Y).origin(0, 12, 0).end()
                .face(Direction.NORTH).uvs(0, 11, 16, 15).rotation(ModelBuilder.FaceRotation.UPSIDE_DOWN).texture("#4").end()
                .face(Direction.EAST).uvs(4, 0, 0, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture("#2").end()
                .face(Direction.SOUTH).uvs(0, 11, 16, 15).rotation(ModelBuilder.FaceRotation.UPSIDE_DOWN).texture("#4").end()
                .face(Direction.WEST).uvs(15, 0, 11, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture("#2").end()
                .face(Direction.UP).uvs(0, 0, 16, 16).rotation(ModelBuilder.FaceRotation.UPSIDE_DOWN).texture("#6").end()
                .face(Direction.DOWN).uvs(0, 0, 16, 16).rotation(ModelBuilder.FaceRotation.UPSIDE_DOWN).texture("#6").end()
                .end();
    }

    private void alabasterNorthEastTableLeg(BlockModelBuilder b) {
        b.element().from(13, 0, 1).to(15, 12, 3)
                .rotation().angle(0).axis(Direction.Axis.Y).origin(13, 0, 1).end()
                .face(Direction.NORTH).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.EAST).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.SOUTH).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.WEST).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.UP).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.DOWN).uvs(6, 7, 8, 9).texture("#6").end()
                .end();
    }

    private void alabasterSouthEastTableLeg(BlockModelBuilder b) {
        b.element().from(13, 0, 13).to(15, 12, 15)
                .rotation().angle(0).axis(Direction.Axis.Y).origin(13, 0, 13).end()
                .face(Direction.NORTH).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.EAST).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.SOUTH).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.WEST).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.UP).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.DOWN).uvs(8, 8, 6, 10).texture("#6").end()
                .end();
    }

    private void alabasterSouthWestTableLeg(BlockModelBuilder b) {
        b.element().from(1, 0, 13).to(3, 12, 15)
                .rotation().angle(0).axis(Direction.Axis.Y).origin(1, 0, 13).end()
                .face(Direction.NORTH).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.EAST).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.SOUTH).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.WEST).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.UP).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.DOWN).uvs(4, 0, 2, 2).texture("#2").end()
                .end();
    }

    private void alabasterNorthWestTableLeg(BlockModelBuilder b) {
        b.element().from(1, 0, 1).to(3, 12, 3)
                .rotation().angle(0).axis(Direction.Axis.Y).origin(1, 0, 1).end()
                .face(Direction.NORTH).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.EAST).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.SOUTH).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.WEST).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.UP).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.DOWN).uvs(8, 7, 6, 9).texture("#6").end()
                .end();
    }
    private void addAlabasterCanvasCoveredTableElements(BlockModelBuilder b, boolean north, boolean east, boolean south, boolean west) {
        if (!north && !east) alabasterNorthEastCanvasTableLeg(b);
        if (!south && !east) alabasterSouthEastCanvasTableLeg(b);
        if (!south && !west) alabasterSouthWestCanvasTableLeg(b);
        if (!north && !west) alabasterNorthWestCanvasTableLeg(b);

        addTableRugExtrudes(b, north, east, south, west, "#6");

        b.element().from(0, 12, 0).to(16, 16, 16)
                .rotation().angle(0).axis(Direction.Axis.Y).origin(0, 12, 0).end()
                .face(Direction.NORTH).uvs(0, 4, 16, 0).rotation(ModelBuilder.FaceRotation.UPSIDE_DOWN).texture("#5").end()
                .face(Direction.EAST).uvs(0, 0, 16, 4).rotation(ModelBuilder.FaceRotation.UPSIDE_DOWN).texture("#5").end()
                .face(Direction.SOUTH).uvs(0, 0, 16, 4).rotation(ModelBuilder.FaceRotation.UPSIDE_DOWN).texture("#5").end()
                .face(Direction.WEST).uvs(0, 0, 16, 4).rotation(ModelBuilder.FaceRotation.UPSIDE_DOWN).texture("#5").end()
                .face(Direction.UP).uvs(0, 0, 16, 16).rotation(ModelBuilder.FaceRotation.UPSIDE_DOWN).texture("#5").end()
                .face(Direction.DOWN).uvs(0, 0, 16, 16).rotation(ModelBuilder.FaceRotation.UPSIDE_DOWN).texture("#7").end()
                .end();
    }

    private void alabasterNorthEastCanvasTableLeg(BlockModelBuilder b) {
        b.element().from(13, 0, 1).to(15, 12, 3)
                .rotation().angle(0).axis(Direction.Axis.Y).origin(13, 0, 1).end()
                .face(Direction.NORTH).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.EAST).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.SOUTH).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.WEST).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.UP).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.DOWN).uvs(2, 0, 4, 2).texture("#2").end()
                .end();
    }

    private void alabasterSouthEastCanvasTableLeg(BlockModelBuilder b) {
        b.element().from(13, 0, 13).to(15, 12, 15)
                .rotation().angle(0).axis(Direction.Axis.Y).origin(13, 0, 13).end()
                .face(Direction.NORTH).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.EAST).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.SOUTH).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.WEST).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.UP).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.DOWN).uvs(4, 0, 2, 2).texture("#2").end()
                .end();
    }

    private void alabasterSouthWestCanvasTableLeg(BlockModelBuilder b) {
        b.element().from(1, 0, 13).to(3, 12, 15)
                .rotation().angle(0).axis(Direction.Axis.Y).origin(1, 0, 13).end()
                .face(Direction.NORTH).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.EAST).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.SOUTH).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.WEST).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.UP).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.DOWN).uvs(4, 0, 2, 2).texture("#2").end()
                .end();
    }

    private void alabasterNorthWestCanvasTableLeg(BlockModelBuilder b) {
        b.element().from(1, 0, 1).to(3, 12, 3)
                .rotation().angle(0).axis(Direction.Axis.Y).origin(1, 0, 1).end()
                .face(Direction.NORTH).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.EAST).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.SOUTH).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.WEST).uvs(4, 0, 2, 12).texture("#2").end()
                .face(Direction.UP).uvs(2, 0, 4, 12).texture("#2").end()
                .face(Direction.DOWN).uvs(4, 0, 2, 2).texture("#2").end()
                .end();
    }


    private void addBambooBaseTableElements(BlockModelBuilder b, boolean north, boolean east, boolean south, boolean west) {
        if (!north && !west) bambooTableLeg(b, 1, 0, 1, 3, 12, 3, 1, 0, 1, "#6", "#7");
        if (!north && !east) bambooTableLeg(b, 13, 0, 1, 15, 12, 3, 13, 2, 1, "#6", "#7");
        if (!south && !west) bambooTableLeg(b, 1, 0, 13, 3, 12, 15, 1, 2, 13, "#6", "#7");
        if (!south && !east) bambooTableLeg(b, 13, 0, 13, 15, 12, 15, 13, 2, 13, "#6", "#7");

        b.element().from(0, 12, 0).to(16, 16, 16)
                .rotation().angle(0).axis(Direction.Axis.Y).origin(0, 12, 0).end()
                .face(Direction.NORTH).uvs(16, 8, 0, 12).texture("#7").end()
                .face(Direction.EAST).uvs(4, 0, 8, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture("#6").end()
                .face(Direction.SOUTH).uvs(0, 8, 16, 12).texture("#7").end()
                .face(Direction.WEST).uvs(0, 0, 4, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture("#6").end()
                .face(Direction.UP).uvs(0, 0, 16, 16).texture("#6").end()
                .face(Direction.DOWN).uvs(0, 0, 16, 16).texture("#6").end()
                .end();
    }

    private void addBambooCanvasCoveredTableElements(BlockModelBuilder b, boolean north, boolean east, boolean south, boolean west) {
        if (!north && !west) bambooTableLeg(b, 1, 0, 1, 3, 12, 3, 1, 0, 1, "#6", "#7");
        if (!north && !east) bambooTableLeg(b, 13, 0, 1, 15, 12, 3, 13, 2, 1, "#6", "#7");
        if (!south && !west) bambooTableLeg(b, 1, 0, 13, 3, 12, 15, 1, 2, 13, "#6", "#7");

      addTableRugExtrudes(b, north, east, south, west, "#9");

        if (!south && !east) bambooTableLeg(b, 13, 0, 13, 15, 12, 15, 13, 2, 13, "#6", "#7");

        b.element().from(0, 12, 0).to(16, 16, 16)
                .rotation().angle(0).axis(Direction.Axis.Y).origin(0, 12, 0).end()
                .face(Direction.NORTH).uvs(16, 8, 0, 12).texture("#8").end()
                .face(Direction.EAST).uvs(4, 0, 8, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture("#8").end()
                .face(Direction.SOUTH).uvs(0, 8, 16, 12).texture("#8").end()
                .face(Direction.WEST).uvs(0, 0, 4, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture("#8").end()
                .face(Direction.UP).uvs(0, 0, 16, 16).texture("#8").end()
                .face(Direction.DOWN).uvs(0, 0, 16, 16).texture("#6").end()
                .end();
    }

    private void bambooTableLeg(BlockModelBuilder b, int fx, int fy, int fz, int tx, int ty, int tz,
                                int ox, int oy, int oz, String leg, String bottomTop) {
        b.element().from(fx, fy, fz).to(tx, ty, tz)
                .rotation().angle(0).axis(Direction.Axis.Y).origin(ox, oy, oz).end()
                .face(Direction.NORTH).uvs(3, 1, 5, 13).texture(leg).end()
                .face(Direction.EAST).uvs(4, 1, 6, 13).texture(leg).end()
                .face(Direction.SOUTH).uvs(3, 1, 5, 13).texture(leg).end()
                .face(Direction.WEST).uvs(4, 1, 6, 13).texture(leg).end()
                .face(Direction.UP).uvs(3, 1, 5, 11).texture(leg).end()
                .face(Direction.DOWN).uvs(5, 1, 7, 3).texture(bottomTop).end()
                .end();
    }

    private void addBambooTableTransforms(BlockModelBuilder builder) {
        builder.transforms()
                .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
                .rotation(75, 45, 0)
                .translation(0, 2.5F, 0)
                .scale(0.375F, 0.375F, 0.375F)
                .end()
                .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND)
                .rotation(75, 45, 0)
                .translation(0, 2.5F, 0)
                .scale(0.375F, 0.375F, 0.375F)
                .end()
                .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)
                .rotation(0, 45, 0)
                .scale(0.4F, 0.4F, 0.4F)
                .end()
                .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND)
                .rotation(0, -135, 0)
                .scale(0.4F, 0.4F, 0.4F)
                .end()
                .transform(ItemDisplayContext.GROUND)
                .translation(0, 3, 0)
                .scale(0.25F, 0.25F, 0.25F)
                .end()
                .transform(ItemDisplayContext.GUI)
                .rotation(30, -135, 0)
                .scale(0.625F, 0.625F, 0.625F)
                .end()
                .transform(ItemDisplayContext.FIXED)
                .scale(0.5F, 0.5F, 0.5F)
                .end()
                .end();
    }

    private void addBambooCanvasTableTransforms(BlockModelBuilder builder) {
        builder.transforms()
                .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
                .rotation(75, 45, 0)
                .translation(0, 2.5F, 0)
                .scale(0.375F, 0.375F, 0.375F)
                .end()
                .end();
    }

     private void addBaseTableElements(BlockModelBuilder b, boolean bamboo, boolean north, boolean east, boolean south, boolean west) {
        if (!north && !west) tableLeg(b,1,0,1,3,12,3,"#0");
        if (!south && !west) tableLeg(b,1,0,13,3,12,15,"#0");
        if (!north && !east) tableLeg(b,13,0,1,15,12,3,"#0");
        if (!south && !east) tableLeg(b,13,0,13,15,12,15,"#0");
        b.element().from(0,12,0).to(16,16,16)
                .rotation().angle(0).axis(Direction.Axis.Y).origin(0,12,0).end()
                .face(Direction.NORTH).uvs(0,6,16,10).texture("#1").end()
                .face(Direction.EAST).uvs(0,6,16,10).texture("#1").end()
                .face(Direction.SOUTH).uvs(0,6,16,10).texture("#1").end()
                .face(Direction.WEST).uvs(0,6,16,10).texture("#1").end()
                .face(Direction.UP).uvs(0,0,16,16).texture("#0").end()
                .face(Direction.DOWN).uvs(0,0,16,16).texture("#0").end()
                .end();
    }

    private void addCoveredTableElements(BlockModelBuilder b, boolean bamboo, boolean north, boolean east, boolean south, boolean west) {
        b.element().from(0,12,0).to(16,16,16)
                .rotation().angle(0).axis(Direction.Axis.Y).origin(0,12,0).end()
                .face(Direction.NORTH).uvs(0,6,16,10).texture("#4").end()
                .face(Direction.EAST).uvs(0,6,16,10).texture("#4").end()
                .face(Direction.SOUTH).uvs(0,6,16,10).texture("#4").end()
                .face(Direction.WEST).uvs(0,6,16,10).texture("#4").end()
                .face(Direction.UP).uvs(0,0,16,16).texture("#4").end()
                .face(Direction.DOWN).uvs(0,0,16,16).texture("#0").end()
                .end();
        if (!north && !west) tableLegWithTop(b,1,0,1,3,12,3,"#0","#1");
        if (!south && !west) tableLegWithTop(b,1,0,13,3,12,15,"#0","#1");
        if (!south && !east) tableLegWithTop(b,13,0,13,15,12,15,"#0","#1");
        if (!north && !east) tableLegWithTop(b,13,0,1,15,12,3,"#0","#1");
        addTableRugExtrudes(b, north, east, south, west, "#5");
    }

    private void tableLeg(BlockModelBuilder b, int fx,int fy,int fz,int tx,int ty,int tz, String t) {
        b.element().from(fx,fy,fz).to(tx,ty,tz)
                .face(Direction.NORTH).uvs((fx == 13 || fz == 1) ? 0 : 2,0,(fx == 13 || fz == 1) ? 2 : 0,12).texture(t).end()
                .face(Direction.EAST).uvs((fx == 13) ? 0 : 2,0,(fx == 13) ? 2 : 0,12).texture(t).end()
                .face(Direction.SOUTH).uvs((fx == 13 || fz == 13) ? 2 : 0,0,(fx == 13 || fz == 13) ? 0 : 2,10).texture(t).end()
                .face(Direction.WEST).uvs((fx == 1 && fz == 1) ? 0 : 2,0,(fx == 1 && fz == 1) ? 2 : 0,12).texture(t).end()
                .face(Direction.UP).uvs(7,7,9,9).texture(t).end()
                .face(Direction.DOWN).uvs(7,7,9,9).texture(t).end()
                .end();
    }

    private void tableLegWithTop(BlockModelBuilder b, int fx,int fy,int fz,int tx,int ty,int tz, String leg, String top) {
        b.element().from(fx,fy,fz).to(tx,ty,tz)
                .face(Direction.NORTH).uvs((fx == 13 || fz == 1) ? 0 : 2,0,(fx == 13 || fz == 1) ? 2 : 0,12).texture(leg).end()
                .face(Direction.EAST).uvs((fx == 13) ? 0 : 2,0,(fx == 13) ? 2 : 0,12).texture(leg).end()
                .face(Direction.SOUTH).uvs((fx == 13 || fz == 13) ? 2 : 0,0,(fx == 13 || fz == 13) ? 0 : 2,10).texture(leg).end()
                .face(Direction.WEST).uvs((fx == 1 && fz == 1) ? 0 : 2,0,(fx == 1 && fz == 1) ? 2 : 0,12).texture(leg).end()
                .face(Direction.UP).uvs(7,7,9,9).texture(top).end()
                .face(Direction.DOWN).uvs(7,7,9,9).texture(top).end()
                .end();
    }
   private void addTableRugExtrudes(BlockModelBuilder b, boolean north, boolean east, boolean south, boolean west, String texture) {
        if (!north) {
            b.element().from(1,10,0).to(14,12,0)
                    .face(Direction.NORTH).uvs(1,8,14,10).texture(texture).end()
                    .face(Direction.EAST).uvs(2,0,15,2).texture(texture).end()
                    .face(Direction.SOUTH).uvs(2,0,15,2).texture(texture).end()
                    .face(Direction.WEST).uvs(2,0,15,2).texture(texture).end()
                    .face(Direction.UP).uvs(2,0,15,2).texture(texture).end()
                    .face(Direction.DOWN).uvs(2,0,15,2).texture(texture).end()
                    .end();
        }

        if (!west) {
            b.element().from(0,10,1).to(0,12,14)
                    .face(Direction.NORTH).uvs(2,0,15,2).texture(texture).end()
                    .face(Direction.EAST).uvs(2,0,15,2).texture(texture).end()
                    .face(Direction.SOUTH).uvs(2,0,15,2).texture(texture).end()
                    .face(Direction.WEST).uvs(2,8,15,10).texture(texture).end()
                    .face(Direction.UP).uvs(2,0,15,2).rotation(ModelBuilder.FaceRotation.COUNTERCLOCKWISE_90).texture(texture).end()
                    .face(Direction.DOWN).uvs(2,0,15,2).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(texture).end()
                    .end();
        }

        if (!east) {
            b.element().from(16,10,2).to(16,12,15)
                    .face(Direction.NORTH).uvs(2,0,15,2).texture(texture).end()
                    .face(Direction.EAST).uvs(2,0,15,2).texture(texture).end()
                    .face(Direction.SOUTH).uvs(2,0,15,2).texture(texture).end()
                    .face(Direction.WEST).uvs(2,0,15,2).texture(texture).end()
                    .face(Direction.UP).uvs(2,0,15,2).rotation(ModelBuilder.FaceRotation.COUNTERCLOCKWISE_90).texture(texture).end()
                    .face(Direction.DOWN).uvs(2,0,15,2).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(texture).end()
                    .end();
        }

        if (!south) {
            b.element().from(1,10,16).to(14,12,16)
                    .face(Direction.NORTH).uvs(1,8,14,10).texture(texture).end()
                    .face(Direction.EAST).uvs(2,0,15,2).texture(texture).end()
                    .face(Direction.SOUTH).uvs(2,0,15,2).texture(texture).end()
                    .face(Direction.WEST).uvs(2,0,15,2).texture(texture).end()
                    .face(Direction.UP).uvs(2,0,15,2).texture(texture).end()
                    .face(Direction.DOWN).uvs(2,0,15,2).texture(texture).end()
                    .end();
        }
    }

    private record TableDefinition(RegistryObject<? extends Block> block, String woodType, ResourceLocation legTexture, ResourceLocation topTexture) {}

    private void addStoolRugExtrudes(BlockModelBuilder builder, String extrudeTexture, int y, int seatStart) {
        int seatEnd = seatStart + 10;

        builder.element().from(0, y, seatStart - 2).to(16, y, seatStart).rotation().angle(-45).axis(Direction.Axis.X).origin(0, y, seatStart).end()
                .face(Direction.NORTH).uvs(0, 2, 16, 2).texture(extrudeTexture).end()
                .face(Direction.EAST).uvs(0, 2, 2, 2).texture(extrudeTexture).end()
                .face(Direction.SOUTH).uvs(0, 2, 16, 2).texture(extrudeTexture).end()
                .face(Direction.WEST).uvs(0, 2, 2, 2).texture(extrudeTexture).end()
                .face(Direction.UP).uvs(0, 2, 16, 0).texture(extrudeTexture).end()
                .face(Direction.DOWN).uvs(0, 0, 16, 2).texture(extrudeTexture).end()
                .end();

        builder.element().from(-2, y, seatStart).to(0, y, seatEnd).rotation().angle(45).axis(Direction.Axis.Z).origin(0, y, 0).end()
                .face(Direction.NORTH).uvs(2, 8, 12, 10).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(extrudeTexture).end()
                .face(Direction.EAST).uvs(2, 8, 12, 10).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(extrudeTexture).end()
                .face(Direction.SOUTH).uvs(2, 8, 12, 10).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(extrudeTexture).end()
                .face(Direction.WEST).uvs(2, 8, 12, 10).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(extrudeTexture).end()
                .face(Direction.UP).uvs(2, 8, 12, 10).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(extrudeTexture).end()
                .face(Direction.DOWN).uvs(12, 8, 2, 10).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(extrudeTexture).end()
                .end();

        builder.element().from(16, y, seatStart).to(18, y, seatEnd).rotation().angle(-45).axis(Direction.Axis.Z).origin(16, y, 0).end()
                .face(Direction.NORTH).uvs(2, 10, 12, 8).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(extrudeTexture).end()
                .face(Direction.EAST).uvs(2, 10, 12, 8).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(extrudeTexture).end()
                .face(Direction.SOUTH).uvs(2, 10, 12, 8).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(extrudeTexture).end()
                .face(Direction.WEST).uvs(2, 10, 12, 8).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(extrudeTexture).end()
                .face(Direction.UP).uvs(12, 10, 2, 8).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(extrudeTexture).end()
                .face(Direction.DOWN).uvs(2, 10, 12, 8).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture(extrudeTexture).end()
                .end();

        builder.element().from(0, y, seatEnd).to(16, y, seatEnd + 2).rotation().angle(45).axis(Direction.Axis.X).origin(0, y, seatEnd).end()
                .face(Direction.NORTH).uvs(0, 0, 16, 2).texture(extrudeTexture).end()
                .face(Direction.EAST).uvs(0, 0, 16, 2).texture(extrudeTexture).end()
                .face(Direction.SOUTH).uvs(0, 0, 16, 2).texture(extrudeTexture).end()
                .face(Direction.WEST).uvs(0, 0, 16, 2).texture(extrudeTexture).end()
                .face(Direction.UP).uvs(0, 8, 16, 10).texture(extrudeTexture).end()
                .face(Direction.DOWN).uvs(0, 2, 16, 0).texture(extrudeTexture).end()
                .end();
    }

    private ResourceLocation inferStoolLegTexture(ResourceLocation planksId) {
        String namespace = planksId.getNamespace();
        String path = planksId.getPath();
        String woodType = path.endsWith("_planks") ? path.substring(0, path.length() - "_planks".length()) : path;

        ResourceLocation log = new ResourceLocation(namespace, "block/" + woodType + "_log");
        ResourceLocation stem = new ResourceLocation(namespace, "block/" + woodType + "_stem");
        ResourceLocation wood = new ResourceLocation(namespace, "block/" + woodType + "_wood");
        ResourceLocation strippedBlock = new ResourceLocation(namespace, "block/" + woodType + "_block");
        ResourceLocation planks = new ResourceLocation(namespace, "block/" + path);

        return fallbackTexture(log, fallbackTexture(stem, fallbackTexture(wood, fallbackTexture(strippedBlock, fallbackTexture(planks, new ResourceLocation("minecraft", "block/oak_log"))))));
    }

    private record StoolDefinition(RegistryObject<StoolBlock> block, String woodType,
                                   ResourceLocation legTexture, ResourceLocation seatTexture) {
    }

    private void horizontalFacingBlock(Block block, ModelFile model) {
        getVariantBuilder(block).forAllStates(state -> buildHorizontalFacingModel(state, model));
    }

    private static ConfiguredModel[] buildHorizontalFacingModel(BlockState state, ModelFile model) {
        Direction direction = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        int rotation = (int) direction.toYRot();
        return ConfiguredModel.builder().modelFile(model).rotationY((rotation + 360) % 360).build();
    }
}
