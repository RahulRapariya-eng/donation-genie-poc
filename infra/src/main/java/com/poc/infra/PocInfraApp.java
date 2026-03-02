package com.poc.infra;

import software.amazon.awscdk.App;
import software.amazon.awscdk.Environment;
import software.amazon.awscdk.StackProps;

public class PocInfraApp {

    public static void main(final String[] args) {
        App app = new App();

        new PocInfraStack(app, "PocInfraStack", StackProps.builder()
                .env(Environment.builder()
                        .account(System.getenv("CDK_DEFAULT_ACCOUNT"))
                        .region("us-east-1")
                        .build())
                .build());

        app.synth();
    }
}
