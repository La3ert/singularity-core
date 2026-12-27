package com.la3ert.singularitycore.sideconfig;

import java.util.Locale;

import net.minecraft.core.Direction;

/**
 * Face of a directional machine relative to a viewer looking straight at its front face.
 */
public enum RelativeSide {
    FRONT,
    BACK,
    LEFT,
    RIGHT,
    TOP,
    BOTTOM;

    private static final RelativeSide[] VALUES = values();

    public Direction toWorldDirection(Direction facing) {
        Direction horizontal = normalizeFacing(facing);
        return switch (this) {
            case FRONT -> horizontal;
            case BACK -> horizontal.getOpposite();
            case LEFT -> horizontal.getClockWise();
            case RIGHT -> horizontal.getCounterClockWise();
            case TOP -> Direction.UP;
            case BOTTOM -> Direction.DOWN;
        };
    }

    public static RelativeSide fromWorldDirection(Direction facing, Direction worldSide) {
        if (worldSide == Direction.UP) {
            return TOP;
        }
        if (worldSide == Direction.DOWN) {
            return BOTTOM;
        }
        Direction horizontal = normalizeFacing(facing);
        if (worldSide == horizontal) {
            return FRONT;
        }
        if (worldSide == horizontal.getOpposite()) {
            return BACK;
        }
        if (worldSide == horizontal.getClockWise()) {
            return LEFT;
        }
        return RIGHT;
    }

    public static RelativeSide byId(int id) {
        return VALUES[Math.floorMod(id, VALUES.length)];
    }

    public String getTranslationKey() {
        return "side.singularitycore." + name().toLowerCase(Locale.ROOT);
    }

    public String getShortTranslationKey() {
        return "side.singularitycore.short." + name().toLowerCase(Locale.ROOT);
    }

    private static Direction normalizeFacing(Direction facing) {
        if (facing == null || facing.getAxis().isVertical()) {
            return Direction.NORTH;
        }
        return facing;
    }
}
