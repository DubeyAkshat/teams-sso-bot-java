package com.unifyapps.teamsbot.models;

public class TokenResult {
    public boolean success;
    public String token;
    public String error;
    public String message;

    public static TokenResult success(String token) {
        TokenResult result = new TokenResult();
        result.success = true;
        result.token = token;
        return result;
    }

    public static TokenResult failure(String error, String message) {
        TokenResult result = new TokenResult();
        result.success = false;
        result.error = error;
        result.message = message;
        return result;
    }
}
