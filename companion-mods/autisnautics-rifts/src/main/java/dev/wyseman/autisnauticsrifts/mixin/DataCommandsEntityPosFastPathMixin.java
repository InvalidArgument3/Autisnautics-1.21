package dev.wyseman.autisnauticsrifts.mixin;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.NbtPathArgument;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.commands.data.DataAccessor;
import net.minecraft.server.commands.data.DataCommands;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fast-paths {@code /data modify ... from entity ... Pos} and {@code /data get entity ... Pos[...]}
 * (as well as Motion and Rotation) without calling {@link Entity#saveWithoutId}.
 *
 * <p>Datapacks such as Spawn Animations run {@code data modify storage ... Pos set from entity @s Pos}
 * on multiple players and mobs every single tick. Vanilla {@link DataCommands} serializes the entire
 * entity — including full inventories, NeoForge attachments, and Accessories Endec slots (~3.5% Server
 * thread) — just to extract 3 doubles. Returning the exact equivalent NBT directly is 100% vanilla-exact
 * and eliminates that serialization overhead.
 */
@Mixin(DataCommands.class)
public abstract class DataCommandsEntityPosFastPathMixin {

    @Inject(
        method = "resolveSourcePath",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void autisnautics$fastResolveEntityPos(
        CommandContext<CommandSourceStack> context,
        DataCommands.DataProvider sourceProvider,
        CallbackInfoReturnable<List<Tag>> cir
    ) {
        try {
            DataAccessor accessor = sourceProvider.access(context);
            if (!(accessor instanceof EntityDataAccessorAccessor entityAccessor)) {
                return;
            }
            NbtPathArgument.NbtPath path = NbtPathArgument.getPath(context, "sourcePath");
            Tag fast = autisnautics$tryFastEntityTag(entityAccessor.autisnautics$getEntity(), path.asString());
            if (fast != null) {
                cir.setReturnValue(List.of(fast));
            }
        } catch (CommandSyntaxException ignored) {
            // Fall through to vanilla to throw the exact vanilla CommandSyntaxException.
        }
    }

    @Inject(
        method = "getSingleTag",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void autisnautics$fastGetSingleEntityPos(
        NbtPathArgument.NbtPath path,
        DataAccessor accessor,
        CallbackInfoReturnable<Tag> cir
    ) {
        if (!(accessor instanceof EntityDataAccessorAccessor entityAccessor)) {
            return;
        }
        Tag fast = autisnautics$tryFastEntityTag(entityAccessor.autisnautics$getEntity(), path.asString());
        if (fast != null) {
            cir.setReturnValue(fast);
        }
    }

    @Unique
    private static Tag autisnautics$tryFastEntityTag(Entity entity, String pathStr) {
        if (entity == null || pathStr == null) {
            return null;
        }
        return switch (pathStr) {
            case "Pos" -> {
                ListTag list = new ListTag();
                list.add(DoubleTag.valueOf(entity.getX()));
                list.add(DoubleTag.valueOf(entity.getY()));
                list.add(DoubleTag.valueOf(entity.getZ()));
                yield list;
            }
            case "Pos[0]" -> DoubleTag.valueOf(entity.getX());
            case "Pos[1]" -> DoubleTag.valueOf(entity.getY());
            case "Pos[2]" -> DoubleTag.valueOf(entity.getZ());
            case "Motion" -> {
                Vec3 vel = entity.getDeltaMovement();
                ListTag list = new ListTag();
                list.add(DoubleTag.valueOf(vel.x));
                list.add(DoubleTag.valueOf(vel.y));
                list.add(DoubleTag.valueOf(vel.z));
                yield list;
            }
            case "Motion[0]" -> DoubleTag.valueOf(entity.getDeltaMovement().x);
            case "Motion[1]" -> DoubleTag.valueOf(entity.getDeltaMovement().y);
            case "Motion[2]" -> DoubleTag.valueOf(entity.getDeltaMovement().z);
            case "Rotation" -> {
                ListTag list = new ListTag();
                list.add(FloatTag.valueOf(entity.getYRot()));
                list.add(FloatTag.valueOf(entity.getXRot()));
                yield list;
            }
            case "Rotation[0]" -> FloatTag.valueOf(entity.getYRot());
            case "Rotation[1]" -> FloatTag.valueOf(entity.getXRot());
            default -> null;
        };
    }
}
