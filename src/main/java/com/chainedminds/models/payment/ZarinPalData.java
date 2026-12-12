package com.chainedminds.models.payment;

public class ZarinPalData {

    public ZarinPalData data;

    public Integer code;
    public String authority;

    public String merchant_id;
    public Integer amount;
    public String callback_url;
    public String description;
    public String currency;
    public MetaData metadata;

    public static class MetaData {

        public String order_id;
        public String mobile;
        public String email;
    }
}