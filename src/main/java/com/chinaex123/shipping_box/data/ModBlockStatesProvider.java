package com.chinaex123.shipping_box.data;

import com.chinaex123.shipping_box.ShippingBox;
import com.chinaex123.shipping_box.common.init.ModBlocks;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModBlockStatesProvider extends BlockStateProvider {
    public ModBlockStatesProvider(PackOutput output, ExistingFileHelper exFileHelper) {
        super(output, ShippingBox.MOD_ID, exFileHelper);
    }

    @Override
    protected void registerStatesAndModels() {
        simpleBlockWithItem(ModBlocks.SHIPPING_BOX.get(), cubeAll(ModBlocks.SHIPPING_BOX.get()));
        simpleBlockWithItem(ModBlocks.AUTO_SHIPPING_BOX.get(), cubeAll(ModBlocks.AUTO_SHIPPING_BOX.get()));

    }
}
