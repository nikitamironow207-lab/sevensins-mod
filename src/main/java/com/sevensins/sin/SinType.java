package com.sevensins.sin;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.StringIdentifiable;

public enum SinType implements StringIdentifiable {
    PRIDE("pride", Items.IRON_SWORD, 50, 1001),
    WRATH("wrath", Items.MACE, 40, 1002),
    GREED("greed", Items.IRON_PICKAXE, 150, 1003),
    ENVY("envy", Items.IRON_AXE, 60, 1004),
    SLOTH("sloth", Items.IRON_HOE, 40, 1005),
    LUST("lust", Items.BOW, 50, 1006),
    GLUTTONY("gluttony", Items.SNOWBALL, 100, 1007);

    private final String id;
    private final Item disguiseItem;
    private final int awakeningGoal;
    private final int awakenedModelData;

    SinType(String id, Item disguiseItem, int awakeningGoal, int awakenedModelData) {
        this.id = id;
        this.disguiseItem = disguiseItem;
        this.awakeningGoal = awakeningGoal;
        this.awakenedModelData = awakenedModelData;
    }

    @Override
    public String asString() {
        return this.id;
    }

    public Item getDisguiseItem() {
        return disguiseItem;
    }

    public int getAwakeningGoal() {
        return awakeningGoal;
    }

    public int getAwakenedModelData() {
        return awakenedModelData;
    }

    public static SinType fromId(String id) {
        for (SinType type : values()) {
            if (type.id.equalsIgnoreCase(id)) return type;
        }
        return null;
    }

    public static SinType categorizeStack(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.isIn(ItemTags.SWORDS)) return PRIDE;
        if (stack.isOf(Items.MACE)) return WRATH;
        if (stack.isIn(ItemTags.PICKAXES)) return GREED;
        if (stack.isIn(ItemTags.AXES)) return ENVY;
        if (stack.isIn(ItemTags.HOES)) return SLOTH;
        if (stack.isOf(Items.BOW) || stack.isOf(Items.CROSSBOW)) return LUST;
        return null;
    }
}