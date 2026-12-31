package com.agropescajacare.brene;

import com.agropescajacare.brene.registry.BreneBlockEntities;
import com.agropescajacare.brene.registry.BreneBlocks;
import com.agropescajacare.brene.registry.BreneEntities;
import com.agropescajacare.brene.registry.BreneItems;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BreneModule implements ModInitializer {
    public static final String MOD_ID = "brene_module";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        BreneBlocks.register();
        BreneBlockEntities.register();
        BreneEntities.register();
        BreneItems.register();
        LOGGER.info("Brene Module inicializado.");
    }
}
