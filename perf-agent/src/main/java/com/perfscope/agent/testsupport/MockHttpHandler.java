package com.perfscope.agent.testsupport;

public class MockHttpHandler {
    public void handleRequest(String path) {
        try {
            Thread.sleep(5);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public void handleError(String path) {
        throw new RuntimeException("Simulated error");
    }
}
