package com.perfscope.agent.testsupport;

public class E2ETestRunner {
    public static void main(String[] args) throws Exception {
        int count = args.length > 0 ? Integer.parseInt(args[0]) : 100;

        System.out.println("[E2ETestRunner] Starting " + count + " requests");

        for (int i = 0; i < count; i++) {
            handleRequest("/api/test" + i);
        }

        // Give agent time to flush
        Thread.sleep(1000);
        System.out.println("[E2ETestRunner] Done");
    }

    public static void handleRequest(String path) {
        try {
            Thread.sleep(5);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
