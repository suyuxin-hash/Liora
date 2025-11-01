package com.syx;

import dev.liora.server.LioraServer;


public class AppTest {
    public static void main(String[] args) throws InterruptedException {
        LioraServer server = new LioraServer("com.syx");
        server.addFilter(new TestFilter());
        server.start(8080);
    }
}
