package com.perfscope.server.llm;

public interface LlmProvider {

    String getName();

    LlmResponse chat(String systemPrompt, String userPrompt);

    boolean isAvailable();
}
