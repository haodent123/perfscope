package com.perfscope.agent;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DebugTest {
    @Test
    void debugClassLoading() throws Exception {
        try {
            Class.forName("com.perfscope.agent.MockHttpHandler");
            // System.out.println("MockHttpHandler ALREADY loaded by: " + Class.forName("com.perfscope.agent.MockHttpHandler").getClassLoader());
        } catch (ClassNotFoundException e) {
            // System.out.println("MockHttpHandler NOT yet loaded");
        }
    }
}
