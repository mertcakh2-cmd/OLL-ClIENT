package com.oll.client.client

import net.fabricmc.api.ClientModInitializer

object OLLCLIENTClient : ClientModInitializer {
    override fun onInitializeClient() {
        SinglePlayerFeatures.initialize()
    }
}
