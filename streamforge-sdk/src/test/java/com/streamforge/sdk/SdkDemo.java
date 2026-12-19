package com.streamforge.sdk;

/** Run this with the gateway, catalog and graphql services up: shows the SDK talking to the platform. */
public class SdkDemo {
    public static void main(String[] args) {
        StreamForgeClient client = StreamForgeClient.builder("http://localhost:8080")
                .credentials("admin", "admin123")
                .build();

        System.out.println("Titles via REST:    " + client.listTitles());
        System.out.println("Titles via GraphQL: " + client.graphql("{ titles { id name genre releaseYear } }", null));
    }
}
