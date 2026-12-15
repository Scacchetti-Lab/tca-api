package com.api.tca.common.helpers;


import java.util.Base64;

public final class Base64Helper {
    public static byte[] decode(String value) {
        return Base64.getDecoder().decode(value);
    }
}
