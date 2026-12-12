package com.chainedminds.api.store;

import com.chainedminds._Codes;
import com.chainedminds._Config;
import com.chainedminds._R;
import com.chainedminds.api._API;
import com.chainedminds.models.payment.ZarinPalData;
import com.chainedminds.utilities.database.QueryCallback;
import com.chainedminds.utilities.json.Json;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public class _IPGPayment {

    private static final String TAG = _IPGPayment.class.getSimpleName();

    public static final String FIELD_ID = "ID";
    public static final String FIELD_ORDER_ID = "OrderID";
    public static final String FIELD_USER_ID = "UserID";
    public static final String FIELD_GATEWAY = "Gateway";
    public static final String FIELD_GATEWAY_TX_ID = "GatewayTxID";
    public static final String FIELD_GATEWAY_DATA = "GatewayData";
    public static final String FIELD_AMOUNT = "Amount";
    public static final String FIELD_STATE = "State";
    public static final String FIELD_CREATION_TIME = "CreationTIme";
    public static final String FIELD_COMPLETION_TIME = "CompletionTime";

    public static final String FIELD_PASARGAD_INVOICE_NUMBER = "InvoiceNumber";
    public static final String FIELD_PASARGAD_INVOICE_DATE = "InvoiceDate";

    /*public Data preparePayment(Data data) {

        data.response = BaseCodes.RESPONSE_NOK;

        if (data.ipgTransaction == null || data.ipgTransaction.sku == null) {

            data.message = Messages.get(Messages.MISSING_DATA, data.client.language);

            return data;
        }

        int userID = data.account.id;
        String appName = data.client.appName;
        String market = data.client.market;
        String sku = data.ipgTransaction.sku;

        BaseProductData originalProduct = BaseResources.getInstance().productManager.getProduct(market, sku);

        if (originalProduct == null) {

            return data;
        }

        int price = (int) originalProduct.price;

        BaseIPGTransactionData payment = BaseClasses.construct(
                BaseClasses.getInstance().ipgTransactionClass);

        payment.orderID = System.currentTimeMillis() + "";
        payment.userID = userID;
        payment.appName = appName;
        payment.market = market;
        payment.sku = sku;
        payment.amount = price;
        payment.redirectAddress = "https://payment.fandoghapps.com/verify/" + payment.orderID + "/";

        if ("CafeGame".equals(appName)) {

            payment.redirectAddress = "https://payment.fandoghapps.com/verify/" + payment.orderID + "/";
        }

        if ("SymoTeb".equals(appName)) {

            payment.redirectAddress = "https://payment.symoteb.ir/verify/" + payment.orderID + "/";
        }

        payment = generatePaymentLink(appName, payment);

        if (payment.gateway != null) {

            boolean wasSuccessful = addTransaction(payment);

            if (wasSuccessful) {

                data.ipgTransaction = payment;
                data.response = BaseCodes.RESPONSE_OK;
            }
        }

        return data;
    }

    public _IPGTransactionData prepareOrderPayment(Item ipgTransaction) {

        if (ipgTransaction == null || ipgTransaction.price == 0) {

            return null;
        }

        int userID = ipgTransaction.userID;
        String appName = ipgTransaction.appName;
        String market = ipgTransaction.market;
        String sku = ipgTransaction.sku;
        int price = (int) ipgTransaction.price;

        _IPGTransactionData payment = _Classes.construct(
                _Classes.getInstance().ipgTransactionClass);

        payment.orderID = System.currentTimeMillis() + "";
        payment.userID = userID;
        payment.appName = appName;
        payment.market = market;
        payment.sku = sku;
        payment.amount = price;
        payment.redirectAddress = "https://payment.fandoghapps.com/verify/" + payment.orderID + "/";

        if ("CafeGame".equals(appName)) {

            payment.redirectAddress = "https://payment.fandoghapps.com/verify/" + payment.orderID + "/";
        }

        if ("VRCT".equals(appName)) {

            payment.redirectAddress = "https://payment.vrct.ir/verifyorders/" + payment.orderID + "/";
        }

        if ("SymoTeb".equals(appName)) {

            payment.redirectAddress = "https://payment.symoteb.ir/verify/" + payment.orderID + "/";
        }

        payment = generatePaymentLink(appName, payment);

        if (payment.gateway != null) {

            boolean wasSuccessful = addTransaction(payment);

            if (wasSuccessful) {

                return payment;
            }
        }

        return null;
    }

    public Data verifyPayment(Data data) {

        System.out.println(JsonHelper.getString(data));

        data.response = BaseCodes.RESPONSE_NOK;

        if (data.ipgTransaction == null) {

            data.message = Messages.get(Messages.MISSING_DATA, data.client.language);

            return data;
        }

        String orderID = data.ipgTransaction.orderID;

        Map<String, String> arbitraryData = data.ipgTransaction.arbitraryData;

        System.out.println("GETTING ORDER ID : " + orderID);

        Item payment = getTransaction(orderID);

        if (payment == null) {

            data.message = "The payment id was not found";
            return data;
        }

        if (payment.arbitraryData == null) {

            payment.arbitraryData = new HashMap<>();
        }

        payment.arbitraryData.putAll(arbitraryData);

        System.out.println("VERIFYING TRANSACTION : " + JsonHelper.getString(payment));

        boolean verified = false;

        String gateway = payment.gateway;

        switch (gateway) {

            case "Pasargad":

                verified = verifyPasargadPayment(payment);
                break;

            case "ZarinPal":

                verified = verifyZarinPalPayment(payment);
                break;
        }

        if (verified) {

            String market = payment.market;
            String sku = payment.sku;

            ProductData originalProduct = (ProductData) BaseResources.getInstance()
                    .productManager.getProduct(market, sku);

            if (originalProduct == null) {

                return data;
            }

            Connection connection = BaseConnectionManagerOld.getConnection(BaseConnectionManagerOld.MANUAL_COMMIT);

            boolean wasSuccessful = onConsuming(connection, payment, originalProduct);

            wasSuccessful &= updatePurchaseState(connection, payment.id, PURCHASE_STATE_APPLIED);

            if (wasSuccessful) {

                BaseConnectionManagerOld.commit(connection);

                payment.state = PURCHASE_STATE_APPLIED;

            } else {

                BaseConnectionManagerOld.rollback(connection);
            }

            BaseConnectionManagerOld.close(connection);

            if (wasSuccessful) {

                onConsumeFinished(payment, originalProduct);
            }
            data.response = BaseCodes.RESPONSE_OK;
            data.message = "The payment needs to be updated";

        } else {

            data.response = BaseCodes.RESPONSE_NOK;
        }

        System.out.println(JsonHelper.getString(data));

        return data;
    }

    public Data verifyOrderPayment(Data data) {

        System.out.println(JsonHelper.getString(data));

        data.response = BaseCodes.RESPONSE_NOK;

        if (data.ipgTransaction == null) {

            data.message = Messages.get(Messages.MISSING_DATA, data.client.language);

            return data;
        }

        String orderID = data.ipgTransaction.orderID;

        Map<String, String> arbitraryData = data.ipgTransaction.arbitraryData;

        System.out.println("GETTING ORDER ID : " + orderID);

        Item payment = getTransaction(orderID);

        if (payment == null) {

            data.message = "The payment id was not found";
            return data;
        }

        if (payment.arbitraryData == null) {

            payment.arbitraryData = new HashMap<>();
        }

        payment.arbitraryData.putAll(arbitraryData);

        System.out.println("VERIFYING TRANSACTION : " + JsonHelper.getString(payment));

        boolean verified = false;

        String gateway = payment.gateway;

        switch (gateway) {

            case "Pasargad":

                verified = verifyPasargadPayment(payment);
                break;

            case "ZarinPal":

                verified = verifyZarinPalPayment(payment);
                break;
        }

        if (verified) {

            String sku = payment.sku;

            Connection connection = ConnectionManager.getConnection(ConnectionManager.MANUAL_COMMIT);

            boolean wasSuccessful = VRStoreManager.applyPurchasedOrder(connection, sku);

            wasSuccessful &= updatePurchaseState(connection, payment.id, PURCHASE_STATE_APPLIED);

            if (wasSuccessful) {

                ConnectionManager.commit(connection);

                payment.state = PURCHASE_STATE_APPLIED;

            } else {

                ConnectionManager.rollback(connection);
            }

            ConnectionManager.close(connection);

            data.response = BaseCodes.RESPONSE_OK;
            data.message = "The payment needs to be updated";

        } else {

            data.response = BaseCodes.RESPONSE_NOK;
        }

        System.out.println(JsonHelper.getString(data));

        return data;
    }*/

    /*public Item generatePasargadPaymentLink(Item payment) {

        AtomicReference<String> signedRequest = new AtomicReference<>();

        String getSignUrl = "https://pep.shaparak.ir/Api/v1/Payment/GetSign";

        Map<String, String> getSignHeaders = new HashMap<>();
        getSignHeaders.put("Pk", "<RSAKeyValue><Modulus>vROIrT3FQzkz15zXhMRTznSEd3HB+rXzI+sszyQE2pWXZ5rQVGNWGSCmgup/DD2n+y4Vj3nPHR/kBfSrU0IxFPLlieqs6YRsxfT+6aoh+byLGOHVthvg8qFo6PEEo0KlF4qMc+hw6JtFWUqLLYqcXZyN21hKRU8s3I85oQ7UIJU=</Modulus><Exponent>AQAB</Exponent><P>4N65paLGbxRR6Uzx+q0g4E+SszOz7wz1eP3wKdlO4HQM4EByglvwysG8edpFqCe/EgA5bt4oDyShbhgBfMVYUw==</P><Q>10BMXgjVlllrCSyTur7Z4SCTAIQeBIG548Sl6lIgLNW2GB4vAx53TBhdiUCSuIuddP4/xgVwTip52wfAUZ1mdw==</Q><DP>i/0794iZHge5YpL7RYJIKDyBaDw0tQoNOzBjNbpJ52N3rJeSceMIyUDIs9cVbDSqN2uaVZHJwHueX6pkKqe0bw==</DP><DQ>GcGl4bKo7B6zAhwFaVkg9SFStcMZXGyxc6G6QLmnA/Zmnagu8+6XU9Guj5fcdpyuMKujsexArfnDLwRUbO+qrQ==</DQ><InverseQ>vWrZmf65jeAHXYkWI80Mf0CdMIuxvCVG7bJOwncL/CPTbseMP07mlH2ts4eGuTMkCAUkW7xHS76pGcOLaB9Y8A==</InverseQ><D>EPPTaVUEfsZ+M3LIkAraSMSBrAPzFHuD1VCcr+XW2ZJYBN4Il8hgS9h1lX9Y7MwKZ6b2H+sX+tCFLVOGmOxyYfr/GYx4vW4Jh9FGDHRAbSAuhmc4HuDOn2FkWEGc5+VwzuBcY2SkHVnCE+Zf2ALt9T7toCr0ZcU50L5sS2wHvnE=</D></RSAKeyValue>");

        PasargadData paymentData = new PasargadData();
        paymentData.InvoiceNumber = "" + System.currentTimeMillis();
        paymentData.Amount = payment.amount * 10;
        paymentData.RedirectAddress = payment.redirectAddress;

        String jsonPaymentData = Json.getString(paymentData);

        //System.out.println(jsonPaymentData);

        Utilities.openConnection(getSignUrl, getSignHeaders, "POST",
                jsonPaymentData, (responseCode, receivedMessage) -> {

                    //System.out.println(responseCode + " : " + receivedMessage);

                    if (responseCode == 200) {

                        PasargadData signResponse = Json.getObject(receivedMessage, PasargadData.class);

                        if (signResponse != null && signResponse.IsSuccess) {

                            signedRequest.set(signResponse.Sign);
                        }
                    }
                });

        if (signedRequest.get() == null) {

            return payment;
        }

        AtomicReference<String> paymentToken = new AtomicReference<>();

        String getTokenUrl = "https://pep.shaparak.ir/Api/v1/Payment/GetToken";

        Map<String, String> getTokenHeaders = new HashMap<>();
        getTokenHeaders.put("Sign", signedRequest.get());

        Utilities.openConnection(getTokenUrl, getTokenHeaders, "POST",
                jsonPaymentData, (responseCode, receivedMessage) -> {

                    //System.out.println(responseCode + " : " + receivedMessage);

                    if (responseCode == 200) {

                        PasargadData tokenResponse = Json.getObject(receivedMessage, PasargadData.class);

                        if (tokenResponse != null && tokenResponse.IsSuccess) {

                            payment.gateway = "Pasargad";
                            payment.paymentLink = "https://pep.shaparak.ir/payment.aspx?n=" + tokenResponse.Token;
                            payment.arbitraryData = new HashMap<>();
                            payment.arbitraryData.put(FIELD_PASARGAD_INVOICE_NUMBER, paymentData.InvoiceNumber);
                            payment.arbitraryData.put(FIELD_PASARGAD_INVOICE_DATE, paymentData.InvoiceDate);
                        }
                    }
                });

        return payment;
    }

    public boolean verifyPasargadPayment(Item payment) {

        System.out.println("START VERIFYING WITH PASARGAD");

        AtomicReference<Boolean> paymentSuccessful = new AtomicReference<>();

        String getTransactionResultUrl = "https://pep.shaparak.ir/Api/v1/Payment/CheckTransactionResult";

        PasargadData paymentData = new PasargadData();
        paymentData.TransactionReferenceID = payment.arbitraryData.get("tref");

        String jsonPaymentData = Json.getString(paymentData);

        Utilities.openConnection(getTransactionResultUrl, null, "POST", jsonPaymentData, (responseCode, receivedMessage) -> {

            System.out.println(responseCode + " : " + receivedMessage);

            if (responseCode == 200) {

                PasargadData checkTransactionResponse = Json.getObject(receivedMessage, PasargadData.class);

                if (checkTransactionResponse != null) {

                    paymentSuccessful.set(checkTransactionResponse.IsSuccess);
                }
            }
        });

        if (!paymentSuccessful.get()) {

            System.out.println("FIRST VERIFICATION FAILED");

            return false;
        }

        System.out.println("FIRST VERIFICATION PASSED");

        AtomicReference<String> signedRequest = new AtomicReference<>();

        String getSignUrl = "https://pep.shaparak.ir/Api/v1/Payment/GetSign";

        Map<String, String> getSignHeaders = new HashMap<>();
        getSignHeaders.put("Pk", "<RSAKeyValue><Modulus>vROIrT3FQzkz15zXhMRTznSEd3HB+rXzI+sszyQE2pWXZ5rQVGNWGSCmgup/DD2n+y4Vj3nPHR/kBfSrU0IxFPLlieqs6YRsxfT+6aoh+byLGOHVthvg8qFo6PEEo0KlF4qMc+hw6JtFWUqLLYqcXZyN21hKRU8s3I85oQ7UIJU=</Modulus><Exponent>AQAB</Exponent><P>4N65paLGbxRR6Uzx+q0g4E+SszOz7wz1eP3wKdlO4HQM4EByglvwysG8edpFqCe/EgA5bt4oDyShbhgBfMVYUw==</P><Q>10BMXgjVlllrCSyTur7Z4SCTAIQeBIG548Sl6lIgLNW2GB4vAx53TBhdiUCSuIuddP4/xgVwTip52wfAUZ1mdw==</Q><DP>i/0794iZHge5YpL7RYJIKDyBaDw0tQoNOzBjNbpJ52N3rJeSceMIyUDIs9cVbDSqN2uaVZHJwHueX6pkKqe0bw==</DP><DQ>GcGl4bKo7B6zAhwFaVkg9SFStcMZXGyxc6G6QLmnA/Zmnagu8+6XU9Guj5fcdpyuMKujsexArfnDLwRUbO+qrQ==</DQ><InverseQ>vWrZmf65jeAHXYkWI80Mf0CdMIuxvCVG7bJOwncL/CPTbseMP07mlH2ts4eGuTMkCAUkW7xHS76pGcOLaB9Y8A==</InverseQ><D>EPPTaVUEfsZ+M3LIkAraSMSBrAPzFHuD1VCcr+XW2ZJYBN4Il8hgS9h1lX9Y7MwKZ6b2H+sX+tCFLVOGmOxyYfr/GYx4vW4Jh9FGDHRAbSAuhmc4HuDOn2FkWEGc5+VwzuBcY2SkHVnCE+Zf2ALt9T7toCr0ZcU50L5sS2wHvnE=</D></RSAKeyValue>");

        paymentData.InvoiceNumber = payment.arbitraryData.get(FIELD_PASARGAD_INVOICE_NUMBER);
        paymentData.InvoiceDate = payment.arbitraryData.get(FIELD_PASARGAD_INVOICE_DATE);
        paymentData.Amount = payment.amount;

        jsonPaymentData = Json.getString(paymentData);

        System.out.println(jsonPaymentData);

        Utilities.openConnection(getSignUrl, getSignHeaders, "POST",
                jsonPaymentData, (responseCode, receivedMessage) -> {

                    System.out.println(responseCode + " : " + receivedMessage);

                    if (responseCode == 200) {

                        PasargadData signResponse = Json.getObject(receivedMessage, PasargadData.class);

                        if (signResponse != null && signResponse.IsSuccess) {

                            signedRequest.set(signResponse.Sign);
                        }
                    }
                });

        if (signedRequest.get() == null) {

            return false;
        }

        AtomicReference<Boolean> paymentVerification = new AtomicReference<>();

        String getTokenUrl = "https://pep.shaparak.ir/Api/v1/Payment/VerifyPayment";

        Map<String, String> getTokenHeaders = new HashMap<>();
        getTokenHeaders.put("Sign", signedRequest.get());

        Utilities.openConnection(getTokenUrl, getTokenHeaders, "POST", jsonPaymentData, (responseCode, receivedMessage) -> {

            System.out.println(responseCode + " : " + receivedMessage);

            if (responseCode == 200) {

                PasargadData verificationResponse = Json.getObject(receivedMessage, PasargadData.class);

                if (verificationResponse != null) {

                    paymentVerification.set(verificationResponse.IsSuccess);
                }
            }
        });

        return paymentVerification.get();
    }*/

    public static boolean generateZarinPalLink(String merchantID, _IPGPayment.Item payment) {

        AtomicBoolean waSuccessful = new AtomicBoolean(false);

        String url = "https://payment.zarinpal.com/pg/v4/payment/request.json";

        ZarinPalData zarinPal = new ZarinPalData();
        zarinPal.merchant_id = merchantID;
        zarinPal.currency = "IRT";
        zarinPal.amount = Integer.parseInt(payment.amount);
        zarinPal.description = "خرید سفارش " + payment.orderID;
        zarinPal.callback_url = payment.redirectAddress;

        String requestJson = Json.getString(zarinPal);

        MediaType mediaType = MediaType.parse("application/json; charset=utf-8");

        RequestBody requestBody = RequestBody.create(requestJson, mediaType);

        System.out.println("Request : " + requestJson);

        Request.Builder builder = new Request.Builder();
        builder.addHeader("content-type", "application/json");
        builder.addHeader("accept", "application/json");
        builder.url(url);
        builder.post(requestBody);

        _API.instance().call(builder, false, new _API.ApiCallback() {
            @Override
            public void onError(String error, String message) {

                System.err.println("generateZarinPalPaymentLink " + error + " : " + message);
            }

            @Override
            public void onResponse(int code, Map<String, List<String>> headers, String response) {

                System.out.println(response);

                if (code != 200) {

                    throw new RuntimeException("Response code : " + code);
                }

                ZarinPalData data = Json.getObject(response, ZarinPalData.class);

                if (data != null && data.data != null) {

                    payment.gateway = "ZarinPal";
                    payment.gatewayTxID = data.data.authority;
                    payment.paymentLink = "https://payment.zarinpal.com/pg/StartPay/" + data.data.authority;
                    payment.creationTime = System.currentTimeMillis();

                    waSuccessful.set(true);
                }
            }
        });

        return waSuccessful.get();
    }

    public static Boolean verifyZarinPalPayment(String merchantID, Item payment) {

        AtomicReference<Boolean> verified = new AtomicReference<>();

        String url = "https://payment.zarinpal.com/pg/v4/payment/verify.json";

        ZarinPalData zarinPal = new ZarinPalData();
        zarinPal.merchant_id = merchantID;
        zarinPal.authority = payment.gatewayTxID;
        zarinPal.amount = Integer.parseInt(payment.amount);

        String requestJson = Json.getString(zarinPal);

        MediaType mediaType = MediaType.parse("application/json; charset=utf-8");

        RequestBody requestBody = RequestBody.create(requestJson, mediaType);

        System.out.println("Request : " + requestJson);

        Request.Builder builder = new Request.Builder();
        builder.addHeader("content-type", "application/json");
        builder.addHeader("accept", "application/json");
        builder.url(url);
        builder.post(requestBody);

        _API.instance().call(builder, false, new _API.ApiCallback() {
            @Override
            public void onError(String error, String message) {

                System.err.println("verifyZarinPalPayment " + error + " : " + message);
            }

            @Override
            public void onResponse(int code, Map<String, List<String>> headers, String response) {

                System.out.println(response);

                if (code != 200) {

                    throw new RuntimeException("Response code : " + code);
                }

                ZarinPalData data = Json.getObject(response, ZarinPalData.class);

                if (data != null && data.data != null) {

                    verified.set(data.data.code == 100 || data.data.code == 101);
                }
            }
        });

        return verified.get();
    }

    public static List<Item> getAllByUserID(int userID) {

        String statement = "SELECT * FROM " + _Config.TABLE_PURCHASES_IPG + " WHERE " + FIELD_USER_ID + " = ?";

        List<Object> parameters = new ArrayList<>();
        parameters.add(userID);

        return getALL(statement, parameters);
    }

    public static List<Item> getAllByOrderID(int orderID) {

        String statement = "SELECT * FROM " + _Config.TABLE_PURCHASES_IPG + " WHERE " + FIELD_ORDER_ID + " = ?";

        List<Object> parameters = new ArrayList<>();
        parameters.add(orderID);

        return getALL(statement, parameters);
    }

    public static List<Item> getALL(String statement, List<Object> parameters) {

        List<Item> payments = new ArrayList<>();

        _R.get().database.query(TAG, statement, parameters, new QueryCallback() {
            @Override
            public void fetch(ResultSet resultSet) throws Exception {

                while (resultSet.next()) {

                    Item item = readPayment(resultSet);

                    payments.add(item);
                }
            }
        });

        return payments;
    }

    public static Item getByGatewayTxID(String gateway, String gatewayTxID) {

        String statement = "SELECT * FROM " + _Config.TABLE_PURCHASES_IPG +
                " WHERE " + FIELD_GATEWAY + " = ? AND " + FIELD_GATEWAY_TX_ID + " = ?";

        List<Object> parameters = new ArrayList<>();
        parameters.add(gateway);
        parameters.add(gatewayTxID);

        return get(statement, parameters);
    }

    public static Item getByID(int id) {

        String statement = "SELECT * FROM " + _Config.TABLE_PURCHASES_IPG + " WHERE " + FIELD_ID + " = ?";

        List<Object> parameters = new ArrayList<>();
        parameters.add(id);

        return get(statement, parameters);
    }

    public static Item get(String statement, List<Object> parameters) {

        AtomicReference<Item> payment = new AtomicReference<>();

        _R.get().database.query(TAG, statement, parameters, new QueryCallback() {
            @Override
            public void fetch(ResultSet resultSet) throws Exception {

                if (resultSet.next()) {

                    Item item = readPayment(resultSet);

                    payment.set(item);
                }
            }
        });

        return payment.get();
    }

    public static int add(Item payment) {

        payment.id = _Codes.NOT_FOUND;

        if (payment.state == null) {

            payment.state = "New";
        }
        if (payment.creationTime == null) {

            payment.creationTime = System.currentTimeMillis();
        }

        String statement = "INSERT " + _Config.TABLE_PURCHASES_IPG + " (" +
                FIELD_ORDER_ID + ", " + FIELD_USER_ID + ", " + FIELD_GATEWAY + ", " +
                FIELD_GATEWAY_TX_ID + ", " + FIELD_GATEWAY_DATA + ", " +
                FIELD_AMOUNT + ", " + FIELD_CREATION_TIME  + ", " +
                FIELD_COMPLETION_TIME + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        List<Object> parameters = new ArrayList<>();
        parameters.add(payment.orderID);
        parameters.add(payment.userID);
        parameters.add(payment.gateway);
        parameters.add(payment.gatewayTxID);
        parameters.add(payment.gatewayData);
        parameters.add(payment.amount);
        parameters.add(new Timestamp(payment.creationTime));
        parameters.add(payment.completionTime != null ? new Timestamp(payment.completionTime) : null);

        _R.get().database.insert(TAG, statement, parameters,
                (wasSuccessful, generatedID, error) -> {

                    if (wasSuccessful) {

                        payment.id = generatedID;
                    }
                });

        return payment.id;
    }

    public static boolean updateGateway(Connection connection, int id, String gateway, String gatewayTxID, String gatewayData) {

        String statement = "UPDATE " + _Config.TABLE_PURCHASES_IPG + " SET " +
                FIELD_GATEWAY + " = ?, " + FIELD_GATEWAY_TX_ID + " = ?, " +
                FIELD_GATEWAY_DATA + " = ? WHERE " + FIELD_ID + " = ?";

        List<Object> parameters = new ArrayList<>();
        parameters.add(gateway);
        parameters.add(gatewayTxID);
        parameters.add(gatewayData);
        parameters.add(id);

        if (connection != null) {

            return _R.get().database.update(connection, TAG, statement, parameters, null);

        } else {

            return _R.get().database.update(TAG, statement, parameters, null);
        }
    }

    public static boolean updateState(Connection connection, int id, String state) {

        String statement = "UPDATE " + _Config.TABLE_PURCHASES_IPG + " SET " +
                FIELD_STATE + " = ?, " + FIELD_COMPLETION_TIME + " = NOW() WHERE " + FIELD_ID + " = ?";

        List<Object> parameters = new ArrayList<>();
        parameters.add(state);
        parameters.add(id);

        if (connection != null) {

            return _R.get().database.update(connection, TAG, statement, parameters, null);

        } else {

            return _R.get().database.update(TAG, statement, parameters, null);
        }
    }

    private static Item readPayment(ResultSet resultSet) throws Exception {

        Item item = new Item();
        item.id = resultSet.getInt(FIELD_ID);
        item.orderID = resultSet.getInt(FIELD_ORDER_ID);
        item.userID = resultSet.getInt(FIELD_USER_ID);
        item.gateway = resultSet.getString(FIELD_GATEWAY);
        item.gatewayTxID = resultSet.getString(FIELD_GATEWAY_TX_ID);
        item.gatewayData = resultSet.getString(FIELD_GATEWAY_DATA);
        item.amount = resultSet.getString(FIELD_AMOUNT);
        item.state = resultSet.getString(FIELD_STATE);
        item.creationTime = resultSet.getTimestamp(FIELD_CREATION_TIME).getTime();

        Timestamp completionTime = resultSet.getTimestamp(FIELD_COMPLETION_TIME);

        if (completionTime != null) {

            item.completionTime = completionTime.getTime();
        }

        return item;
    }

    public static class Item {

        public Integer id;
        public Integer orderID;
        public Integer userID;
        public String gateway;
        public String gatewayTxID;
        public String gatewayData;
        public String amount;
        public String state;
        public Long creationTime;
        public Long completionTime;
        public String paymentLink;
        public String redirectAddress;
    }
}