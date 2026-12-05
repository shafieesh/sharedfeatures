package com.chainedminds.test;

import com.chainedminds._Config;
import com.chainedminds.api.store._IPGPayment;
import com.chainedminds.utilities.json.Json;

class TestRunner {

    public static void main(String[] args) {

        _Config.config();
        TestR.config();

        _Config.PORT_MAIN_FILE_TRANSPORT = 1000;

        _Config.ENGINE_NAME = "SharedFeatures";

        //NettyServer.startFileTransport(true);

        _IPGPayment.Item payment = new _IPGPayment.Item();
        payment.amount = "15000";
        payment.redirectAddress = "https://www.zarinpal.com";

        com.chainedminds.api.store._IPGPayment.generateZarinPalLink("ee43f773-f0a9-4638-828d-dfcc6bf861cf", payment);

        System.out.println(Json.getString(payment));
    }
}