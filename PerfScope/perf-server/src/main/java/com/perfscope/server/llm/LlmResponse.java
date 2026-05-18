package com.perfscope.server.llm;

public class LlmResponse {

    private String content;
    private int tokensUsed;
    private double costUsd;
    private boolean success;
    private String error;

    public static LlmResponse success(String content, int tokensUsed, double costUsd) {
        LlmResponse r = new LlmResponse();
        r.content = content;
        r.tokensUsed = tokensUsed;
        r.costUsd = costUsd;
        r.success = true;
        return r;
    }

    public static LlmResponse fail(String error) {
        LlmResponse r = new LlmResponse();
        r.error = error;
        r.success = false;
        return r;
    }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public int getTokensUsed() { return tokensUsed; }
    public void setTokensUsed(int tokensUsed) { this.tokensUsed = tokensUsed; }

    public double getCostUsd() { return costUsd; }
    public void setCostUsd(double costUsd) { this.costUsd = costUsd; }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
}
