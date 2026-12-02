package com.chainedminds.test;

import com.chainedminds._Config;
import com.chainedminds.api.store._IPGPayment;
import com.chainedminds.models.payment._IPGTransactionData;
import com.chainedminds.models.payment._TransactionData;
import com.chainedminds.network.netty.NettyServer;
import com.chainedminds.utilities.json.Json;

class TestRunner {

    public static void main(String[] args) {

        _Config.config();
        TestR.config();

        _Config.PORT_MAIN_FILE_TRANSPORT = 1000;

        _Config.ENGINE_NAME = "SharedFeatures";

        //NettyServer.startFileTransport(true);

        _IPGTransactionData transaction = new _IPGTransactionData();

        _IPGPayment.generateZarinPalPaymentLink("ee43f773-f0a9-4638-828d-dfcc6bf861cf", 15000, "https://www.zarinpal.com", transaction);

        System.out.println(Json.getString(transaction));
    }
}